package cn.tycoding.service;

import cn.tycoding.entity.WorkshopLayout;
import java.util.List;

public interface WorkshopLayoutService {
    /**
     * 添加车间布局
     * @param layout 车间布局
     * @return 影响行数
     */
    int addWorkshopLayout(WorkshopLayout layout);

    /**
     * 根据ID查询车间布局
     * @param id 布局ID
     * @return 车间布局
     */
    WorkshopLayout getWorkshopLayoutById(Long id);

    /**
     * 根据车间名称查询车间布局
     * @param workshopName 车间名称
     * @return 车间布局
     */
    WorkshopLayout getWorkshopLayoutByWorkshopName(String workshopName);

    /**
     * 更新车间布局
     * @param layout 车间布局
     * @return 影响行数
     */
    int updateWorkshopLayout(WorkshopLayout layout);

    /**
     * 更新车间布局状态
     * @param id 布局ID
     * @param status 状态
     * @return 影响行数
     */
    int updateWorkshopLayoutStatus(Long id, Integer status);

    /**
     * 删除车间布局
     * @param id 布局ID
     * @return 影响行数
     */
    int deleteWorkshopLayout(Long id);

    /**
     * 查询所有车间布局
     * @return 车间布局列表
     */
    List<WorkshopLayout> getAllWorkshopLayouts();

    /**
     * 根据状态查询车间布局
     * @param status 状态
     * @return 车间布局列表
     */
    List<WorkshopLayout> getWorkshopLayoutsByStatus(Integer status);
}