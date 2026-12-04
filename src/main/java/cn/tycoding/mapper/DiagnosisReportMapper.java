package cn.tycoding.mapper;

import cn.tycoding.entity.DiagnosisReport;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DiagnosisReportMapper {

    int insert(DiagnosisReport diagnosisReport);

    DiagnosisReport selectById(Long id);

    DiagnosisReport selectByAnomalyRecordId(Long anomalyRecordId);

    DiagnosisReport selectByAlarmId(Long alarmId);

    List<DiagnosisReport> selectByDeviceId(@Param("deviceId") Long deviceId);
}
