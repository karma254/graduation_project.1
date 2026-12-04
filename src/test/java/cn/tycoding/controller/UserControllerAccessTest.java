package cn.tycoding.controller;

import cn.tycoding.controller.admin.UserController;
import cn.tycoding.entity.Result;
import cn.tycoding.entity.User;
import cn.tycoding.service.UserService;
import cn.tycoding.service.RegistrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserControllerAccessTest {

    private UserController controller;
    private UserService userService;

    @BeforeEach
    void setUp() {
        controller = new UserController();
        userService = mock(UserService.class);
        ReflectionTestUtils.setField(controller, "userService", userService);
        ReflectionTestUtils.setField(controller, "registrationService", mock(RegistrationService.class));
    }

    @Test
    void adminCanChangeOperatorToMaintenance() {
        User existing = user(9L, "worker", 4, 1);
        User submitted = user(9L, "worker", 3, 1);
        when(userService.findById(9L)).thenReturn(existing);
        when(userService.findByName("worker")).thenReturn(existing);

        Result result = controller.update(submitted, request(1L, 1));

        assertTrue(result.isSuccess());
        verify(userService).updateUser(submitted);
    }

    @Test
    void currentAdminCannotDemoteOrDisableSelf() {
        User existing = user(1L, "admin", 1, 1);
        User submitted = user(1L, "admin", 2, 1);
        when(userService.findById(1L)).thenReturn(existing);
        when(userService.findByName("admin")).thenReturn(existing);

        Result result = controller.update(submitted, request(1L, 1));

        assertFalse(result.isSuccess());
        assertEquals(400, result.getCode());
        verify(userService, never()).updateUser(submitted);
    }

    @Test
    void lastActiveAdminCannotBeDisabled() {
        User existing = user(2L, "last-admin", 1, 1);
        User submitted = user(2L, "last-admin", 1, 0);
        when(userService.findById(2L)).thenReturn(existing);
        when(userService.findByName("last-admin")).thenReturn(existing);
        when(userService.findByRole(1)).thenReturn(Collections.singletonList(existing));

        Result result = controller.update(submitted, request(1L, 1));

        assertFalse(result.isSuccess());
        assertEquals(400, result.getCode());
        verify(userService, never()).updateUser(submitted);
    }

    @Test
    void nonAdminCannotCreatePrivilegedAccount() {
        User submitted = user(null, "leader", 2, 1);
        submitted.setPassword("secret12");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.create(submitted, request(4L, 4)));

        assertEquals(403, error.getStatus().value());
        verify(userService, never()).createUser(submitted);
    }

    @Test
    void userListNeverReturnsPassword() {
        User stored = user(9L, "worker", 4, 1);
        stored.setPassword("stored-secret");
        when(userService.findAll()).thenReturn(Collections.singletonList(stored));

        Result result = controller.findAll();
        User safe = (User) ((java.util.List<?>) result.getData()).get(0);

        assertNull(safe.getPassword());
    }

    @Test
    void pendingAccountCannotBeEnabledThroughOrdinaryUserEdit() {
        User existing = user(9L, "applicant", 3, 0);
        User submitted = user(9L, "applicant", 3, 1);
        when(userService.findById(9L)).thenReturn(existing);
        RegistrationService registration = (RegistrationService) ReflectionTestUtils.getField(controller, "registrationService");
        when(registration.isUnapproved(9L)).thenReturn(true);

        Result result = controller.update(submitted, request(1L, 1));

        assertFalse(result.isSuccess());
        assertEquals(400, result.getCode());
        verify(userService, never()).updateUser(submitted);
    }

    private MockHttpServletRequest request(long id, int role) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", user(id, "user-" + id, role, 1));
        request.setSession(session);
        return request;
    }

    private User user(Long id, String username, int role, int status) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setRole(role);
        user.setStatus(status);
        return user;
    }
}
