CREATE TABLE refresh_tokens
(
    id               CHAR(36) PRIMARY KEY,
    user_id          CHAR(36)     NOT NULL,
    token_hash       CHAR(64)     NOT NULL UNIQUE,
    expires_at       TIMESTAMP(6) NOT NULL,
    revoked_at       TIMESTAMP(6),
    replaced_by_hash CHAR(64),
    created_at       TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX            idx_refresh_user(user_id),
    CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users (id)
);
CREATE TABLE password_reset_tokens
(
    id         CHAR(36) PRIMARY KEY,
    user_id    CHAR(36)     NOT NULL,
    token_hash CHAR(64)     NOT NULL UNIQUE,
    expires_at TIMESTAMP(6) NOT NULL,
    used_at    TIMESTAMP(6),
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX      idx_password_reset_user(user_id),
    CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES users (id)
);
