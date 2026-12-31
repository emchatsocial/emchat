<?php
declare(strict_types=1);

namespace App\Models;

use App\App;

/**
 * Sign-in for the mobile app.
 *
 * The app asks for a code, the code arrives by email, and the app swaps it for a
 * token that it sends with every request. Codes and tokens are only ever stored
 * as hashes, so nobody can sign in with what is in the database.
 */
final class AppToken
{
    public const HEADER = 'HTTP_X_EMCHAT_TOKEN';

    /** A token nobody has used for this long stops working. */
    private const IDLE_DAYS = 180;

    /** The token this request came with. */
    private static int $current = 0;

    private const TABLE = "CREATE TABLE IF NOT EXISTS app_tokens (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id      BIGINT UNSIGNED NOT NULL,
    token_hash   CHAR(64)     NOT NULL,
    device       VARCHAR(80)  NOT NULL DEFAULT '',
    last_used_at DATETIME     NOT NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_app_tokens_hash (token_hash),
    KEY idx_app_tokens_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";

    private static function hash(string $raw): string
    {
        return hash('sha256', $raw);
    }

    /** Codes use a different hash from the website's links, so one can never pass for the other. */
    private static function codeHash(string $request, string $code): string
    {
        return hash_hmac('sha3-256', $code, $request);
    }

    /** @return array{request:string,code:string} the request id stays in the app, the code goes to the email address */
    public static function startCode(string $email): array
    {
        $request = bin2hex(random_bytes(24));
        $code = str_pad((string) random_int(0, 999999), 6, '0', STR_PAD_LEFT);
        self::store($email, self::codeHash($request, $code), 'app-code', (int) App::config('login_token_ttl', 900));
        return ['request' => $request, 'code' => $code];
    }

    /** The email address the code was sent to, or null when it is wrong, used or expired. */
    public static function redeemCode(string $request, string $code): ?string
    {
        if (!preg_match('/^[a-f0-9]{48}$/', $request) || !preg_match('/^\d{6}$/', $code)) {
            return null;
        }
        $row = self::live(self::codeHash($request, $code), 'app-code');
        if (!$row) {
            return null;
        }
        self::consume((string) $row['email'], 'app-code');
        return (string) $row['email'];
    }

    /** For a new member: proof that the email address is theirs, valid while they pick a name. */
    public static function startSignup(string $email): string
    {
        $raw = bin2hex(random_bytes(32));
        self::store($email, self::codeHash('signup', $raw), 'app-signup', 3600);
        return $raw;
    }

    public static function signupEmail(string $raw): ?string
    {
        $row = $raw === '' ? null : self::live(self::codeHash('signup', $raw), 'app-signup');
        return $row ? (string) $row['email'] : null;
    }

    public static function finishSignup(string $email): void
    {
        self::consume($email, 'app-signup');
    }

    /** A new token for this account and device. The raw token is only ever in the app. */
    public static function issue(int $userId, string $device): string
    {
        $raw = bin2hex(random_bytes(32));
        $row = [
            'user_id'      => $userId,
            'token_hash'   => self::hash($raw),
            'device'       => mb_substr(strip_invisible_chars(trim($device)), 0, 80),
            'last_used_at' => date('Y-m-d H:i:s'),
        ];
        try {
            App::db()->run('DELETE FROM app_tokens WHERE last_used_at < ?', [self::idle()]); // stopped working long ago
            App::db()->insert('app_tokens', $row);
        } catch (\PDOException $e) {
            // The first sign-in from an app creates the table.
            App::db()->run(self::TABLE);
            App::db()->insert('app_tokens', $row);
        }
        return $raw;
    }

    /** The account behind this request's token, if it has a valid one. */
    public static function userId(): ?int
    {
        $raw = (string) ($_SERVER[self::HEADER] ?? '');
        if (!preg_match('/^[a-f0-9]{64}$/', $raw)) {
            return null;
        }
        try {
            $row = App::db()->first('SELECT id, user_id, last_used_at FROM app_tokens WHERE token_hash = ?', [self::hash($raw)]);
        } catch (\PDOException $e) {
            return null;
        }
        if (!$row) {
            return null;
        }
        $used = strtotime((string) $row['last_used_at']);
        if ((string) $row['last_used_at'] < self::idle()) {
            App::db()->run('DELETE FROM app_tokens WHERE id = ?', [$row['id']]);
            return null;
        }
        // The app also looks for news while it is closed. That is not the member using the phone, so it doesn't count.
        $closed = isset($_GET['background']) && parse_url((string) ($_SERVER['REQUEST_URI'] ?? ''), PHP_URL_PATH) === '/api/pulse';
        if (!$closed && $used < time() - SignIn::TOUCH) {
            App::db()->run('UPDATE app_tokens SET last_used_at = NOW() WHERE id = ?', [$row['id']]);
        }
        self::$current = (int) $row['id'];
        return (int) $row['user_id'];
    }

    /** Every phone signed in to this account, for the list of devices. 'here' marks the one asking. */
    public static function all(int $userId): array
    {
        try {
            $rows = App::db()->all('SELECT id, device, last_used_at, created_at FROM app_tokens WHERE user_id = ? AND last_used_at >= ?', [$userId, self::idle()]);
        } catch (\PDOException $e) {
            return []; // no app has ever signed in, so there is no table
        }
        return array_map(static fn ($row) => $row + ['here' => (int) $row['id'] === self::$current], $rows);
    }

    /** Sign this one app out. */
    public static function revokeCurrent(): void
    {
        self::remove('token_hash = ?', [self::hash((string) ($_SERVER[self::HEADER] ?? ''))]);
    }

    /** Sign one phone of this member out. */
    public static function revoke(int $userId, int $id): void
    {
        self::remove('id = ? AND user_id = ?', [$id, $userId]);
    }

    /** Sign every phone of this member out, except the one asking. */
    public static function revokeOthers(int $userId): void
    {
        self::remove('user_id = ? AND id <> ?', [$userId, self::$current]);
    }

    public static function revokeAll(int $userId): void
    {
        self::remove('user_id = ?', [$userId]);
    }

    private static function idle(): string
    {
        return date('Y-m-d H:i:s', time() - self::IDLE_DAYS * 86400);
    }

    private static function remove(string $where, array $values): void
    {
        try {
            App::db()->run("DELETE FROM app_tokens WHERE $where", $values);
        } catch (\PDOException $e) {
            // No app has ever signed in, so there is no table and nothing to remove.
        }
    }

    private static function store(string $email, string $hash, string $purpose, int $seconds): void
    {
        App::db()->insert('login_tokens', [
            'email'      => $email,
            'token_hash' => $hash,
            'purpose'    => $purpose,
            'expires_at' => date('Y-m-d H:i:s', time() + $seconds),
        ]);
    }

    private static function live(string $hash, string $purpose): ?array
    {
        return App::db()->first(
            'SELECT * FROM login_tokens WHERE token_hash = ? AND purpose = ? AND consumed_at IS NULL AND expires_at >= ? LIMIT 1',
            [$hash, $purpose, date('Y-m-d H:i:s')]
        );
    }

    private static function consume(string $email, string $purpose): void
    {
        App::db()->run(
            'UPDATE login_tokens SET consumed_at = NOW() WHERE email = ? AND purpose = ? AND consumed_at IS NULL',
            [$email, $purpose]
        );
    }
}
