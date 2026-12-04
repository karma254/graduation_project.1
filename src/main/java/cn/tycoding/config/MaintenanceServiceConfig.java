package cn.tycoding.config;

import cn.tycoding.mapper.MaintenanceExecutionMapper;
import cn.tycoding.mapper.MaintenanceRecordMapper;
import cn.tycoding.service.MaintenanceExecutionService;
import cn.tycoding.service.MaintenanceRecordService;
import cn.tycoding.service.impl.MaintenanceExecutionServiceImpl;
import cn.tycoding.service.impl.MaintenanceRecordServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MaintenanceServiceConfig {

    @Bean
    public MaintenanceRecordService maintenanceRecordService(MaintenanceRecordMapper maintenanceRecordMapper) {
        return new MaintenanceRecordServiceImpl(maintenanceRecordMapper);
    }

    @Bean
    public MaintenanceExecutionService maintenanceExecutionService(MaintenanceExecutionMapper maintenanceExecutionMapper) {
        return new MaintenanceExecutionServiceImpl(maintenanceExecutionMapper);
    }
}
