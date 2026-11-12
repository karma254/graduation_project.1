package cn.tycoding.interceptor;

import cn.tycoding.entity.Result;
import cn.tycoding.entity.User;
import cn.tycoding.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/** Server-side access control for the single-page application's API. */
@Component
public class MyInterceptor implements HandlerInterceptor {

    private static final int ROLE_ADMIN = 1;
    private static final int ROLE_LEADER = 2;
    private static final int ROLE_MAINTENANCE = 3;
    private static final int ROLE_OPERATOR = 4;

    private final ObjectMapper objectMapper;
    private final UserService userService;

    @Autowired
    public MyInterceptor(ObjectMapper objectMapper, UserService userService) {
        this.objectMapper = objectMapper;
        this.userService = userService;
    }

    /** Convenience constructor retained for focused unit tests. */
    public MyInterceptor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.userService = null;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if ("/api/auth/csrf".equals(path)
                || "/api/auth/login".equals(path)
                || "/api/auth/register".equals(path)
                || "/api/auth/reset-password".equals(path)
                || "/login".equals(path)
                || "/register".equals(path)) {
            return true;
        }

        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("user");
        if (user != null && userService != null && user.getId() != null) {
            User latest = userService.findById(user.getId());
            if (latest == null) {
                session.invalidate();
                sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "账号不存在或已删除");
                return false;
            }
            latest.setPassword(null);
            user = latest;
            session.setAttribute("user", latest);
        }
        if (user == null || (user.getStatus() != null && user.getStatus() != 1)) {
            if (session != null) {
                session.invalidate();
            }
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "请先登录");
            return false;
        }
        if (!hasRequiredRole(user.getRole(), requiredRoles(path, request.getMethod()))) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "当前角色无权访问该功能");
            return false;
        }
        return true;
    }

    /**
     * Keep the server-side permission matrix aligned with the SPA routes.
     * The browser-side route guard is only a usability feature and must not be
     * treated as an authorization boundary.
     */
    private int[] requiredRoles(String path, String method) {
        if (isAdminEndpoint(path, method)) {
            return new int[]{ROLE_ADMIN};
        }
        if (isManagerEndpoint(path)) {
            return new int[]{ROLE_ADMIN, ROLE_LEADER};
        }
        if (isMaintenanceWorkerEndpoint(path, method)) {
            return new int[]{ROLE_MAINTENANCE};
        }
        if (isMaintenanceEndpoint(path)) {
            return new int[]{ROLE_ADMIN, ROLE_LEADER, ROLE_MAINTENANCE};
        }
        return new int[]{ROLE_ADMIN, ROLE_LEADER, ROLE_MAINTENANCE, ROLE_OPERATOR};
    }

    private boolean isAdminEndpoint(String path, String method) {
        if (path.startsWith("/api/hardware/")) {
            return !"GET".equalsIgnoreCase(method) || path.equals("/api/hardware/ports");
        }
        if (path.startsWith("/api/admin/")
                || path.startsWith("/api/system-maintenance/")
                || path.startsWith("/api/system/maintenance/")
                || path.startsWith("/api/system/config/")
                || path.startsWith("/api/alert/threshold/")
                || path.startsWith("/api/sensor/")
                || path.startsWith("/api/knowledge-graph/maintenance/")
                || path.equals("/api/fault/diagnosis/init")
                || path.startsWith("/neo4j/")) {
            return true;
        }
        if (path.startsWith("/api/workshop/layout/")
                || path.startsWith("/api/workshop-layout/")) {
            return !"GET".equalsIgnoreCase(method);
        }
        return path.equals("/api/device/add")
                || path.equals("/api/device/update")
                || path.startsWith("/api/device/delete/")
                || path.startsWith("/api/device/updateStatus/");
    }

    private boolean isManagerEndpoint(String path) {
        return path.startsWith("/api/report/")
                || path.startsWith("/api/export/")
                || path.equals("/api/dashboard/overview")
                || path.equals("/api/task/add")
                || path.equals("/api/task/create")
                || path.equals("/api/task/assignees")
                || path.startsWith("/api/task/delete/")
                || path.startsWith("/api/maintenance-execution/review/")
                || path.startsWith("/api/maintenance/execution/review/")
                || path.startsWith("/api/alert/updateStatus/")
                || path.startsWith("/api/alert/handle/")
                || path.startsWith("/api/alert/diagnose-handle/")
                || path.equals("/api/alert/handleAll")
                || path.startsWith("/api/alarm/process/")
                || path.startsWith("/api/alarm/archive/");
    }

    private boolean isMaintenanceWorkerEndpoint(String path, String method) {
        boolean maintenancePath = path.startsWith("/api/maintenance-execution/")
                || path.startsWith("/api/maintenance/execution/");
        return maintenancePath && !"GET".equalsIgnoreCase(method);
    }

    private boolean isMaintenanceEndpoint(String path) {
        return path.startsWith("/api/knowledge-graph/")
                || path.startsWith("/api/knowledge/learning/")
                || path.startsWith("/api/diagnosis/")
                || path.startsWith("/api/fault-diagnosis/")
                || path.startsWith("/api/fault/diagnosis/")
                || path.startsWith("/api/maintenance/")
                || path.startsWith("/api/maintenance-execution/");
    }

    private boolean hasRequiredRole(Integer userRole, int[] allowedRoles) {
        if (userRole == null) {
            return false;
        }
        for (int allowedRole : allowedRoles) {
            if (userRole == allowedRole) {
                return true;
            }
        }
        return false;
    }

    private void sendError(HttpServletResponse response, int status, String message) throws IOException {
        Result result = new Result(false, message);
        result.setCode(status);
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(response.getWriter(), result);
    }
}
