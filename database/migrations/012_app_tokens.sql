-- 012: sign-in tokens for the mobile app (only their hashes are kept).
-- The site also creates this table by itself at the first app sign-in.
CREATE TABLE IF NOT EXISTS app_tokens (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id      BIGINT UNSIGNED NOT NULL,
    token_hash   CHAR(64)     NOT NULL,
    device       VARCHAR(80)  NOT NULL DEFAULT '',
    last_used_at DATETIME     NOT NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_app_tokens_hash (token_hash),
    KEY idx_app_tokens_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
