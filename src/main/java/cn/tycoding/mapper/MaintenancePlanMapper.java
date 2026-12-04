package cn.tycoding.mapper;

import cn.tycoding.entity.MaintenancePlan;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

@Mapper
public interface MaintenancePlanMapper {
    int insert(MaintenancePlan plan);

    int update(MaintenancePlan plan);

    int delete(Long id);

    MaintenancePlan selectById(Long id);

    List<MaintenancePlan> selectAll();

    List<MaintenancePlan> selectByDeviceId(Long deviceId);

    List<MaintenancePlan> selectDuePlans(@Param("currentTime") Date currentTime);
}
