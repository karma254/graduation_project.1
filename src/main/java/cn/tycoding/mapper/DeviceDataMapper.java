package cn.tycoding.mapper;

import cn.tycoding.entity.DeviceData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DeviceDataMapper {
    int insert(DeviceData deviceData);

    DeviceData selectById(Long id);

    List<DeviceData> selectByDeviceId(Long deviceId);

    DeviceData selectLatestByDeviceId(Long deviceId);

    List<DeviceData> selectAll();

    List<DeviceData> selectByDeviceIdAndTimeRange(@Param("deviceId") Long deviceId,
                                                  @Param("startTime") String startTime,
                                                  @Param("endTime") String endTime);
}
