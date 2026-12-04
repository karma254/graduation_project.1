package cn.tycoding.controller.admin;

import cn.tycoding.entity.Result;
import cn.tycoding.entity.User;
import cn.tycoding.service.RegistrationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/registration")
public class RegistrationAdminController {
    @Autowired
    private RegistrationService registration;

    @GetMapping("/requests")
    public Result requests(HttpServletRequest request) {
        requireAdmin(request);
        return success("查询成功", registration.requests());
    }

    @PostMapping("/requests/{id}/review")
    public Result review(@PathVariable long id, @RequestBody ReviewBody body, HttpServletRequest request) {
        User admin = requireAdmin(request);
        if (body == null || body.approve == null) throw badRequest("请选择审核结果");
        try {
            registration.review(id, body.approve, body.reason, admin.getId());
            return success(body.approve ? "申请已通过" : "申请已驳回", null);
        } catch (IllegalArgumentException error) {
            throw badRequest(error.getMessage());
        }
    }

    @GetMapping("/invitations")
    public Result invitations(HttpServletRequest request) {
        requireAdmin(request);
        return success("查询成功", registration.invitations());
    }

    @PostMapping("/invitations")
    public Result createInvitation(HttpServletRequest request) {
        User admin = requireAdmin(request);
        return success("邀请码已生成，仅显示这一次", registration.createInvitation(admin.getId()));
    }

    @PostMapping("/invitations/{id}/revoke")
    public Result revoke(@PathVariable long id, HttpServletRequest request) {
        requireAdmin(request);
        try {
            registration.revokeInvitation(id);
            return success("邀请码已撤销", null);
        } catch (IllegalArgumentException error) {
            throw badRequest(error.getMessage());
        }
    }

    private User requireAdmin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("user");
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        if (!Integer.valueOf(1).equals(user.getRole()) || user.getId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅管理员可审核注册申请");
        }
        return user;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private Result success(String message, Object data) {
        Result result = new Result(true, message);
        result.setCode(200);
        result.setData(data);
        return result;
    }

    public static class ReviewBody {
        public Boolean approve;
        public String reason;
    }
}
