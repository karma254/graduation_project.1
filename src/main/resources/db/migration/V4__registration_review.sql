-- Registration uses a disabled account until an administrator approves the requested role.
-- A database constraint also prevents concurrent registration of the same username.
ALTER TABLE tb_user ADD UNIQUE KEY ux_tb_user_username (username);

CREATE TABLE registration_request (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    requested_role INT NOT NULL,
    state VARCHAR(20) NOT NULL,
    created_at DATETIME(3) NOT NULL,
    reviewed_by BIGINT NULL,
    reviewed_at DATETIME(3) NULL,
    review_reason VARCHAR(500) NULL,
    UNIQUE KEY ux_registration_request_user (user_id),
    INDEX idx_registration_request_state (state, created_at),
    CONSTRAINT fk_registration_request_user FOREIGN KEY (user_id) REFERENCES tb_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE admin_invitation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code_hash CHAR(64) NOT NULL,
    created_by BIGINT NOT NULL,
    created_at DATETIME(3) NOT NULL,
    expires_at DATETIME(3) NOT NULL,
    used_by BIGINT NULL,
    used_at DATETIME(3) NULL,
    revoked_at DATETIME(3) NULL,
    UNIQUE KEY ux_admin_invitation_hash (code_hash),
    INDEX idx_admin_invitation_created_by (created_by, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
