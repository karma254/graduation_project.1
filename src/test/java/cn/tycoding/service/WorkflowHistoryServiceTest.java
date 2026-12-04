package cn.tycoding.service;

import cn.tycoding.entity.MaintenanceExecution;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;

class WorkflowHistoryServiceTest {
    @Test
    void everyReviewAddsAnImmutableDecisionAndTimelineEvent() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        WorkflowHistoryService service = new WorkflowHistoryService(jdbc);
        MaintenanceExecution execution = new MaintenanceExecution();
        execution.setId(12L);
        execution.setTaskId(5L);
        execution.setStatus(2);

        service.review(execution, 7L, false, "返工");
        service.review(execution, 7L, true, "通过");

        List<String> statements = mockingDetails(jdbc).getInvocations().stream()
                .filter(invocation -> "update".equals(invocation.getMethod().getName()))
                .map(invocation -> (String) invocation.getArgument(0))
                .collect(Collectors.toList());
        assertEquals(4, statements.size());
        assertEquals(2, statements.stream().filter(sql -> sql.startsWith(
                "INSERT INTO maintenance_execution_review")).count());
        assertEquals(2, statements.stream().filter(sql -> sql.startsWith(
                "INSERT INTO workflow_event")).count());
        assertTrue(statements.stream().noneMatch(sql -> sql.startsWith("UPDATE") || sql.startsWith("DELETE")));
    }
}
