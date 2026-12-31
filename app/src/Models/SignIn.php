<?php
declare(strict_types=1);

namespace App\Models;

use App\App;
use App\Request;

/**
 * The devices that are logged in to an account: browsers (kept here) and the mobile app (see AppToken).
 *
 * Every browser that logs in gets a random code in its session, and only the hash of that code is stored.
 * On each request the code has to be in the list, so removing it logs that browser out. For the member to
 * recognise a device we keep its type ("Chrome on Windows") and two dates, but no IP address or location.
 */
final class SignIn
{
    /** A browser is logged out after this many days. Its cookie ends then too. */
    public const DAYS = 30;

    /** "Last used" is written at most this often (seconds). */
    public const TOUCH = 300;

    private const KEY = 'sign_in';

    private const TABLE = "CREATE TABLE IF NOT EXISTS web_sessions (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id      BIGINT UNSIGNED NOT NULL,
    token_hash   CHAR(64)     NOT NULL,
    device       VARCHAR(80)  NOT NULL DEFAULT '',
    signed_in_at DATETIME     NULL,
    last_used_at DATETIME     NOT NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_web_sessions_hash (token_hash),
    KEY idx_web_sessions_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";

    /** Put this browser on the member's list. */
    public static function start(int $userId): void
    {
        self::end();
        self::add($userId, date('Y-m-d H:i:s'));
    }

    /** Is this browser still on the member's list? */
    public static function valid(int $userId): bool
    {
        $raw = $_SESSION[self::KEY] ?? null;
        if (!is_string($raw)) {
            // Logged in before this list existed: joins it now, unless the member has logged out everything else since.
            try {
                if (self::db('SELECT id FROM web_sessions WHERE token_hash = ?', [self::closed($userId)])->fetch()) {
                    return false;
                }
            } catch (\PDOException $e) {
                error_log('[EMChat] No list of devices: ' . $e->getMessage()); // without the list nobody is locked out
                return true;
            }
            self::add($userId, null);
            return true;
        }
        $row = self::db('SELECT id, last_used_at FROM web_sessions WHERE token_hash = ? AND user_id = ? AND created_at >= ?', [self::hash($raw), $userId, self::oldest()])->fetch();
        if (!$row) {
            return false;
        }
        if (strtotime((string) $row['last_used_at']) < time() - self::TOUCH) {
            self::db('UPDATE web_sessions SET last_used_at = ? WHERE id = ?', [date('Y-m-d H:i:s'), $row['id']]);
        }
        return true;
    }

    /** Take this browser off the list. */
    public static function end(): void
    {
        $raw = $_SESSION[self::KEY] ?? null;
        unset($_SESSION[self::KEY]);
        if (is_string($raw)) {
            self::db('DELETE FROM web_sessions WHERE token_hash = ?', [self::hash($raw)]);
        }
    }

    /**
     * Every device logged in to this account, this one first, then the most recently used.
     *
     * @return list<array{id:string,phone:bool,here:bool,name:string,last:string,login:string,used:int,since:?int}>
     */
    public static function all(int $userId): array
    {
        $raw = $_SESSION[self::KEY] ?? null;
        $here = is_string($raw) ? self::hash($raw) : '';
        $list = [];
        foreach (self::db("SELECT * FROM web_sessions WHERE user_id = ? AND device <> '' AND created_at >= ?", [$userId, self::oldest()])->fetchAll() as $row) {
            [$browser, $system] = array_pad(explode('|', (string) $row['device'], 2), 2, '');
            $browser = $browser === '' ? t('Browser') : $browser;
            $list[] = self::describe('w' . $row['id'], in_array($system, ['iPhone', 'iPad', 'Android'], true), $row['token_hash'] === $here,
                $system === '' ? $browser : t('{0} on {1}', [$browser, $system]), $row['last_used_at'], $row['signed_in_at']);
        }
        foreach (AppToken::all($userId) as $row) {
            $list[] = self::describe('a' . $row['id'], true, $row['here'],
                $row['device'] === '' ? t('EMChat app') : t('{0} on {1}', [t('EMChat app'), $row['device']]), $row['last_used_at'], $row['created_at']);
        }
        usort($list, static fn ($a, $b) => [$b['here'], $b['used']] <=> [$a['here'], $a['used']]);
        return $list;
    }

    /** Log one device out. $id comes from all(); a device of someone else is never touched. */
    public static function remove(int $userId, string $id): void
    {
        if (!preg_match('/^([wa])(\d{1,18})$/', $id, $m)) {
            return;
        }
        if ($m[1] === 'a') {
            AppToken::revoke($userId, (int) $m[2]);
        } else {
            self::db('DELETE FROM web_sessions WHERE id = ? AND user_id = ?', [(int) $m[2], $userId]);
        }
    }

