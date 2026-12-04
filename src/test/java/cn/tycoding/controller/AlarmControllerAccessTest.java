package cn.tycoding.controller;

import cn.tycoding.entity.User;
import cn.tycoding.service.AlarmService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AlarmControllerAccessTest {
    @Test
    void legacyAlarmHandlerUsesAuthenticatedManager() {
        AlarmService service = mock(AlarmService.class);
        AlarmController controller = new AlarmController(service);
        MockHttpServletRequest request = request(2, "leader");
        when(service.processAlarm(8L, "leader", "checked")).thenReturn(1);

        assertEquals(1, controller.process(8L, "forged-name", "checked", request));
        verify(service).processAlarm(8L, "leader", "checked");
        verify(service, never()).processAlarm(8L, "forged-name", "checked");
    }

    @Test
    void directControllerCallCannotProcessOrArchiveAsOperator() {
        AlarmService service = mock(AlarmService.class);
        AlarmController controller = new AlarmController(service);
        MockHttpServletRequest request = request(4, "operator");

        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.process(8L, "operator", "", request)).getStatus().value());
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.archive(8L, request)).getStatus().value());
        verify(service, never()).processAlarm(anyLong(), anyString(), anyString());
        verify(service, never()).archiveAlarm(anyLong());
    }

    private MockHttpServletRequest request(int role, String username) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        User user = new User(username, null);
        user.setId(1L);
        user.setRole(role);
        user.setStatus(1);
        session.setAttribute("user", user);
        request.setSession(session);
        return request;
    }
}
