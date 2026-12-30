-- 013: posts taken down by the automatic spam check (app/src/SpamCheck.php).
-- The site also creates this table by itself at the first removal.
CREATE TABLE IF NOT EXISTS spam_removals (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    post_id     BIGINT UNSIGNED NOT NULL,
    user_id     BIGINT UNSIGNED NOT NULL,
    reason      VARCHAR(300) NOT NULL DEFAULT '',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    restored_at DATETIME     NULL,
    PRIMARY KEY (id),
    KEY idx_spam_removals_post (post_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
