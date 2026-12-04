package cn.tycoding.mapper;

import cn.tycoding.entity.MaintenanceTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

@Mapper
public interface MaintenanceTaskMapper {
    int insert(MaintenanceTask task);

    MaintenanceTask selectById(Long id);

    MaintenanceTask selectByPlanIdAndScheduledTime(@Param("planId") Long planId, @Param("scheduledTime") Date scheduledTime);

    List<MaintenanceTask> selectAll();

    List<MaintenanceTask> selectByFilters(@Param("deviceId") Long deviceId,
                                          @Param("status") String status,
                                          @Param("startTime") Date startTime,
                                          @Param("endTime") Date endTime);

    int updateExecute(@Param("id") Long id,
                      @Param("executor") String executor,
                      @Param("executionResult") String executionResult,
                      @Param("remark") String remark,
                      @Param("executionTime") Date executionTime,
                      @Param("status") String status);

    int updateStatus(@Param("id") Long id, @Param("status") String status);
}
