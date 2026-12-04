package cn.tycoding.controller;

import cn.tycoding.entity.WorkshopLayout;
import cn.tycoding.service.WorkshopLayoutService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workshop/layout")
public class WorkshopLayoutController {

    @Autowired
    private WorkshopLayoutService workshopLayoutService;

    /**
     * 添加车间布局
     * @param layout 车间布局
     * @return 影响行数
     */
    @PostMapping("/add")
    public int addWorkshopLayout(@RequestBody WorkshopLayout layout) {
        return workshopLayoutService.addWorkshopLayout(layout);
    }

    /**
     * 根据ID查询车间布局
     * @param id 布局ID
     * @return 车间布局
     */
    @GetMapping("/get/{id}")
    public WorkshopLayout getWorkshopLayoutById(@PathVariable Long id) {
        return workshopLayoutService.getWorkshopLayoutById(id);
    }

    /**
     * 根据车间名称查询车间布局
     * @param workshopName 车间名称
     * @return 车间布局
     */
    @GetMapping("/workshop/{workshopName}")
    public WorkshopLayout getWorkshopLayoutByWorkshopName(@PathVariable String workshopName) {
        return workshopLayoutService.getWorkshopLayoutByWorkshopName(workshopName);
    }

    /**
     * 更新车间布局
     * @param layout 车间布局
     * @return 影响行数
     */
    @PutMapping("/update")
    public int updateWorkshopLayout(@RequestBody WorkshopLayout layout) {
        return workshopLayoutService.updateWorkshopLayout(layout);
    }

    /**
     * 更新车间布局状态
     * @param id 布局ID
     * @param status 状态
     * @return 影响行数
     */
    @PutMapping("/status/{id}/{status}")
    public int updateWorkshopLayoutStatus(@PathVariable Long id, @PathVariable Integer status) {
        return workshopLayoutService.updateWorkshopLayoutStatus(id, status);
    }

    /**
     * 删除车间布局
     * @param id 布局ID
     * @return 影响行数
     */
    @DeleteMapping("/delete/{id}")
    public int deleteWorkshopLayout(@PathVariable Long id) {
        return workshopLayoutService.deleteWorkshopLayout(id);
    }

    /**
     * 查询所有车间布局
     * @return 车间布局列表
     */
    @GetMapping("/list")
    public List<WorkshopLayout> getAllWorkshopLayouts() {
        return workshopLayoutService.getAllWorkshopLayouts();
    }

    /**
     * 根据状态查询车间布局
     * @param status 状态
     * @return 车间布局列表
     */
    @GetMapping("/status/{status}")
    public List<WorkshopLayout> getWorkshopLayoutsByStatus(@PathVariable Integer status) {
        return workshopLayoutService.getWorkshopLayoutsByStatus(status);
    }
}