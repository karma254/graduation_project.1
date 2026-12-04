-- Keep earlier decisions when an applicant submits a corrected request.
ALTER TABLE registration_request
    DROP INDEX ux_registration_request_user,
    ADD INDEX idx_registration_request_user (user_id, created_at);
