package cn.tycoding.service;

import cn.tycoding.mapper.AlertMapper;
import cn.tycoding.service.impl.AlertServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlertServiceImplTest {

    private AlertMapper alertMapper;
    private AlertServiceImpl alertService;

    @BeforeEach
    void setUp() {
        alertMapper = mock(AlertMapper.class);
        alertService = new AlertServiceImpl();
        ReflectionTestUtils.setField(alertService, "alertMapper", alertMapper);
    }

    @Test
    void handleAlertMarksAlertAsHandled() {
        when(alertMapper.updateHandleInfo(
                ArgumentMatchers.eq(7L),
                ArgumentMatchers.eq("operator"),
                ArgumentMatchers.anyString(),
                ArgumentMatchers.eq("confirmed")))
                .thenReturn(1);

        int rows = alertService.handleAlert(7L, "operator", "confirmed");

        assertEquals(1, rows);
        verify(alertMapper).updateHandleInfo(
                ArgumentMatchers.eq(7L),
                ArgumentMatchers.eq("operator"),
                ArgumentMatchers.anyString(),
                ArgumentMatchers.eq("confirmed"));
    }

    @Test
    void handleAllUnhandledAlertsUpdatesOnlyUnhandledRows() {
        when(alertMapper.updateStatusByCurrentStatus(
                ArgumentMatchers.eq(0),
                ArgumentMatchers.eq(2),
                ArgumentMatchers.eq("system"),
                ArgumentMatchers.anyString(),
                ArgumentMatchers.anyString()))
                .thenReturn(8);

        int rows = alertService.handleAllUnhandledAlerts("", "");

        assertEquals(8, rows);
        verify(alertMapper).updateStatusByCurrentStatus(
                ArgumentMatchers.eq(0),
                ArgumentMatchers.eq(2),
                ArgumentMatchers.eq("system"),
                ArgumentMatchers.anyString(),
                ArgumentMatchers.eq("Batch handled from alert center"));
    }
}
