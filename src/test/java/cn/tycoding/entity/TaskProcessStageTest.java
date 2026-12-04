package cn.tycoding.entity;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.util.Date;
import static org.junit.jupiter.api.Assertions.*;

class TaskProcessStageTest {
    @Test
    void repairStageFollowsAssignmentSubmissionReworkAndApproval() {
        Task task = repair(0);
        assertEquals(TaskProcessStage.UNASSIGNED, task.getProcessStage());
        task.setUserId(9L);
        assertEquals(TaskProcessStage.PENDING_START, task.getProcessStage());
        task.setExecutionId(20L);
        task.setStatus(1);
        task.setExecutionStatus(1);
        assertEquals(TaskProcessStage.IN_PROGRESS, task.getProcessStage());
        task.setExecutionStatus(2);
        assertEquals(TaskProcessStage.PENDING_REVIEW, task.getProcessStage());
        task.setExecutionStatus(5);
        assertEquals(TaskProcessStage.REWORK, task.getProcessStage());
        task.setExecutionStatus(2);
        assertEquals(TaskProcessStage.PENDING_REVIEW, task.getProcessStage());
        task.setExecutionStatus(4);
        task.setStatus(2);
        task.setExecutionReviewResult(1);
        task.setExecutionReviewerId(2L);
        task.setExecutionReviewTime(new Date());
        assertEquals(TaskProcessStage.COMPLETED, task.getProcessStage());
    }

    @Test
    void historicalCompletionAndContradictoryRecordsRemainExplicit() {
        Task task = repair(2);
        assertEquals(TaskProcessStage.HISTORICAL_COMPLETED, task.getProcessStage());
        task.setExecutionId(20L);
        task.setExecutionStatus(4);
        assertEquals(TaskProcessStage.HISTORICAL_COMPLETED, task.getProcessStage());
        task.setExecutionStatus(1);
        assertEquals(TaskProcessStage.RECORD_MISMATCH, task.getProcessStage());
        task.setStatus(1);
        task.setExecutionId(null);
        assertEquals(TaskProcessStage.RECORD_MISMATCH, task.getProcessStage());
    }

    @Test
    void generalTaskCompletionDoesNotClaimMaintenanceReview() {
        Task task = repair(2);
        task.setTaskType("2");
        assertEquals(TaskProcessStage.COMPLETED, task.getProcessStage());
        assertEquals("负责人已标记一般任务完成", task.getProcessStageDetail());
        task.setStatus(3);
        assertEquals(TaskProcessStage.CANCELLED, task.getProcessStage());
    }

    @Test
    void clientCannotForgeExecutionEvidenceOrComputedStage() throws Exception {
        ObjectMapper json = new ObjectMapper();
        Task task = json.readValue("{\"taskType\":\"1\",\"status\":2,\"executionId\":20,"
                + "\"executionStatus\":4,\"executionReviewResult\":1,"
                + "\"processStage\":\"COMPLETED\",\"processStageLabel\":\"已完成\"}", Task.class);
        assertNull(task.getExecutionId());
        assertNull(task.getExecutionStatus());
        assertEquals(TaskProcessStage.HISTORICAL_COMPLETED, task.getProcessStage());
        String response = json.writeValueAsString(task);
        assertTrue(response.contains("HISTORICAL_COMPLETED"));
        assertFalse(response.contains("progress"));
    }

    private Task repair(int status) {
        Task task = new Task();
        task.setTaskType("1");
        task.setStatus(status);
        return task;
    }
}
