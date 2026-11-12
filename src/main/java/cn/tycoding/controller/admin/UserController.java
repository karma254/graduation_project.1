package cn.tycoding.controller.admin;

import cn.tycoding.entity.Result;
import cn.tycoding.entity.User;
import cn.tycoding.service.UserService;
import cn.tycoding.service.RegistrationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/users")
public class UserController {
    @Autowired
    private UserService userService;

    @Autowired
    private RegistrationService registrationService;

    @GetMapping("/findAll")
    public Result findAll() {
        return success("查询成功", safeUsers(userService.findAll()));
    }

    @GetMapping("/findById/{id}")
    public Result findById(@PathVariable Long id) {
        return success("查询成功", safeUser(userService.findById(id)));
    }

    @GetMapping("/findByRole/{role}")
    public Result findByRole(@PathVariable Integer role) {
        return success("查询成功", safeUsers(userService.findByRole(role)));
    }

    @PostMapping("/create")
    public Result create(@RequestBody User user, HttpServletRequest request) {
        requireAdmin(request);
        validateUser(user, true);
        User existingUser = userService.findByName(user.getUsername());
        if (existingUser != null) {
            return error(400, "用户名已存在");
        }
        if (user.getStatus() == null) {
            user.setStatus(1);
        }
        userService.createUser(user);
        return success("添加成功", null);
    }

    @PutMapping("/update")
    public Result update(@RequestBody User user, HttpServletRequest request) {
        User currentAdmin = requireAdmin(request);
        if (user.getId() == null) {
            return error(400, "用户ID不能为空");
        }
        validateUser(user, false);
        User existing = userService.findById(user.getId());
        if (existing == null) {
            return error(404, "用户不存在");
        }
        if (registrationService.isUnapproved(user.getId())) {
            return error(400, "未通过审核的账号请在注册审核中处理");
        }
        User sameNameUser = userService.findByName(user.getUsername());
        if (sameNameUser != null && !sameNameUser.getId().equals(user.getId())) {
            return error(400, "用户名已存在");
        }
        if (currentAdmin.getId() != null && currentAdmin.getId().equals(user.getId())
                && (!Integer.valueOf(1).equals(user.getRole()) || !isActive(user.getStatus()))) {
            return error(400, "不能修改当前登录管理员的角色或禁用当前账号");
        }
        if (removesActiveAdmin(existing, user) && activeAdminCount() <= 1) {
            return error(400, "系统必须保留至少一个启用的管理员账号");
        }
        userService.updateUser(user);
        return success("更新成功", null);
    }

    @DeleteMapping("/delete/{id}")
    public Result delete(@PathVariable Long id, HttpServletRequest request) {
        User currentAdmin = requireAdmin(request);
        User existing = userService.findById(id);
        if (existing == null) {
            return error(404, "用户不存在");
        }
        if (registrationService.isUnapproved(id)) {
            return error(400, "未通过审核的账号请在注册审核中处理");
        }
        if (currentAdmin.getId() != null && currentAdmin.getId().equals(id)) {
            return error(400, "不能删除当前登录账号");
        }
        if (Integer.valueOf(1).equals(existing.getRole()) && isActive(existing.getStatus())
                && activeAdminCount() <= 1) {
            return error(400, "系统必须保留至少一个启用的管理员账号");
        }
        userService.deleteUser(id);
        return success("删除成功", null);
    }

    @GetMapping("/findByName/{username}")
    public Result findByName(@PathVariable String username) {
        return success("查询成功", safeUser(userService.findByName(username)));
    }

    private List<User> safeUsers(List<User> users) {
        return users == null ? null : users.stream().map(this::safeUser).collect(Collectors.toList());
    }

    private User safeUser(User user) {
        if (user == null) {
            return null;
        }
        User safe = new User();
        safe.setId(user.getId());
        safe.setUsername(user.getUsername());
        safe.setRole(user.getRole());
        safe.setRealName(user.getRealName());
        safe.setDepartment(user.getDepartment());
        safe.setPhone(user.getPhone());
        safe.setStatus(user.getStatus());
        safe.setCreateTime(user.getCreateTime());
        safe.setUpdateTime(user.getUpdateTime());
        return safe;
    }

    private void validateUser(User user, boolean requirePassword) {
        if (user == null) {
            throw new IllegalArgumentException("用户信息不能为空");
        }
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            throw new IllegalArgumentException("用户名不能为空");
        }
        if (requirePassword && (user.getPassword() == null || user.getPassword().trim().isEmpty())) {
            throw new IllegalArgumentException("密码不能为空");
        }
        if (user.getRole() == null || user.getRole() < 1 || user.getRole() > 4) {
            throw new IllegalArgumentException("角色无效");
        }
        if (user.getStatus() != null && user.getStatus() != 0 && user.getStatus() != 1) {
            throw new IllegalArgumentException("用户状态无效");
        }
        if (user.getPassword() != null && !user.getPassword().isEmpty() && user.getPassword().length() < 6) {
            throw new IllegalArgumentException("密码至少需要6位");
        }
    }

    private User requireAdmin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("user");
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        }
        if (!Integer.valueOf(1).equals(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只有管理员可以管理用户权限");
        }
        return user;
    }

    private boolean removesActiveAdmin(User existing, User submitted) {
        return Integer.valueOf(1).equals(existing.getRole())
                && isActive(existing.getStatus())
                && (!Integer.valueOf(1).equals(submitted.getRole()) || !isActive(submitted.getStatus()));
    }

    private long activeAdminCount() {
        List<User> admins = userService.findByRole(1);
        return admins == null ? 0 : admins.stream().filter(user -> isActive(user.getStatus())).count();
    }

    private boolean isActive(Integer status) {
        return status == null || status == 1;
    }

    private Result success(String message, Object data) {
        Result result = new Result();
        result.setSuccess(true);
        result.setCode(200);
        result.setMessage(message);
        result.setData(data);
        return result;
    }

    private Result error(int code, String message) {
        Result result = new Result();
        result.setSuccess(false);
        result.setCode(code);
        result.setMessage(message);
        result.setData(null);
        return result;
    }
}
