package cn.tycoding.service;

import cn.tycoding.entity.MaintenancePlan;

import java.util.List;

public interface MaintenancePlanService {
    int createPlan(MaintenancePlan plan);

    int updatePlan(MaintenancePlan plan);

    int deletePlan(Long id);

    MaintenancePlan getPlanById(Long id);

    List<MaintenancePlan> getAllPlans();

    List<MaintenancePlan> getPlansByDeviceId(Long deviceId);
}
