<?php
declare(strict_types=1);

namespace App;

/**
 * Abuse protection for forms that send email (sign-in, contact):
 * the visitor's real IP behind Cloudflare, and Cloudflare Turnstile
 * (a privacy-friendly captcha, always shown as a box). Turnstile stays off until
 * both keys are set in config 'turnstile' => ['site_key' => ..., 'secret_key' => ...].
 */
final class Security
{
    /** Visitor IP. Behind Cloudflare the real one is in CF-Connecting-IP. */
    public static function clientIp(): string
    {
        $cf = (string) ($_SERVER['HTTP_CF_CONNECTING_IP'] ?? '');
        if ($cf !== '' && filter_var($cf, FILTER_VALIDATE_IP)) {
            return $cf;
        }
        return (string) ($_SERVER['REMOTE_ADDR'] ?? '0.0.0.0');
    }

    /**
     * Stand-in for the visitor's IP in rate limits, so the address itself is
     * never saved. It is a keyed hash, and the key is random and replaced every
     * day: once it is gone, old codes can't be turned back into addresses.
     */
    public static function visitorCode(): string
    {
        $key = self::dailyKey();
        if ($key === '') {
            // No key to scramble with: skip the per-visitor limit rather than save the address.
            error_log('[EMChat] No visitor key: storage/cache is not writable and Turnstile is off.');
            return bin2hex(random_bytes(20));
        }
        return substr(hash_hmac('sha256', self::clientIp(), $key), 0, 40);
    }

    /** Today's random key, kept in storage/cache (blocked from the web), never in the database. */
    private static function dailyKey(): string
    {
        static $keys = [];
        $today = gmdate('Y-m-d');
        if (isset($keys[$today])) {
            return $keys[$today];
        }
        $key = '';
        $file = App::config('storage_path') . '/cache/visitor-key.json';
        $fp = @fopen($file, 'c+');
        if ($fp && flock($fp, LOCK_EX)) {
            $saved = json_decode((string) stream_get_contents($fp), true);
            if (is_array($saved) && ($saved['day'] ?? '') === $today && strlen((string) ($saved['key'] ?? '')) === 64) {
                $key = (string) $saved['key'];
            } else {
                $new = bin2hex(random_bytes(32));
                $json = json_encode(['day' => $today, 'key' => $new]);
                if (ftruncate($fp, 0) && rewind($fp) && fwrite($fp, $json) === strlen($json) && fflush($fp)) {
                    $key = $new;
                }
                @chmod($file, 0600);
            }
            flock($fp, LOCK_UN);
        }
        if ($fp) {
            fclose($fp);
        }
        if ($key === '') {
            $secret = (string) (((array) App::config('turnstile', []))['secret_key'] ?? '');
            $key = $secret === '' ? '' : hash_hmac('sha256', 'visitor-key|' . $today, $secret);
        }
        return $keys[$today] = $key;
    }

    public static function turnstileEnabled(): bool
    {
        $t = (array) App::config('turnstile', []);
        return ($t['site_key'] ?? '') !== '' && ($t['secret_key'] ?? '') !== '';
    }

    /** The widget + its script, for inside a form. Empty when Turnstile is off. $theme: auto, dark or light. */
    public static function turnstileWidget(string $theme = 'auto'): string
    {
        if (!self::turnstileEnabled()) {
            return '';
        }
        $key = (string) App::config('turnstile')['site_key'];
        return '<div class="cf-turnstile" data-sitekey="' . e($key) . '" data-theme="' . e($theme) . '" data-size="flexible" data-appearance="always"></div>'
            . '<script src="https://challenges.cloudflare.com/turnstile/v0/api.js" async defer nonce="' . e(csp_nonce()) . '"></script>';
    }

    /** True when Turnstile is off, or Cloudflare confirms this request's token. */
    public static function turnstileOk(): bool
    {
        if (!self::turnstileEnabled()) {
            return true;
        }
        $token = (string) ($_POST['cf-turnstile-response'] ?? '');
        if ($token === '' || strlen($token) > 2048 || !function_exists('curl_init')) {
            return false;
        }
        $ch = curl_init('https://challenges.cloudflare.com/turnstile/v0/siteverify');
        curl_setopt_array($ch, [
            CURLOPT_POST           => true,
            CURLOPT_POSTFIELDS     => http_build_query([
                'secret'   => (string) App::config('turnstile')['secret_key'],
                'response' => $token,
                'remoteip' => self::clientIp(),
            ]),
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT        => 10,
            CURLOPT_CONNECTTIMEOUT => 5,
            CURLOPT_SSL_VERIFYPEER => true,
        ]);
        $res = curl_exec($ch);
        curl_close($ch);
        $data = is_string($res) ? json_decode($res, true) : null;
        return is_array($data) && ($data['success'] ?? false) === true;
    }
}
