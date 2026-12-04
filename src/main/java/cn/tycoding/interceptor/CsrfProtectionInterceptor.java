package cn.tycoding.interceptor;

import cn.tycoding.entity.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Session-bound token for browser state-changing requests. */
@Component
public class CsrfProtectionInterceptor implements HandlerInterceptor {
    private static final String SESSION_KEY = CsrfProtectionInterceptor.class.getName() + ".token";
    private static final SecureRandom RANDOM = new SecureRandom();
    private final ObjectMapper objectMapper;

    public CsrfProtectionInterceptor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public static String token(HttpSession session) {
        synchronized (session) {
            String existing = (String) session.getAttribute(SESSION_KEY);
            if (existing != null) {
                return existing;
            }
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            String generated = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            session.setAttribute(SESSION_KEY, generated);
            return generated;
        }
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        String method = request.getMethod();
        if ("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method)
                || "OPTIONS".equalsIgnoreCase(method)) {
            return true;
        }
        HttpSession session = request.getSession(false);
        String expected = session == null ? null : (String) session.getAttribute(SESSION_KEY);
        String actual = request.getHeader("X-CSRF-Token");
        if (expected != null && actual != null && MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8))) {
            return true;
        }
        Result result = new Result(false, "安全令牌无效，请刷新页面后重试");
        result.setCode(HttpServletResponse.SC_FORBIDDEN);
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(response.getWriter(), result);
        return false;
    }
}
