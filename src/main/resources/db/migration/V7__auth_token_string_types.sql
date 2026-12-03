ALTER TABLE refresh_tokens DROP FOREIGN KEY fk_refresh_user;
ALTER TABLE password_reset_tokens DROP FOREIGN KEY fk_password_reset_user;
ALTER TABLE refresh_tokens
    MODIFY id VARCHAR (36) NOT NULL,
    MODIFY user_id VARCHAR (36) NOT NULL,
    MODIFY token_hash VARCHAR (64) NOT NULL,
    MODIFY replaced_by_hash VARCHAR (64) NULL;
ALTER TABLE password_reset_tokens
    MODIFY id VARCHAR (36) NOT NULL,
    MODIFY user_id VARCHAR (36) NOT NULL,
    MODIFY token_hash VARCHAR (64) NOT NULL;
ALTER TABLE refresh_tokens
    ADD CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users (id);
ALTER TABLE password_reset_tokens
    ADD CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES users (id);
