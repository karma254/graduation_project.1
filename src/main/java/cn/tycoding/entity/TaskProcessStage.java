package cn.tycoding.entity;

/** Read-only stages derived from the task and its execution, never from a percentage. */
public enum TaskProcessStage {
    UNASSIGNED("待分派", "等待管理员或班组长分派负责人"),
    PENDING_START("待执行", "已分派负责人，等待开始执行"),
    IN_PROGRESS("执行中", "负责人正在执行任务"),
    PENDING_REVIEW("待复核", "维修结果已提交，等待班组长或管理员复核"),
    REWORK("退回整改", "复核未通过，负责人须按退回意见整改后再次提交"),
    COMPLETED("已完成", "任务已完成"),
    HISTORICAL_COMPLETED("历史已完成", "任务已标记完成，但缺少完整的维修执行或复核依据"),
    CANCELLED("已取消", "任务已取消，不计为完成"),
    EXECUTION_FAILED("执行异常", "存在历史执行失败记录，请由班组长核实处理"),
    RECORD_MISMATCH("记录待核对", "任务与维修执行状态不一致，请由班组长核实处理");

    private final String label;
    private final String detail;

    TaskProcessStage(String label, String detail) {
        this.label = label;
        this.detail = detail;
    }

    public String getLabel() { return label; }
    public String getDetail() { return detail; }

    public static TaskProcessStage of(Task task) {
        Integer status = task.getStatus();
        if (status == null || status < 0 || status > 3) return RECORD_MISMATCH;
        boolean maintenance = "1".equals(task.getTaskType()) || "3".equals(task.getTaskType());
        if (!maintenance) {
            if (status == 2) return COMPLETED;
            if (status == 3) return CANCELLED;
            if (status == 1) return IN_PROGRESS;
            return task.getUserId() == null ? UNASSIGNED : PENDING_START;
        }
        Integer execution = task.getExecutionStatus();
        if (task.getExecutionId() == null) {
            if (status == 2) return HISTORICAL_COMPLETED;
            if (status == 3) return CANCELLED;
            if (status == 1) return RECORD_MISMATCH;
            return task.getUserId() == null ? UNASSIGNED : PENDING_START;
        }
        if (status == 2 && Integer.valueOf(4).equals(execution)) {
            return Integer.valueOf(1).equals(task.getExecutionReviewResult())
                    && task.getExecutionReviewerId() != null && task.getExecutionReviewTime() != null
                    ? COMPLETED : HISTORICAL_COMPLETED;
        }
        if (status == 2 || status == 3 || task.getUserId() == null) return RECORD_MISMATCH;
        if (Integer.valueOf(0).equals(execution)) return PENDING_START;
        if (status != 1) return RECORD_MISMATCH;
        if (Integer.valueOf(1).equals(execution)) return IN_PROGRESS;
        if (Integer.valueOf(2).equals(execution)) return PENDING_REVIEW;
        if (Integer.valueOf(5).equals(execution)) return REWORK;
        if (Integer.valueOf(3).equals(execution)) return EXECUTION_FAILED;
        return RECORD_MISMATCH;
    }
}
