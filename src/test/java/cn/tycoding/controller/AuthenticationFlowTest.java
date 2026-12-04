package cn.tycoding.controller;

import cn.tycoding.controller.admin.LoginController;
import cn.tycoding.entity.Result;
import cn.tycoding.entity.User;
import cn.tycoding.interceptor.MyInterceptor;
import cn.tycoding.service.PasswordService;
import cn.tycoding.service.LoginAttemptLimiter;
import cn.tycoding.service.UserService;
import cn.tycoding.service.RegistrationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthenticationFlowTest {

    private UserService userService;
    private LoginController controller;
    private PasswordService passwordService;
    private RegistrationService registrationService;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        passwordService = new PasswordService();
        controller = new LoginController();
        ReflectionTestUtils.setField(controller, "userService", userService);
        ReflectionTestUtils.setField(controller, "passwordService", passwordService);
        ReflectionTestUtils.setField(controller, "loginAttemptLimiter", new LoginAttemptLimiter());
        registrationService = mock(RegistrationService.class);
        ReflectionTestUtils.setField(controller, "registrationService", registrationService);
    }

    @Test
    void legacyPasswordLogsInAndUpgradesWithoutExposingPassword() {
        User user = user("admin", "123456", 1);
        when(userService.findByName("admin")).thenReturn(user);
        when(userService.resetPassword("admin", "123456")).thenReturn(true);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");

        Result result = controller.apiLogin("admin", "123456", request);

        assertTrue(result.isSuccess());
        assertEquals(1, ((User) result.getData()).getRole());
        assertNull(((User) result.getData()).getPassword());
        assertNotNull(request.getSession(false).getAttribute("user"));
        verify(userService).resetPassword("admin", "123456");
    }

    @Test
    void registrationDelegatesRequestedRoleAndNeverLogsInAutomatically() {
        when(registrationService.register("new-user", "secret123", 3, null, "王工", null, null))
                .thenReturn("注册申请已提交，管理员审核通过后即可登录");
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/register");

        Result result = controller.register("new-user", "secret123", 3, null, "王工", null, null);

        assertTrue(result.isSuccess());
        assertTrue(result.getMessage().contains("审核"));
        assertNull(request.getSession(false));
        verify(registrationService).register("new-user", "secret123", 3, null, "王工", null, null);
    }

    @Test
    void pendingAccountCannotLogIn() {
        User pending = user("worker", passwordService.encode("secret123"), 3);
        pending.setId(10L);
        pending.setStatus(0);
        when(userService.findByName("worker")).thenReturn(pending);
        when(registrationService.isPending(10L)).thenReturn(true);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");

        Result result = controller.apiLogin("worker", "secret123", request);

        assertEquals(403, result.getCode());
        assertTrue(result.getMessage().contains("待管理员审核"));
        assertNull(request.getSession(false));
    }

    @Test
    void repeatedFailedLoginsAreThrottledBeforeLookingUpAnotherAccount() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
        request.setRemoteAddr("192.0.2.10");
        for (int attempt = 0; attempt < 10; attempt++) {
            assertEquals(401, controller.apiLogin("unknown", "wrong", request).getCode());
        }
        assertEquals(429, controller.apiLogin("admin", "correct", request).getCode());
        verify(userService, never()).findByName("admin");
    }

    @Test
    void passwordChangeRequiresOldPassword() {
        when(userService.findByName("operator")).thenReturn(user("operator", "oldpass", 4));
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/reset-password");

        Result result = controller.resetPassword("operator", "wrong", "newpass123", request);

        assertFalse(result.isSuccess());
        assertEquals(401, result.getCode());
        verify(userService, never()).resetPassword(anyString(), anyString());
    }

    @Test
    void passwordHashesFitExistingColumnAndVerify() {
        String stored = passwordService.encode("secret123");
        assertTrue(stored.length() <= 100);
        assertNotEquals("secret123", stored);
        assertTrue(passwordService.matches("secret123", stored));
        assertFalse(passwordService.matches("wrong", stored));
        assertTrue(passwordService.matches("legacy", "legacy"));
    }

    @Test
    void apiRequiresSessionAndAdminRoleForAdminEndpoints() throws Exception {
        MyInterceptor interceptor = new MyInterceptor(new ObjectMapper());
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/admin/users/findAll");
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(401, response.getStatus());

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", user("operator", null, 4));
        request.setSession(session);
        response = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());

        request.setRequestURI("/api/system/maintenance/restore");
        response = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());
        request.setRequestURI("/api/admin/users/findAll");

        session.setAttribute("user", user("admin", null, 1));
        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    }

    @Test
    void apiRoleMatrixMatchesFrontendNavigation() throws Exception {
        MyInterceptor interceptor = new MyInterceptor(new ObjectMapper());

        assertAccess(interceptor, 4, "GET", "/api/report/summary", false);
        assertAccess(interceptor, 2, "GET", "/api/report/summary", true);

        assertAccess(interceptor, 4, "GET", "/api/knowledge-graph/nodes", false);
        assertAccess(interceptor, 3, "GET", "/api/knowledge-graph/nodes", true);
        assertAccess(interceptor, 2, "POST", "/api/knowledge-graph/maintenance/reset-seed", false);
        assertAccess(interceptor, 1, "POST", "/api/knowledge-graph/maintenance/reset-seed", true);

        assertAccess(interceptor, 4, "GET", "/api/workshop/layout/list", true);
        assertAccess(interceptor, 4, "POST", "/api/workshop/layout/add", false);
        assertAccess(interceptor, 1, "POST", "/api/workshop/layout/add", true);

        assertAccess(interceptor, 4, "GET", "/api/maintenance/execution/list", false);
        assertAccess(interceptor, 3, "GET", "/api/maintenance/execution/list", true);
        assertAccess(interceptor, 4, "POST", "/api/time-series-anomaly/detect", true);

        assertAccess(interceptor, 4, "POST", "/api/task/add", false);
        assertAccess(interceptor, 3, "POST", "/api/task/add", false);
        assertAccess(interceptor, 2, "POST", "/api/task/add", true);
        assertAccess(interceptor, 3, "DELETE", "/api/task/delete/8", false);
        assertAccess(interceptor, 2, "DELETE", "/api/task/delete/8", true);

        assertAccess(interceptor, 2, "POST", "/api/maintenance-execution/create", false);
        assertAccess(interceptor, 3, "POST", "/api/maintenance-execution/create", true);
        assertAccess(interceptor, 3, "PUT", "/api/maintenance-execution/review/8", false);
        assertAccess(interceptor, 2, "PUT", "/api/maintenance-execution/review/8", true);

        assertAccess(interceptor, 3, "PUT", "/api/alert/diagnose-handle/8", false);
        assertAccess(interceptor, 2, "PUT", "/api/alert/diagnose-handle/8", true);
        assertAccess(interceptor, 4, "PUT", "/api/alert/handleAll", false);
    }

    @Test
    void interceptorRefreshesRoleAndDisabledStatusFromDatabase() throws Exception {
        MyInterceptor interceptor = new MyInterceptor(new ObjectMapper(), userService);
        User sessionUser = user("worker", null, 4);
        sessionUser.setId(9L);
        User promoted = user("worker", null, 3);
        promoted.setId(9L);
        User disabled = user("worker", null, 3);
        disabled.setId(9L);
        disabled.setStatus(0);
        when(userService.findById(9L)).thenReturn(promoted, disabled);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", sessionUser);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/maintenance-execution/list");
        request.setSession(session);

        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
        assertEquals(3, ((User) session.getAttribute("user")).getRole());

        MockHttpServletResponse disabledResponse = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(request, disabledResponse, new Object()));
        assertEquals(401, disabledResponse.getStatus());
    }

    @Test
    void currentUserEndpointReturnsSessionRoleWithoutPassword() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
        MockHttpSession session = new MockHttpSession();
        User current = user("leader", "hidden", 2);
        current.setId(8L);
        session.setAttribute("user", current);
        request.setSession(session);

        Result result = controller.currentUser(request);

        assertTrue(result.isSuccess());
        assertEquals(2, ((User) result.getData()).getRole());
        assertNull(((User) result.getData()).getPassword());
    }

    private void assertAccess(MyInterceptor interceptor, int role, String method,
                              String path, boolean expected) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", user("role-" + role, null, role));
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertEquals(expected, interceptor.preHandle(request, response, new Object()),
                method + " " + path + " role=" + role);
        if (!expected) {
            assertEquals(403, response.getStatus());
        }
    }

    private User user(String username, String password, int role) {
        User user = new User(username, password);
        user.setRole(role);
        user.setStatus(1);
        return user;
    }
}
