package cn.tycoding.controller.admin;

import cn.tycoding.entity.Result;
import cn.tycoding.entity.User;
import cn.tycoding.service.PasswordService;
import cn.tycoding.service.LoginAttemptLimiter;
import cn.tycoding.interceptor.CsrfProtectionInterceptor;
import cn.tycoding.service.UserService;
import cn.tycoding.service.RegistrationService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

@Controller
public class LoginController {

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordService passwordService;

    @Autowired
    private LoginAttemptLimiter loginAttemptLimiter;

    @Autowired
    private RegistrationService registrationService;

    @PostMapping("/login")
    @ResponseBody
    public Result login(@RequestParam("username") String username,
                        @RequestParam("password") String password,
                        HttpServletRequest request) {
        return authenticate(username, password, request);
    }

    @PostMapping("/api/auth/login")
    @ResponseBody
    public Result apiLogin(@RequestParam("username") String username,
                           @RequestParam("password") String password,
                           HttpServletRequest request) {
        return authenticate(username, password, request);
    }

    @GetMapping("/api/auth/csrf")
    @ResponseBody
    public Result csrfToken(HttpServletRequest request) {
        Result result = new Result(true, "安全令牌已就绪");
        result.setData(CsrfProtectionInterceptor.token(request.getSession(true)));
        return result;
    }

    private Result authenticate(String username, String password, HttpServletRequest request) {
        String address = request.getRemoteAddr();
        if (loginAttemptLimiter.isBlocked(address)) {
            Result result = new Result(false, "登录尝试过多，请稍后再试");
            result.setCode(429);
            return result;
        }
        User user = userService.findByName(username);
        if (user == null || !passwordService.matches(password, user.getPassword())) {
            loginAttemptLimiter.recordFailure(address);
            Result result = new Result(false, "用户名或密码错误");
            result.setCode(401);
            return result;
        }
        if (user.getStatus() != null && user.getStatus() != 1) {
            String reason = registrationService.rejectionReason(user.getId());
            Result result = new Result(false, registrationService.isPending(user.getId())
                    ? "注册申请待管理员审核"
                    : reason != null ? "注册申请已驳回：" + reason + "。可使用原账号密码重新提交申请"
                    : "账号未启用，请联系管理员");
            result.setCode(403);
            return result;
        }
        loginAttemptLimiter.recordSuccess(address);
        if (passwordService.needsUpgrade(user.getPassword())) {
            userService.resetPassword(username, password);
        }
        User safeUser = copySafeUser(user);
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        session.setAttribute("user", safeUser);
        Result result = new Result(true, "登录成功");
        result.setData(safeUser);
        return result;
    }

    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return "home/login";
    }

    @PostMapping("/api/auth/logout")
    @ResponseBody
    public Result apiLogout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return new Result(true, "退出成功");
    }

    @GetMapping("/api/auth/me")
    @ResponseBody
    public Result currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        User current = session == null ? null : (User) session.getAttribute("user");
        if (current == null) {
            Result result = new Result(false, "请先登录");
            result.setCode(401);
            return result;
        }
        Result result = new Result(true, "查询成功");
        result.setCode(200);
        result.setData(copySafeUser(current));
        return result;
    }

    @PostMapping("/register")
    @ResponseBody
    public Result register(@RequestParam("username") String username,
                           @RequestParam("password") String password,
                           @RequestParam(value = "role", required = false) Integer role,
                           @RequestParam(value = "invitationCode", required = false) String invitationCode,
                           @RequestParam(value = "realName", required = false) String realName,
                           @RequestParam(value = "department", required = false) String department,
                           @RequestParam(value = "phone", required = false) String phone) {
        return createRegistration(username, password, role, invitationCode, realName, department, phone);
    }

    @PostMapping("/api/auth/register")
    @ResponseBody
    public Result apiRegister(@RequestParam("username") String username,
                              @RequestParam("password") String password,
                              @RequestParam(value = "role", required = false) Integer role,
                              @RequestParam(value = "invitationCode", required = false) String invitationCode,
                              @RequestParam(value = "realName", required = false) String realName,
                              @RequestParam(value = "department", required = false) String department,
                              @RequestParam(value = "phone", required = false) String phone) {
        return createRegistration(username, password, role, invitationCode, realName, department, phone);
    }

    private Result createRegistration(String username, String password, Integer role, String invitationCode,
                                      String realName, String department, String phone) {
        try {
            String message = registrationService.register(username, password, role, invitationCode,
                    realName, department, phone);
            Result result = new Result(true, message);
            result.setCode(200);
            return result;
        } catch (DuplicateKeyException error) {
            Result result = new Result(false, "用户名已存在");
            result.setCode(409);
            return result;
        } catch (IllegalArgumentException error) {
            Result result = new Result(false, error.getMessage());
            result.setCode(400);
            return result;
        }
    }

    @PostMapping("/api/auth/reset-password")
    @ResponseBody
    public Result resetPassword(@RequestParam("username") String username,
                                @RequestParam("oldPassword") String oldPassword,
                                @RequestParam("password") String password,
                                HttpServletRequest request) {
        User user = userService.findByName(username);
        if (user == null || !passwordService.matches(oldPassword, user.getPassword())) {
            Result result = new Result(false, "用户名或原密码错误");
            result.setCode(401);
            return result;
        }
        if (password == null || password.length() < 6) {
            Result result = new Result(false, "新密码至少 6 位");
            result.setCode(400);
            return result;
        }
        boolean updated = userService.resetPassword(username, password);
        HttpSession session = request.getSession(false);
        if (updated && session != null) {
            User current = (User) session.getAttribute("user");
            if (current != null && username.equals(current.getUsername())) {
                session.invalidate();
            }
        }
        Result result = new Result(updated, updated ? "密码已修改，请重新登录" : "密码修改失败");
        result.setCode(updated ? 200 : 500);
        return result;
    }

    private Integer resolveRole(User user) {
        if (user.getRole() != null && user.getRole() >= 1 && user.getRole() <= 4) {
            return user.getRole();
        }
        String username = user.getUsername() == null ? "" : user.getUsername().trim().toLowerCase();
        if ("admin".equals(username) || "administrator".equals(username)) {
            return 1;
        }
        if ("leader".equals(username)) {
            return 2;
        }
        if ("maintenance".equals(username) || "maintainer".equals(username)) {
            return 3;
        }
        return 4;
    }

    private User copySafeUser(User user) {
        if (user == null) {
            return null;
        }
        User safeUser = new User();
        safeUser.setId(user.getId());
        safeUser.setUsername(user.getUsername());
        safeUser.setRole(resolveRole(user));
        safeUser.setRealName(user.getRealName());
        safeUser.setDepartment(user.getDepartment());
        safeUser.setPhone(user.getPhone());
        safeUser.setStatus(user.getStatus());
        safeUser.setCreateTime(user.getCreateTime());
        safeUser.setUpdateTime(user.getUpdateTime());
        return safeUser;
    }

    @GetMapping("/login")
    public String login() {
        return "home/login";
    }

    @GetMapping("/register")
    public String register() {
        return "home/register";
    }
}
