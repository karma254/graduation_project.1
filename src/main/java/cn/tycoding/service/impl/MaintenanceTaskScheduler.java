package cn.tycoding.service.impl;

import cn.tycoding.service.MaintenanceTaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MaintenanceTaskScheduler {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceTaskScheduler.class);

    private final MaintenanceTaskService maintenanceTaskService;

    public MaintenanceTaskScheduler(MaintenanceTaskService maintenanceTaskService) {
        this.maintenanceTaskService = maintenanceTaskService;
    }

    @Scheduled(cron = "0 0 0 * * ?")
    public void generateDueMaintenanceTasks() {
        int generated = maintenanceTaskService.generateDueTasks();
        log.info("Scheduled maintenance task generation finished, generated={}", generated);
    }
}
