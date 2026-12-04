package cn.tycoding.service.impl;

import cn.tycoding.entity.MaintenanceExecution;
import cn.tycoding.mapper.MaintenanceExecutionMapper;
import cn.tycoding.service.MaintenanceExecutionService;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class MaintenanceExecutionServiceImpl implements MaintenanceExecutionService {

    private final MaintenanceExecutionMapper maintenanceExecutionMapper;

    public MaintenanceExecutionServiceImpl(MaintenanceExecutionMapper maintenanceExecutionMapper) {
        this.maintenanceExecutionMapper = maintenanceExecutionMapper;
    }

    @Override
    public int startExecution(MaintenanceExecution execution) {
        execution.setStatus(1); // 1-执行中
        execution.setStartTime(new Date());
        return maintenanceExecutionMapper.insert(execution);
    }

    @Override
    public int completeExecution(Long id, String executionResult, String remark) {
        return maintenanceExecutionMapper.submitIfEditable(id, executionResult, remark);
    }

    @Override
    public int reviewExecution(Long id, Long reviewerId, boolean approved, String reviewRemark) {
        return maintenanceExecutionMapper.reviewIfPending(id, reviewerId,
                approved ? 4 : 5, approved ? 1 : 0, reviewRemark);
    }

    @Override
    public MaintenanceExecution getExecutionById(Long id) {
        return maintenanceExecutionMapper.selectById(id);
    }

    @Override
    public List<MaintenanceExecution> getExecutionsByDeviceId(Long deviceId) {
        return maintenanceExecutionMapper.selectByDeviceId(deviceId);
    }

    @Override
    public List<MaintenanceExecution> getExecutionsByFaultId(Long faultId) {
        return maintenanceExecutionMapper.selectByFaultId(faultId);
    }

    @Override
    public List<MaintenanceExecution> getExecutionsByUserId(Long userId) {
        return maintenanceExecutionMapper.selectByUserId(userId);
    }

    @Override
    public List<MaintenanceExecution> getExecutionsByTaskId(Long taskId) {
        return maintenanceExecutionMapper.selectByTaskId(taskId);
    }

    @Override
    public int updateExecution(MaintenanceExecution execution) {
        return maintenanceExecutionMapper.updateDetailsIfEditable(execution);
    }

    @Override
    public int updateExecutionStatus(Long id, Integer status) {
        return maintenanceExecutionMapper.updateStatus(id, status);
    }

    @Override
    public List<MaintenanceExecution> getAllExecutions() {
        return maintenanceExecutionMapper.selectAll();
    }

    @Override
    public List<MaintenanceExecution> getExecutionsByStatus(Integer status) {
        return maintenanceExecutionMapper.selectByStatus(status);
    }

    @Override
    public int countListRows(Integer status, String deviceCode, Long userId) {
        return maintenanceExecutionMapper.countListRows(status, deviceCode, userId);
    }

    @Override
    public List<Map<String, Object>> getListRows(Integer status, String deviceCode, Long userId,
                                                  long offset, int pageSize) {
        return maintenanceExecutionMapper.selectListRows(status, deviceCode, userId, offset, pageSize);
    }
}
