package cn.tycoding.entity;

import java.util.Date;

public class DiagnosisReport {
    private Long id;
    private Long anomalyRecordId;
    private Long alarmId;
    private Date diagnosisTime;
    private String possibleFaults;
    private String recommendedSolutions;
    private Double diagnosisConfidence;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAnomalyRecordId() {
        return anomalyRecordId;
    }

    public void setAnomalyRecordId(Long anomalyRecordId) {
        this.anomalyRecordId = anomalyRecordId;
    }

    public Long getAlarmId() {
        return alarmId;
    }

    public void setAlarmId(Long alarmId) {
        this.alarmId = alarmId;
    }

    public Date getDiagnosisTime() {
        return diagnosisTime;
    }

    public void setDiagnosisTime(Date diagnosisTime) {
        this.diagnosisTime = diagnosisTime;
    }

    public String getPossibleFaults() {
        return possibleFaults;
    }

    public void setPossibleFaults(String possibleFaults) {
        this.possibleFaults = possibleFaults;
    }

    public String getRecommendedSolutions() {
        return recommendedSolutions;
    }

    public void setRecommendedSolutions(String recommendedSolutions) {
        this.recommendedSolutions = recommendedSolutions;
    }

    public Double getDiagnosisConfidence() {
        return diagnosisConfidence;
    }

    public void setDiagnosisConfidence(Double diagnosisConfidence) {
        this.diagnosisConfidence = diagnosisConfidence;
    }
}
