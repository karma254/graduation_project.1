package cn.tycoding.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Date;

public class Task {
    private Long id;
    private String taskName;
    private String taskType;
    private Long userId;
    private Long deviceId;
    /** Source in the alarm table used by the current alert center. */
    private Long alarmId;
    private String taskContent;
    private Integer status;
    private Date startTime;
    private Date endTime;
    private String remark;
    private Date createTime;
    private Date updateTime;
    // Populated by the task query's execution join; never written by task updates.
    private Long executionId;
    private Integer executionStatus;
    private Integer executionReviewResult;
    private Long executionReviewerId;
    private Date executionReviewTime;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Long getExecutionId() { return executionId; }
    public void setExecutionId(Long executionId) { this.executionId = executionId; }
    @JsonIgnore
    public Integer getExecutionStatus() { return executionStatus; }
    public void setExecutionStatus(Integer executionStatus) { this.executionStatus = executionStatus; }
    @JsonIgnore
    public Integer getExecutionReviewResult() { return executionReviewResult; }
    public void setExecutionReviewResult(Integer value) { this.executionReviewResult = value; }
    @JsonIgnore
    public Long getExecutionReviewerId() { return executionReviewerId; }
    public void setExecutionReviewerId(Long value) { this.executionReviewerId = value; }
    @JsonIgnore
    public Date getExecutionReviewTime() { return executionReviewTime; }
    public void setExecutionReviewTime(Date value) { this.executionReviewTime = value; }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public TaskProcessStage getProcessStage() { return TaskProcessStage.of(this); }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public String getProcessStageLabel() {
        if (getProcessStage() == TaskProcessStage.IN_PROGRESS) {
            return isMaintenance() ? "维修中" : "处理中";
        }
        return getProcessStage().getLabel();
    }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public String getProcessStageDetail() {
        if (getProcessStage() == TaskProcessStage.COMPLETED) {
            return isMaintenance() ? "维修结果已复核通过，关联任务自动完成" : "负责人已标记一般任务完成";
        }
        return getProcessStage().getDetail();
    }

    private boolean isMaintenance() { return "1".equals(taskType) || "3".equals(taskType); }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTaskName() {
        return taskName;
    }

    public void setTaskName(String taskName) {
        this.taskName = taskName;
    }

    public String getTaskType() {
        return taskType;
    }

    public void setTaskType(String taskType) {
        this.taskType = taskType;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(Long deviceId) {
        this.deviceId = deviceId;
    }

    public Long getAlarmId() {
        return alarmId;
    }

    public void setAlarmId(Long alarmId) {
        this.alarmId = alarmId;
    }

    public String getTaskContent() {
        return taskContent;
    }

    public void setTaskContent(String taskContent) {
        this.taskContent = taskContent;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Date getStartTime() {
        return startTime;
    }

    public void setStartTime(Date startTime) {
        this.startTime = startTime;
    }

    public Date getEndTime() {
        return endTime;
    }

    public void setEndTime(Date endTime) {
        this.endTime = endTime;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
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
