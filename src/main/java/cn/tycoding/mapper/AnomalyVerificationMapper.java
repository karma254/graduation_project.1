package cn.tycoding.mapper;

import cn.tycoding.entity.AnomalyVerification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AnomalyVerificationMapper {
    /**
     * 插入异常核实记录
     * @param verification 异常核实记录
     * @return 影响行数
     */
    int insert(AnomalyVerification verification);

    /**
     * 根据ID查询异常核实记录
     * @param id 记录ID
     * @return 异常核实记录
     */
    AnomalyVerification selectById(Long id);

    /**
     * 根据告警ID查询异常核实记录
     * @param alertId 告警ID
     * @return 异常核实记录
     */
    AnomalyVerification selectByAlertId(Long alertId);

    /**
     * 根据异常ID查询异常核实记录
     * @param anomalyId 异常ID
     * @return 异常核实记录
     */
    AnomalyVerification selectByAnomalyId(Long anomalyId);

    /**
     * 根据用户ID查询异常核实记录
     * @param userId 用户ID
     * @return 异常核实记录列表
     */
    List<AnomalyVerification> selectByUserId(Long userId);

    /**
     * 更新异常核实记录
     * @param verification 异常核实记录
     * @return 影响行数
     */
    int update(AnomalyVerification verification);

    /**
     * 更新异常核实状态
     * @param id 记录ID
     * @param status 状态
     * @return 影响行数
     */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 查询所有异常核实记录
     * @return 异常核实记录列表
     */
    List<AnomalyVerification> selectAll();

    /**
     * 根据状态查询异常核实记录
     * @param status 状态
     * @return 异常核实记录列表
     */
    List<AnomalyVerification> selectByStatus(Integer status);
}