package cn.tycoding.controller;

import cn.tycoding.entity.AlarmDetails;
import cn.tycoding.entity.AnomalyRecord;
import cn.tycoding.entity.Alarm;
import cn.tycoding.entity.User;
import cn.tycoding.mapper.AlarmMapper;
import cn.tycoding.service.AlarmService;
import cn.tycoding.service.AlertIntelligentDiagnosisService;
import cn.tycoding.service.WorkflowHistoryService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class AlertControllerRetentionTest {

    @Test
    void listUsesDefaultWindowAndKeepsTheStatusFromTheDatabase() {
        AlarmService alarmService = mock(AlarmService.class);
        AlarmMapper alarmMapper = mock(AlarmMapper.class);
        AlertIntelligentDiagnosisService diagnosisService = mock(AlertIntelligentDiagnosisService.class);
        AlertController controller = new AlertController(alarmService, alarmMapper, diagnosisService);

        AlarmDetails alarm = new AlarmDetails();
        alarm.setId(10L);
        alarm.setStatusCode(1);
        when(alarmMapper.selectVisibleDetails(10)).thenReturn(Collections.singletonList(alarm));

        List<Map<String, Object>> result = controller.getAllAlerts(null);

        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).get("id"));
        assertEquals(1, result.get(0).get("status"));
        assertFalse(result.get(0).containsKey("anomalyValue"));
    }

    @Test
    void detailUsesRecordedEvidenceAndPreservesZero() {
        AlarmMapper alarmMapper = mock(AlarmMapper.class);
        AlertController controller = new AlertController(mock(AlarmService.class), alarmMapper,
                mock(AlertIntelligentDiagnosisService.class));
        Date eventTime = new Date(2_000L);
        AnomalyRecord event = new AnomalyRecord();
        event.setAnomalyValue(0.0);
        event.setNormalRange("  20–80  ");
        event.setAnomalyTime(eventTime);
        AlarmDetails alarm = new AlarmDetails();
        alarm.setId(10L);
        alarm.setAlarmTime(new Date(3_000L));
        alarm.setAnomaly(event);
        when(alarmMapper.selectDetailsById(10L)).thenReturn(alarm);

        Map<String, Object> result = controller.getAlertById(10L);

        assertEquals(0.0, result.get("anomalyValue"));
        assertEquals("20–80", result.get("normalRange"));
        assertEquals(eventTime, result.get("anomalyTime"));
        assertEquals(alarm.getAlarmTime(), result.get("alertTime"));

        alarm.setAnomaly(null);
        Map<String, Object> unmatched = controller.getAlertById(10L);
        for (String field : new String[]{"anomalyValue", "normalRange", "anomalyTime"}) {
            assertTrue(unmatched.containsKey(field));
            assertNull(unmatched.get(field));
        }
    }

    @Test
    void onlyTheSuccessfulCloseWritesWorkflowHistory() {
        AlarmService alarmService = mock(AlarmService.class);
        WorkflowHistoryService history = mock(WorkflowHistoryService.class);
        AlertController controller = new AlertController(alarmService, mock(AlarmMapper.class),
                mock(AlertIntelligentDiagnosisService.class));
        ReflectionTestUtils.setField(controller, "workflowHistoryService", history);
        Alarm alarm = new Alarm();
        alarm.setAlarmStatus("处理中");
        when(alarmService.getAlarmById(33L)).thenReturn(alarm);
        when(alarmService.processAlarm(33L, "leader", "完成复核")).thenReturn(1);
        when(alarmService.processAlarm(33L, "admin", "重复关闭")).thenReturn(0);

        assertEquals(1, controller.handleAlert(33L, "完成复核", signedIn(2L, "leader", 2)));
        assertEquals(0, controller.handleAlert(33L, "重复关闭", signedIn(1L, "admin", 1)));
        assertThrows(ResponseStatusException.class,
                () -> controller.handleAlert(33L, "越权关闭", signedIn(3L, "maintainer", 3)));
        verify(history).event(33L, null, null, "ALARM_HANDLED", 2L, "处理中", "已处理", "完成复核");
        verifyNoMoreInteractions(history);
    }

    private MockHttpServletRequest signedIn(Long id, String name, int role) {
        User user = new User();
        user.setId(id);
        user.setUsername(name);
        user.setRole(role);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession().setAttribute("user", user);
        return request;
    }
}
