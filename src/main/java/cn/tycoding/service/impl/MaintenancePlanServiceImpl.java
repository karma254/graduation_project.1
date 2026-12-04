package cn.tycoding.service.impl;

import cn.tycoding.entity.MaintenancePlan;
import cn.tycoding.mapper.MaintenancePlanMapper;
import cn.tycoding.service.MaintenancePlanService;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Service
public class MaintenancePlanServiceImpl implements MaintenancePlanService {

    private final MaintenancePlanMapper maintenancePlanMapper;

    public MaintenancePlanServiceImpl(MaintenancePlanMapper maintenancePlanMapper) {
        this.maintenancePlanMapper = maintenancePlanMapper;
    }

    @Override
    public int createPlan(MaintenancePlan plan) {
        if (plan.getMaintenanceCycle() == null || plan.getMaintenanceCycle() <= 0) {
            plan.setMaintenanceCycle(1);
        }
        if (plan.getNextMaintenanceTime() == null) {
            plan.setNextMaintenanceTime(new Date());
        }
        return maintenancePlanMapper.insert(plan);
    }

    @Override
    public int updatePlan(MaintenancePlan plan) {
        return maintenancePlanMapper.update(plan);
    }

    @Override
    public int deletePlan(Long id) {
        return maintenancePlanMapper.delete(id);
    }

    @Override
    public MaintenancePlan getPlanById(Long id) {
        return maintenancePlanMapper.selectById(id);
    }

    @Override
    public List<MaintenancePlan> getAllPlans() {
        return maintenancePlanMapper.selectAll();
    }

    @Override
    public List<MaintenancePlan> getPlansByDeviceId(Long deviceId) {
        return maintenancePlanMapper.selectByDeviceId(deviceId);
    }
}
