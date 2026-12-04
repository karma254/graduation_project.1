package cn.tycoding.service.impl;

import cn.tycoding.entity.AnomalyVerification;
import cn.tycoding.mapper.AnomalyVerificationMapper;
import cn.tycoding.service.AnomalyVerificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AnomalyVerificationServiceImpl implements AnomalyVerificationService {

    @Autowired
    private AnomalyVerificationMapper anomalyVerificationMapper;

    @Override
    public int submitVerification(AnomalyVerification verification) {
        verification.setStatus(1); // 1-已核实
        return anomalyVerificationMapper.insert(verification);
    }

    @Override
    public AnomalyVerification getVerificationById(Long id) {
        return anomalyVerificationMapper.selectById(id);
    }

    @Override
    public AnomalyVerification getVerificationByAlertId(Long alertId) {
        return anomalyVerificationMapper.selectByAlertId(alertId);
    }

    @Override
    public AnomalyVerification getVerificationByAnomalyId(Long anomalyId) {
        return anomalyVerificationMapper.selectByAnomalyId(anomalyId);
    }

    @Override
    public List<AnomalyVerification> getVerificationsByUserId(Long userId) {
        return anomalyVerificationMapper.selectByUserId(userId);
    }

    @Override
    public int updateVerification(AnomalyVerification verification) {
        return anomalyVerificationMapper.update(verification);
    }

    @Override
    public int updateVerificationStatus(Long id, Integer status) {
        return anomalyVerificationMapper.updateStatus(id, status);
    }

    @Override
    public List<AnomalyVerification> getAllVerifications() {
        return anomalyVerificationMapper.selectAll();
    }

    @Override
    public List<AnomalyVerification> getVerificationsByStatus(Integer status) {
        return anomalyVerificationMapper.selectByStatus(status);
    }
}