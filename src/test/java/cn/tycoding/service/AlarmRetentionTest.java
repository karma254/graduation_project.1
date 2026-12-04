package cn.tycoding.service;

import cn.tycoding.mapper.AlarmMapper;
import cn.tycoding.service.impl.AlarmServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Collections;
import java.util.Date;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AlarmRetentionTest {

    @Test
    void automaticTrimOnlyDeletesHandledOldAlarmsBeyondTenRows() {
        AlarmMapper mapper = mock(AlarmMapper.class);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForList(any(String.class), eq(Long.class), eq(10)))
                .thenReturn(Collections.singletonList(42L));

        new AlarmServiceImpl(mapper, jdbc).createAlarm(1L, 2L, "轻微");

        verify(jdbc).update(
                argThat(sql -> sql.startsWith("DELETE FROM alarm WHERE")
                        && sql.contains("alarm_status IN ('已处理', '已归档')")
                        && sql.contains("alarm_time < ?")),
                eq(42L), any(Date.class));
    }

    @Test
    void fullCapacityCanReleaseAnEligibleHandledAlarmBeforeAnotherSimulationCycle() {
        AlarmMapper mapper = mock(AlarmMapper.class);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject("SELECT COUNT(*) FROM alarm", Long.class)).thenReturn(10L, 9L);
        when(jdbc.queryForList(any(String.class), eq(Long.class), any(Date.class)))
                .thenReturn(Collections.singletonList(42L));

        int slots = new AlarmServiceImpl(mapper, jdbc).availableSimulationAlarmSlots();

        assertEquals(1, slots);
        verify(jdbc).update(
                argThat(sql -> sql.startsWith("DELETE FROM alert WHERE")
                        && sql.contains("alarm_status IN ('已处理', '已归档')")
                        && sql.contains("alarm_time < ?")),
                eq(42L), any(Date.class));
    }

    @Test
    void fullCapacityWithoutEligibleRecordsOnlyCountsOnce() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject("SELECT COUNT(*) FROM alarm", Long.class)).thenReturn(11L);
        when(jdbc.queryForList(any(String.class), eq(Long.class), any(Date.class)))
                .thenReturn(Collections.emptyList());

        assertEquals(0, new AlarmServiceImpl(mock(AlarmMapper.class), jdbc).availableSimulationAlarmSlots());
        verify(jdbc).queryForObject("SELECT COUNT(*) FROM alarm", Long.class);
    }
}
