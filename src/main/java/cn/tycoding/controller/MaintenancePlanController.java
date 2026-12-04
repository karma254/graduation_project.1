package cn.tycoding.controller;

import cn.tycoding.entity.MaintenancePlan;
import cn.tycoding.service.MaintenancePlanService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/maintenance/plan")
public class MaintenancePlanController {

    private final MaintenancePlanService maintenancePlanService;

    public MaintenancePlanController(MaintenancePlanService maintenancePlanService) {
        this.maintenancePlanService = maintenancePlanService;
    }

    @PostMapping("/add")
    public int createPlan(@RequestBody MaintenancePlan plan) {
        return maintenancePlanService.createPlan(plan);
    }

    @PutMapping("/update")
    public int updatePlan(@RequestBody MaintenancePlan plan) {
        return maintenancePlanService.updatePlan(plan);
    }

    @DeleteMapping("/delete/{id}")
    public int deletePlan(@PathVariable("id") Long id) {
        return maintenancePlanService.deletePlan(id);
    }

    @GetMapping("/get/{id}")
    public MaintenancePlan getPlanById(@PathVariable("id") Long id) {
        return maintenancePlanService.getPlanById(id);
    }

    @GetMapping("/list")
    public List<MaintenancePlan> getAllPlans() {
        return maintenancePlanService.getAllPlans();
    }

    @GetMapping("/device/{deviceId}")
    public List<MaintenancePlan> getPlansByDeviceId(@PathVariable("deviceId") Long deviceId) {
        return maintenancePlanService.getPlansByDeviceId(deviceId);
    }
}
