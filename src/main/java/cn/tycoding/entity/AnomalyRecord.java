package cn.tycoding.entity;

import java.util.Date;

public class AnomalyRecord {
    private Long id;
    private Long deviceId;
    private Date anomalyTime;
    private String anomalyType;
    private Double anomalyValue;
    private String normalRange;
    private String description;
    private Integer status;
    private Date createTime;
    private Date updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(Long deviceId) {
        this.deviceId = deviceId;
    }

    public Date getAnomalyTime() {
        return anomalyTime;
    }

    public void setAnomalyTime(Date anomalyTime) {
        this.anomalyTime = anomalyTime;
    }

    public String getAnomalyType() {
        return anomalyType;
    }

    public void setAnomalyType(String anomalyType) {
        this.anomalyType = anomalyType;
    }

    public Double getAnomalyValue() {
        return anomalyValue;
    }

    public void setAnomalyValue(Double anomalyValue) {
        this.anomalyValue = anomalyValue;
    }

    public String getNormalRange() {
        return normalRange;
    }

    public void setNormalRange(String normalRange) {
        this.normalRange = normalRange;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
}
