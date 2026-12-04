package cn.tycoding.controller;

import cn.tycoding.controller.admin.RegistrationAdminController;
import cn.tycoding.entity.Result;
import cn.tycoding.entity.User;
import cn.tycoding.service.RegistrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegistrationAdminControllerAccessTest {
    private RegistrationAdminController controller;
    private RegistrationService registration;

    @BeforeEach
    void setUp() {
        controller = new RegistrationAdminController();
        registration = mock(RegistrationService.class);
        ReflectionTestUtils.setField(controller, "registration", registration);
    }

    @Test
    void onlyAdminCanSeeApplicationsOrGenerateInvitations() {
        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> controller.requests(new MockHttpServletRequest())).getStatus().value());
        MockHttpServletRequest operator = request(4);
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.requests(operator)).getStatus().value());
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> controller.createInvitation(operator)).getStatus().value());
        verifyNoInteractions(registration);
    }

    @Test
    void adminCanReviewAndGenerateInvitation() {
        MockHttpServletRequest admin = request(1);
        when(registration.requests()).thenReturn(Collections.emptyList());
        assertTrue(controller.requests(admin).isSuccess());
        RegistrationAdminController.ReviewBody body = new RegistrationAdminController.ReviewBody();
        body.approve = true;
        Result reviewed = controller.review(7L, body, admin);
        assertTrue(reviewed.isSuccess());
        verify(registration).review(7L, true, null, 1L);
        controller.createInvitation(admin);
        verify(registration).createInvitation(1L);
    }

    private MockHttpServletRequest request(int role) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        User user = new User();
        user.setId(1L);
        user.setRole(role);
        user.setStatus(1);
        session.setAttribute("user", user);
        request.setSession(session);
        return request;
    }
}
