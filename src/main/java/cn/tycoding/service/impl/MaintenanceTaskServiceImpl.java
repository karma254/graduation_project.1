package cn.tycoding.service.impl;

import cn.tycoding.entity.Device;
import cn.tycoding.entity.MaintenancePlan;
import cn.tycoding.entity.MaintenanceRecord;
import cn.tycoding.entity.MaintenanceTask;
import cn.tycoding.mapper.DeviceMapper;
import cn.tycoding.mapper.MaintenancePlanMapper;
import cn.tycoding.mapper.MaintenanceTaskMapper;
import cn.tycoding.service.MaintenancePlanService;
import cn.tycoding.service.MaintenanceRecordService;
import cn.tycoding.service.MaintenanceTaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

@Service
public class MaintenanceTaskServiceImpl implements MaintenanceTaskService {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceTaskServiceImpl.class);

    private final MaintenanceTaskMapper maintenanceTaskMapper;
    private final MaintenancePlanMapper maintenancePlanMapper;
    private final MaintenanceRecordService maintenanceRecordService;
    private final DeviceMapper deviceMapper;

    public MaintenanceTaskServiceImpl(MaintenanceTaskMapper maintenanceTaskMapper,
                                      MaintenancePlanMapper maintenancePlanMapper,
                                      MaintenanceRecordService maintenanceRecordService,
                                      DeviceMapper deviceMapper) {
        this.maintenanceTaskMapper = maintenanceTaskMapper;
        this.maintenancePlanMapper = maintenancePlanMapper;
        this.maintenanceRecordService = maintenanceRecordService;
        this.deviceMapper = deviceMapper;
    }

    @Override
    @Transactional
    public int generateDueTasks() {
        Date now = new Date();
        List<MaintenancePlan> duePlans = maintenancePlanMapper.selectDuePlans(now);
        int generated = 0;
        for (MaintenancePlan plan : duePlans) {
            int onePlanGenerated = generateTasksForPlan(plan, now);
            generated += onePlanGenerated;
            if (onePlanGenerated > 0) {
                log.info("Generated {} task(s) for planId={}, deviceId={}", onePlanGenerated, plan.getId(), plan.getDeviceId());
            }
        }
        return generated;
    }

    private int generateTasksForPlan(MaintenancePlan plan, Date now) {
        int generated = 0;
        Date scheduledTime = plan.getNextMaintenanceTime();
        int cycleDays = plan.getMaintenanceCycle() == null || plan.getMaintenanceCycle() <= 0 ? 1 : plan.getMaintenanceCycle();
        while (scheduledTime != null && !scheduledTime.after(now)) {
            MaintenanceTask existing = maintenanceTaskMapper.selectByPlanIdAndScheduledTime(plan.getId(), scheduledTime);
            if (existing == null) {
                MaintenanceTask task = new MaintenanceTask();
                task.setPlanId(plan.getId());
                task.setDeviceId(plan.getDeviceId());
                task.setMaintenanceType(plan.getMaintenanceType());
                task.setMaintenanceCycle(cycleDays);
                task.setScheduledTime(scheduledTime);
                task.setStatus("待执行");
                maintenanceTaskMapper.insert(task);
                generated++;
            }
            scheduledTime = nextCycleTime(scheduledTime, cycleDays);
        }
        plan.setNextMaintenanceTime(scheduledTime);
        maintenancePlanMapper.update(plan);
        return generated;
    }

    private Date nextCycleTime(Date source, int cycleDays) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(source);
        calendar.add(Calendar.DAY_OF_YEAR, cycleDays);
        return calendar.getTime();
    }

    @Override
    public int createTask(MaintenanceTask task) {
        if (task.getStatus() == null || task.getStatus().trim().isEmpty()) {
            task.setStatus("待执行");
        }
        return maintenanceTaskMapper.insert(task);
    }

    @Override
    public MaintenanceTask getTaskById(Long id) {
        return maintenanceTaskMapper.selectById(id);
    }

    @Override
    public List<MaintenanceTask> getAllTasks(Long deviceId, String status, String startTime, String endTime) {
        Date start = parseDate(startTime, false);
        Date end = parseDate(endTime, true);
        return maintenanceTaskMapper.selectByFilters(deviceId, status, start, end);
    }

    @Override
    @Transactional
    public int executeTask(Long id, String executor, String executionResult, String remark) {
        MaintenanceTask task = maintenanceTaskMapper.selectById(id);
        if (task == null) {
            return 0;
        }
        if ("已执行".equals(task.getStatus())) {
            log.warn("Task id={} already executed", id);
            return 0;
        }

        Date executionTime = new Date();
        int rows = maintenanceTaskMapper.updateExecute(id, executor, executionResult, remark, executionTime, "已执行");

        Device device = deviceMapper.selectById(task.getDeviceId());
        MaintenanceRecord record = new MaintenanceRecord();
        record.setDeviceId(task.getDeviceId());
        record.setDeviceCode(device == null ? null : device.getDeviceCode());
        record.setFaultName(task.getMaintenanceType());
        record.setFaultDescription("Auto archived from maintenance task");
        record.setCauseAnalysis("Scheduled maintenance");
        record.setMaintenanceSteps(executionResult);
        record.setReplacedParts(null);
        record.setMaintenanceResult(executionResult);
        record.setMaintenancePerson(executor);
        record.setMaintenanceTime(executionTime);
        record.setRemark(remark);
        record.setStatus(1);
        maintenanceRecordService.addMaintenanceRecord(record);

        log.info("Executed maintenance task id={}, executor={}, archivedRecordDeviceId={}",
                id, executor, task.getDeviceId());
        return rows;
    }

    @Override
    public int cancelTask(Long id) {
        MaintenanceTask task = maintenanceTaskMapper.selectById(id);
        if (task == null || "已执行".equals(task.getStatus())) {
            return 0;
        }
        return maintenanceTaskMapper.updateStatus(id, "已取消");
    }

    private Date parseDate(String value, boolean endOfDay) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            String trimmed = value.trim();
            if (trimmed.length() == 10) {
                java.time.LocalDate date = java.time.LocalDate.parse(trimmed);
                java.time.LocalDateTime dt = endOfDay ? date.atTime(java.time.LocalTime.MAX.withNano(0)) : date.atStartOfDay();
                return java.sql.Timestamp.valueOf(dt);
            }
            java.time.LocalDateTime dt = java.time.LocalDateTime.parse(trimmed.replace('/', '-').replace('T', ' '));
            return java.sql.Timestamp.valueOf(dt);
        } catch (Exception ex) {
            log.warn("Failed to parse task filter date: {}", value);
            return null;
        }
    }
}
