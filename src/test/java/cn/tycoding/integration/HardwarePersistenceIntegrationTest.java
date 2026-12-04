package cn.tycoding.integration;

import cn.tycoding.entity.DeviceData;
import cn.tycoding.hardware.HardwareAcquisitionStore;
import cn.tycoding.hardware.HardwareSettings;
import cn.tycoding.hardware.TemperatureAlarmState;
import cn.tycoding.service.AnomalyDetectionService;
import cn.tycoding.service.DeviceDataService;
import cn.tycoding.service.DeviceService;
import cn.tycoding.service.impl.AlarmServiceImpl;
import cn.tycoding.service.impl.AlertServiceImpl;
import cn.tycoding.mapper.AlarmMapper;
import cn.tycoding.mapper.AlertMapper;
import cn.tycoding.mapper.DeviceMapper;
import org.apache.ibatis.session.SqlSession;
import org.flywaydb.core.Flyway;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Date;
import java.util.UUID;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Disposable schema only; never changes the application's business schema. */
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_INTEGRATION_TESTS", matches = "true")
class HardwarePersistenceIntegrationTest {
    @Test
    void samplesAndAlertsRollbackTogetherAndOneEpisodeSurvivesRecovery() throws Exception {
        String base = System.getenv("MYSQL_TEST_ADMIN_URL");
        String user = System.getenv("MYSQL_TEST_ADMIN_USERNAME");
        String password = System.getenv("MYSQL_TEST_ADMIN_PASSWORD");
        String schema = "codex_hardware_it_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection admin = DriverManager.getConnection(base, user, password);
             Statement sql = admin.createStatement()) {
            sql.execute("CREATE DATABASE `" + schema + "` CHARACTER SET utf8mb4");
            try {
                String url = base + schema;
                Flyway.configure().dataSource(url, user, password).load().migrate();
                JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(url, user, password));
                jdbc.update("INSERT INTO device(id,device_code) VALUES(1,'REAL-TEST')");
                jdbc.update("UPDATE hardware_acquisition_config SET device_id=1 WHERE id=1");
                DeviceDataService data = mock(DeviceDataService.class);
                DeviceService devices = mock(DeviceService.class);
                AnomalyDetectionService detection = mock(AnomalyDetectionService.class);
                doAnswer(call -> {
                    DeviceData sample = call.getArgument(0);
                    return jdbc.update("INSERT INTO device_data(device_id,collect_time,temperature,other_data) VALUES(?,?,?,?)",
                            sample.getDeviceId(), sample.getCollectTime(), sample.getTemperature(), sample.getOtherData());
                }).when(data).saveDeviceData(any());
                when(detection.recordHardwareTemperatureAnomaly(any(), anyString(), anyDouble())).thenAnswer(call -> {
                    jdbc.update("INSERT INTO anomaly_record(id,device_id) VALUES(7,1)");
                    throw new IllegalStateException("alarm write failed");
                });
                HardwareAcquisitionStore store = new HardwareAcquisitionStore(jdbc, devices, data, detection);
                HardwareSettings settings = store.loadSettings();
                assertThrows(IllegalStateException.class, () -> store.saveSample(settings, 35, new Date(), TemperatureAlarmState.Decision.TRIGGER));
                assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM device_data", Long.class));
                assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM anomaly_record", Long.class));
                reset(detection);
                when(detection.recordHardwareTemperatureAnomaly(any(), anyString(), anyDouble())).thenAnswer(call -> {
                    jdbc.update("INSERT INTO anomaly_record(id,device_id) VALUES(8,1)");
                    jdbc.update("INSERT INTO alarm(id,device_id,anomaly_record_id,alarm_status) VALUES(9,1,8,'未处理')");
                    return 8L;
                });
                store.saveSample(settings, 35, new Date(), TemperatureAlarmState.Decision.TRIGGER);
                store.saveSample(settings, 36, new Date(), TemperatureAlarmState.Decision.TRIGGER);
                verify(detection, times(1)).recordHardwareTemperatureAnomaly(any(), anyString(), anyDouble());
                assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM hardware_temperature_episode WHERE active_slot=1", Long.class));
                store.saveSample(settings, 27, new Date(), TemperatureAlarmState.Decision.RECOVER);
                assertNull(store.activeEpisode());
                assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM hardware_temperature_episode WHERE recovered_at IS NOT NULL AND peak_temperature=36", Long.class));
                assertEquals("未处理", jdbc.queryForObject("SELECT alarm_status FROM alarm WHERE id=9", String.class));
                assertEquals(3L, store.history(10).get("count"));
                jdbc.update("INSERT INTO diagnosis_report(alarm_id,anomaly_record_id) VALUES(9,8)");
                jdbc.update("INSERT INTO alarm(id,device_id,alarm_status,alarm_time) VALUES(10,1,'已处理',DATE_SUB(NOW(),INTERVAL 1 DAY))");
                jdbc.update("INSERT INTO alert(id,anomaly_id,status,alert_time) VALUES(9,8,0,NOW()),(10,NULL,2,DATE_SUB(NOW(),INTERVAL 1 DAY))");
                List<Object[]> ordinary = new ArrayList<>();
                for (long id = 1000; id <= 1500; id++) ordinary.add(new Object[]{id});
                jdbc.batchUpdate("INSERT INTO alarm(id,device_id) VALUES(?,1)", ordinary);
                jdbc.batchUpdate("INSERT INTO alert(id) VALUES(?)", ordinary);
                new AlarmServiceImpl(mock(AlarmMapper.class), jdbc).createAlarm(1L, null, "轻微");
                AlertServiceImpl alerts = new AlertServiceImpl();
                ReflectionTestUtils.setField(alerts, "alertMapper", mock(AlertMapper.class));
                ReflectionTestUtils.setField(alerts, "jdbcTemplate", jdbc);
                alerts.createAlertForAnomaly(8L, 3, new Date(), "retention check");
                assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM alarm WHERE id=9", Long.class));
                assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM alert WHERE id=9", Long.class));
                assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM diagnosis_report WHERE alarm_id=9", Long.class));
                assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM alarm WHERE id=10", Long.class));
                assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM alert WHERE id=10", Long.class));

                // A protected older alarm must not prevent a newer handled alarm from releasing capacity.
                AlarmServiceImpl capacityService = new AlarmServiceImpl(mock(AlarmMapper.class), jdbc);
                int capacity = jdbc.queryForObject("SELECT COUNT(*) FROM alarm", Integer.class);
                ReflectionTestUtils.setField(capacityService, "maxAlarmRows", capacity);
                assertEquals(0, capacityService.availableSimulationAlarmSlots());
                jdbc.update("UPDATE alarm SET alarm_status='已处理',alarm_time=NOW() WHERE id=1500");
                assertEquals(0, capacityService.availableSimulationAlarmSlots());
                jdbc.update("UPDATE alarm SET alarm_time=DATE_SUB(NOW(),INTERVAL 1 DAY) WHERE id=1500");
                assertEquals(1, capacityService.availableSimulationAlarmSlots());
                assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM alarm WHERE id=1500", Long.class));
                assertEquals(1L, jdbc.queryForObject("SELECT COUNT(*) FROM alarm WHERE id=9", Long.class));
                assertSimulationStatusesFollowOpenAlarms(jdbc);
            } finally {
                sql.execute("DROP DATABASE `" + schema + "`");
            }
        }
    }

    private void assertSimulationStatusesFollowOpenAlarms(JdbcTemplate jdbc) throws Exception {
        jdbc.update("UPDATE device SET status=0 WHERE id=1");
        jdbc.update("INSERT INTO device(id,device_code,status) VALUES "
                + "(2,'SIM-A',1),(3,'SIM-B',2),(4,'SIM-C',NULL),(5,'SIM-D',1)");
        jdbc.update("INSERT INTO alarm(device_id,alarm_status) VALUES "
                + "(2,'已处理'),(2,'处理中'),(3,'已归档'),(4,NULL),(5,'未处理')");
        SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
        factory.setDataSource(jdbc.getDataSource());
        factory.setMapperLocations(new Resource[]{new ClassPathResource("mapper/DeviceMapper.xml")});
        try (SqlSession session = factory.getObject().openSession(true)) {
            DeviceMapper devices = session.getMapper(DeviceMapper.class);
            List<Long> sampled = Arrays.asList(2L, 3L, 4L, 5L);
            assertEquals(4, devices.refreshStatusesFromAlarms(sampled));
            assertEquals(Arrays.asList(0, 2, 1, 2, 2),
                    jdbc.queryForList("SELECT status FROM device WHERE id BETWEEN 1 AND 5 ORDER BY id", Integer.class));
            assertEquals(0, devices.refreshStatusesFromAlarms(sampled));
            jdbc.update("UPDATE alarm SET alarm_status='已处理' WHERE device_id=2");
            assertEquals(1, devices.refreshStatusesFromAlarms(sampled));
            assertEquals(1, jdbc.queryForObject("SELECT status FROM device WHERE id=2", Integer.class));
        }
    }
}
