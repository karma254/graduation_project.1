package cn.tycoding.mapper;

import cn.tycoding.entity.WorkshopLayout;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WorkshopLayoutMapper {
    /**
     * 插入车间布局
     * @param layout 车间布局
     * @return 影响行数
     */
    int insert(WorkshopLayout layout);

    /**
     * 根据ID查询车间布局
     * @param id 布局ID
     * @return 车间布局
     */
    WorkshopLayout selectById(Long id);

    /**
     * 根据车间名称查询车间布局
     * @param workshopName 车间名称
     * @return 车间布局
     */
    WorkshopLayout selectByWorkshopName(String workshopName);

    /**
     * 更新车间布局
     * @param layout 车间布局
     * @return 影响行数
     */
    int update(WorkshopLayout layout);

    /**
     * 更新车间布局状态
     * @param id 布局ID
     * @param status 状态
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 删除车间布局
     * @param id 布局ID
     * @return 影响行数
     */
    int delete(Long id);

    /**
     * 查询所有车间布局
     * @return 车间布局列表
     */
    List<WorkshopLayout> selectAll();

    /**
     * 根据状态查询车间布局
     * @param status 状态
     * @return 车间布局列表
     */
    List<WorkshopLayout> selectByStatus(Integer status);
}