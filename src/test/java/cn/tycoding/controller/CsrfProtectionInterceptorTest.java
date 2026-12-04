package cn.tycoding.controller;

import cn.tycoding.interceptor.CsrfProtectionInterceptor;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.*;

class CsrfProtectionInterceptorTest {
    private final CsrfProtectionInterceptor interceptor = new CsrfProtectionInterceptor(new ObjectMapper());

    @Test
    void mutationRequiresTokenFromSameSession() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String token = CsrfProtectionInterceptor.token(session);
        assertEquals(token, CsrfProtectionInterceptor.token(session));

        MockHttpServletRequest missing = new MockHttpServletRequest("POST", "/api/task/add");
        missing.setSession(session);
        MockHttpServletResponse denied = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(missing, denied, new Object()));
        assertEquals(403, denied.getStatus());

        MockHttpServletRequest valid = new MockHttpServletRequest("POST", "/api/task/add");
        valid.setSession(session);
        valid.addHeader("X-CSRF-Token", token);
        assertTrue(interceptor.preHandle(valid, new MockHttpServletResponse(), new Object()));

        MockHttpServletRequest otherSession = new MockHttpServletRequest("POST", "/api/task/add");
        otherSession.setSession(new MockHttpSession());
        otherSession.addHeader("X-CSRF-Token", token);
        assertFalse(interceptor.preHandle(otherSession, new MockHttpServletResponse(), new Object()));
    }

    @Test
    void readRequestDoesNotNeedToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/workbench");
        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    }
}