    /** Log every device out except the one asking. */
    public static function removeOthers(int $userId): void
    {
        $raw = $_SESSION[self::KEY] ?? null;
        self::db('DELETE FROM web_sessions WHERE user_id = ? AND token_hash <> ?', [$userId, is_string($raw) ? self::hash($raw) : '']);
        AppToken::revokeOthers($userId);
        // Browsers that logged in before this list existed are not on it. This entry (no device name, never shown) keeps them out.
        self::db("INSERT IGNORE INTO web_sessions (user_id, token_hash, device, last_used_at, created_at) VALUES (?, ?, '', ?, ?)",
            [$userId, self::closed($userId), date('Y-m-d H:i:s'), date('Y-m-d H:i:s')]);
    }

    /** The account is being deleted. */
    public static function removeAll(int $userId): void
    {
        self::db('DELETE FROM web_sessions WHERE user_id = ?', [$userId]);
        AppToken::revokeAll($userId);
    }

    /** "Chrome|Windows" for this request's browser. Only names from these lists, never the browser's own text. */
    public static function browser(string $agent): string
    {
        $find = static function (array $names) use ($agent): string {
            foreach ($names as $pattern => $name) {
                if (preg_match('/' . $pattern . '/i', $agent)) {
                    return $name;
                }
            }
            return '';
        };
        return $find([
            'Edg(e|A|iOS)?\/' => 'Edge', 'OPR\/|OPiOS|Opera' => 'Opera', 'SamsungBrowser' => 'Samsung Internet', 'Vivaldi' => 'Vivaldi', 'YaBrowser' => 'Yandex Browser',
            'DuckDuckGo|Ddg\/' => 'DuckDuckGo', 'Firefox|FxiOS' => 'Firefox', 'CriOS|Chrome|Chromium' => 'Chrome', 'Safari' => 'Safari',
        ]) . '|' . $find([
            'iPhone' => 'iPhone', 'iPad' => 'iPad', 'Android' => 'Android', 'CrOS' => 'ChromeOS', 'Windows' => 'Windows', 'Macintosh|Mac OS' => 'Mac', 'Linux' => 'Linux',
        ]);
    }

    private static function describe(string $id, bool $phone, bool $here, string $name, string $used, ?string $since): array
    {
        $ago = time() - (int) strtotime($used);
        $last = match (true) {
            $here || $ago < self::TOUCH + 60 => t('Active now'),
            $ago < 604800 => t('Last used {0} ago', [time_ago($used)]),
            default => t('Last used on {0}', [nice_date('M j', strtotime($used))]),
        };
        $start = $since === null ? null : (int) strtotime($since);
        $login = $start === null ? '' : t(Request::isApi() ? 'Signed in on {0}' : 'Logged in on {0}', [nice_date(date('Y', $start) === date('Y') ? 'M j' : 'M j, Y', $start)]);
        return ['id' => $id, 'phone' => $phone, 'here' => $here, 'name' => $name, 'last' => $last, 'login' => $login,
            'used' => (int) strtotime($used), 'since' => $start];
    }

    private static function add(int $userId, ?string $signedIn): void
    {
        $raw = bin2hex(random_bytes(32));
        $now = date('Y-m-d H:i:s');
        try {
            self::db('DELETE FROM web_sessions WHERE created_at < ?', [self::oldest()]); // ended long ago
            self::db('INSERT INTO web_sessions (user_id, token_hash, device, signed_in_at, last_used_at, created_at) VALUES (?, ?, ?, ?, ?, ?)',
                [$userId, self::hash($raw), self::browser((string) ($_SERVER['HTTP_USER_AGENT'] ?? '')), $signedIn, $now, $now]);
            $_SESSION[self::KEY] = $raw;
        } catch (\PDOException $e) {
            error_log('[EMChat] Device not listed: ' . $e->getMessage()); // logging in must work even if the list doesn't
        }
    }

    private static function hash(string $raw): string
    {
        return hash('sha256', 'browser:' . $raw);
    }

    private static function closed(int $userId): string
    {
        return hash('sha256', 'closed:' . $userId);
    }

    private static function oldest(): string
    {
        return date('Y-m-d H:i:s', time() - self::DAYS * 86400);
    }

    private static function db(string $sql, array $params): \PDOStatement
    {
        try {
            return App::db()->run($sql, $params);
        } catch (\PDOException $e) {
            // The first use creates the table. Any other problem comes up again and is not hidden.
            App::db()->run(self::TABLE);
            return App::db()->run($sql, $params);
        }
    }
}
