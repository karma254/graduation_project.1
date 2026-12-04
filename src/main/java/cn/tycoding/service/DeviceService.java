package cn.tycoding.service;

import cn.tycoding.entity.Device;
import cn.tycoding.entity.DeviceData;

import java.util.List;
import java.util.Map;

public interface DeviceService {
    /**
     * 娣诲姞璁惧
     * @param device 璁惧淇℃伅
     * @return 褰卞搷琛屾暟
     */
    int addDevice(Device device);

    /**
     * 鏍规嵁ID鏌ヨ璁惧
     * @param id 璁惧ID
     * @return 璁惧淇℃伅
     */
    Device getDeviceById(Long id);

    /**
     * 鏍规嵁璁惧缂栫爜鏌ヨ璁惧
     * @param deviceCode 璁惧缂栫爜
     * @return 璁惧淇℃伅
     */
    Device getDeviceByCode(String deviceCode);

    /**
     * 鏇存柊璁惧淇℃伅
     * @param device 璁惧淇℃伅
     * @return 褰卞搷琛屾暟
     */
    int updateDevice(Device device);

    /**
     * 鏇存柊璁惧鐘舵€?
     * @param id 璁惧ID
     * @param status 鐘舵€?
     * @return 褰卞搷琛屾暟
     */
    int updateDeviceStatus(Long id, Integer status);

    int refreshStatusesFromAlarms(List<Long> deviceIds);

    /**
     * 鍒犻櫎璁惧
     * @param id 璁惧ID
     * @return 褰卞搷琛屾暟
     */
    int deleteDevice(Long id);

    /**
     * 鏌ヨ鎵€鏈夎澶?
     * @return 璁惧鍒楄〃
     */
    List<Device> getAllDevices();

    /**
     * 鏍规嵁璁惧绫诲瀷鏌ヨ璁惧
     * @param deviceType 璁惧绫诲瀷
     * @return 璁惧鍒楄〃
     */
    List<Device> getDevicesByType(String deviceType);

    /**
     * 鏍规嵁杞﹂棿鏌ヨ璁惧
     * @param workshop 杞﹂棿
     * @return 璁惧鍒楄〃
     */
    List<Device> getDevicesByWorkshop(String workshop);

    /**
     * 组合条件分页查询设备
     */
    Map<String, Object> queryDevices(String deviceCode, String deviceType, String workshop, Integer status, int page, int size);

    /**
     * 娣诲姞璁惧鏁版嵁
     * @param deviceData 璁惧鏁版嵁
     * @return 褰卞搷琛屾暟
     */
    int addDeviceData(DeviceData deviceData);

    /**
     * 鏍规嵁璁惧ID鏌ヨ璁惧鏁版嵁
     * @param deviceId 璁惧ID
     * @return 璁惧鏁版嵁鍒楄〃
     */
    List<DeviceData> getDeviceDataByDeviceId(Long deviceId);

    /**
     * 鏍规嵁璁惧ID鍜屾椂闂磋寖鍥存煡璇㈣澶囨暟鎹?
     * @param deviceId 璁惧ID
     * @param startTime 寮€濮嬫椂闂?
     * @param endTime 缁撴潫鏃堕棿
     * @return 璁惧鏁版嵁鍒楄〃
     */
    List<DeviceData> getDeviceDataByTimeRange(Long deviceId, String startTime, String endTime);
}
