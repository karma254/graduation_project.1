package cn.tycoding.service;

import cn.tycoding.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RegistrationService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcTemplate jdbc;
    private final UserService users;
    private final PasswordService passwords;

    @Autowired
    public RegistrationService(JdbcTemplate jdbc, UserService users, PasswordService passwords) {
        this.jdbc = jdbc;
        this.users = users;
        this.passwords = passwords;
    }

    @Transactional
    public String register(String username, String password, Integer role, String invitationCode,
                           String realName, String department, String phone) {
        String name = username == null ? "" : username.trim();
        if (name.isEmpty() || name.length() > 100 || password == null || password.length() < 6) {
            throw new IllegalArgumentException("用户名不能为空且不超过100字，密码至少6位");
        }
        if (role == null || role < 1 || role > 4) {
            throw new IllegalArgumentException("请选择注册身份");
        }
        User existing = users.findByName(name);
        if (existing != null) {
            String state = registrationState(existing.getId());
            if (!"REJECTED".equals(state) || role == 1) {
                throw new DuplicateKeyException("用户名已存在");
            }
            if (!passwords.matches(password, existing.getPassword())) {
                throw new IllegalArgumentException("原申请账号密码不正确，无法重新申请");
            }
            int changed = jdbc.update("UPDATE tb_user SET role=?, real_name=?, department=?, phone=?, update_time=NOW() "
                            + "WHERE id=? AND status=0", role, trimToNull(realName, 100, "真实姓名"),
                    trimToNull(department, 100, "部门"), trimToNull(phone, 30, "联系电话"), existing.getId());
            if (changed != 1) throw new IllegalArgumentException("账号状态已改变，请联系管理员");
            jdbc.update("INSERT INTO registration_request(user_id, requested_role, state, created_at) "
                    + "VALUES (?, ?, 'PENDING', NOW(3))", existing.getId(), role);
            return "注册申请已重新提交，管理员审核通过后即可登录";
        }
        String hash = null;
        if (role == 1) {
            if (invitationCode == null || invitationCode.trim().isEmpty()) {
                throw new IllegalArgumentException("管理员注册需要邀请码");
            }
            hash = hash(invitationCode.trim());
            Integer available = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM admin_invitation WHERE code_hash=? AND used_at IS NULL "
                            + "AND revoked_at IS NULL AND expires_at > NOW(3)", Integer.class, hash);
            if (available == null || available == 0) {
                throw new IllegalArgumentException("邀请码无效、已使用或已过期");
            }
        }

        User user = new User(name, password);
        user.setRole(role);
        user.setStatus(role == 1 ? 1 : 0);
        user.setRealName(trimToNull(realName, 100, "真实姓名"));
        user.setDepartment(trimToNull(department, 100, "部门"));
        user.setPhone(trimToNull(phone, 30, "联系电话"));
        users.create(user);
        User created = users.findByName(name);
        if (created == null || created.getId() == null) {
            throw new IllegalStateException("注册账号保存失败");
        }
        if (role == 1) {
            int consumed = jdbc.update("UPDATE admin_invitation SET used_by=?, used_at=NOW(3) "
                            + "WHERE code_hash=? AND used_at IS NULL AND revoked_at IS NULL AND expires_at > NOW(3)",
                    created.getId(), hash);
            if (consumed != 1) {
                throw new IllegalArgumentException("邀请码无效、已使用或已过期");
            }
            return "管理员注册成功，请登录";
        }
        jdbc.update("INSERT INTO registration_request(user_id, requested_role, state, created_at) "
                + "VALUES (?, ?, 'PENDING', NOW(3))", created.getId(), role);
        return "注册申请已提交，管理员审核通过后即可登录";
    }

    public boolean isPending(Long userId) {
        return "PENDING".equals(registrationState(userId));
    }

    public boolean isUnapproved(Long userId) {
        String state = registrationState(userId);
        return "PENDING".equals(state) || "REJECTED".equals(state);
    }

    public String rejectionReason(Long userId) {
        if (!"REJECTED".equals(registrationState(userId))) return null;
        List<String> reasons = jdbc.query("SELECT review_reason FROM registration_request "
                + "WHERE user_id=? ORDER BY id DESC LIMIT 1", (row, index) -> row.getString(1), userId);
        return reasons.isEmpty() ? null : reasons.get(0);
    }

    private String registrationState(Long userId) {
        if (userId == null) return null;
        List<String> states = jdbc.query("SELECT state FROM registration_request "
                + "WHERE user_id=? ORDER BY id DESC LIMIT 1", (row, index) -> row.getString(1), userId);
        return states.isEmpty() ? null : states.get(0);
    }

    public List<Map<String, Object>> requests() {
        return jdbc.queryForList("SELECT r.id, r.user_id AS userId, u.username, u.real_name AS realName, "
                + "u.department, u.phone, r.requested_role AS requestedRole, r.state, "
                + "r.created_at AS createdAt, r.reviewed_by AS reviewedBy, "
                + "r.reviewed_at AS reviewedAt, r.review_reason AS reviewReason "
                + "FROM registration_request r JOIN tb_user u ON u.id=r.user_id "
                + "ORDER BY CASE WHEN r.state='PENDING' THEN 0 ELSE 1 END, r.created_at DESC");
    }

    @Transactional
    public void review(long requestId, boolean approve, String reason, long reviewerId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT user_id, requested_role, state FROM registration_request WHERE id=? FOR UPDATE", requestId);
        if (rows.isEmpty()) throw new IllegalArgumentException("注册申请不存在");
        Map<String, Object> row = rows.get(0);
        if (!"PENDING".equals(row.get("state"))) throw new IllegalArgumentException("该申请已处理");
        long userId = ((Number) row.get("user_id")).longValue();
        if (userId == reviewerId) throw new IllegalArgumentException("不能审核自己的注册申请");
        int role = ((Number) row.get("requested_role")).intValue();
        if (role < 2 || role > 4) throw new IllegalArgumentException("申请角色无效");
        String note = trimToNull(reason, 500, "审核意见");
        if (!approve && note == null) throw new IllegalArgumentException("驳回时请填写原因");
        if (approve) {
            int changed = jdbc.update("UPDATE tb_user SET role=?, status=1, update_time=NOW() "
                    + "WHERE id=? AND status=0", role, userId);
            if (changed != 1) throw new IllegalArgumentException("账号状态已改变，请刷新后重试");
        }
        jdbc.update("UPDATE registration_request SET state=?, reviewed_by=?, reviewed_at=NOW(3), "
                        + "review_reason=? WHERE id=? AND state='PENDING'",
                approve ? "APPROVED" : "REJECTED", reviewerId, note, requestId);
    }

    @Transactional
    public Map<String, Object> createInvitation(long adminId) {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        String code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String codeHash = hash(code);
        jdbc.update("INSERT INTO admin_invitation(code_hash, created_by, created_at, expires_at) "
                        + "VALUES (?, ?, NOW(3), DATE_ADD(NOW(3), INTERVAL 24 HOUR))", codeHash, adminId);
        Timestamp expires = jdbc.queryForObject("SELECT expires_at FROM admin_invitation WHERE code_hash=?",
                Timestamp.class, codeHash);
        Map<String, Object> result = new HashMap<>();
        result.put("code", code);
        result.put("expiresAt", expires);
        return result;
    }

    public List<Map<String, Object>> invitations() {
        return jdbc.queryForList("SELECT id, created_by AS createdBy, created_at AS createdAt, "
                + "expires_at AS expiresAt, used_by AS usedBy, used_at AS usedAt, "
                + "revoked_at AS revokedAt FROM admin_invitation ORDER BY created_at DESC LIMIT 100");
    }

    public void revokeInvitation(long id) {
        int changed = jdbc.update("UPDATE admin_invitation SET revoked_at=NOW(3) "
                + "WHERE id=? AND used_at IS NULL AND revoked_at IS NULL", id);
        if (changed != 1) throw new IllegalArgumentException("邀请码不存在、已使用或已撤销");
    }

    private String trimToNull(String value, int limit, String field) {
        if (value == null || value.trim().isEmpty()) return null;
        String trimmed = value.trim();
        if (trimmed.length() > limit) throw new IllegalArgumentException(field + "不能超过" + limit + "字");
        return trimmed;
    }

    private String hash(String code) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(code.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte value : digest) hex.append(String.format("%02x", value & 0xff));
            return hex.toString();
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("无法生成邀请码摘要", error);
        }
    }
}
