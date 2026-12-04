package cn.tycoding.mapper;

import cn.tycoding.entity.Device;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DeviceMapper {
    /**
     * 插入设备记录
     * @param device 设备记录
     * @return 影响行数
     */
    int insert(Device device);

    /**
     * 根据ID查询设备记录
     * @param id 设备ID
     * @return 设备记录
     */
    Device selectById(Long id);

    /**
     * 根据设备编码查询设备记录
     * @param deviceCode 设备编码
     * @return 设备记录
     */
    Device selectByDeviceCode(String deviceCode);

    /**
     * 更新设备记录
     * @param device 设备记录
     * @return 影响行数
     */
    int update(Device device);

    /**
     * 更新设备状态
     * @param id 设备ID
     * @param status 状态
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    int refreshStatusesFromAlarms(@Param("deviceIds") List<Long> deviceIds);

    /**
     * 删除设备记录
     * @param id 设备ID
     * @return 影响行数
     */
    int delete(Long id);

    /**
     * 查询所有设备记录
     * @return 设备记录列表
     */
    List<Device> selectAll();

    /**
     * 根据设备类型查询设备记录
     * @param deviceType 设备类型
     * @return 设备记录列表
     */
    List<Device> selectByDeviceType(String deviceType);

    /**
     * 根据车间查询设备记录
     * @param workshop 车间
     * @return 设备记录列表
     */
    List<Device> selectByWorkshop(String workshop);

    /**
     * 分页组合查询设备
     */
    List<Device> selectDevicePage(@Param("deviceCode") String deviceCode,
                                  @Param("deviceType") String deviceType,
                                  @Param("workshop") String workshop,
                                  @Param("status") Integer status,
                                  @Param("offset") int offset,
                                  @Param("size") int size);

    /**
     * 统计组合条件下设备总数
     */
    long countDevices(@Param("deviceCode") String deviceCode,
                      @Param("deviceType") String deviceType,
                      @Param("workshop") String workshop,
                      @Param("status") Integer status);
}
