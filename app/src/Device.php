<?php
declare(strict_types=1);

namespace App;

/** Which device a visitor is using, so the homepage and /download can offer the right button first. */
final class Device
{
    /** Where the Android app is, seen from the web root. Without this file the site offers no Android download. */
    private const ANDROID_APP = '/assets/app/EMChat.apk';

    private const SIGNS = [
        'iphone'  => '~iPhone|iPod~',
        'ipad'    => '~iPad~',        // newer iPads say they are a Mac: see assets/js/install.js
        'android' => '~Android~',
        'windows' => '~Windows NT~',
        'mac'     => '~Macintosh~',
        'linux'   => '~Linux|X11; (?!CrOS)~',
    ];

    public const NAMES = ['iphone' => 'iPhone', 'ipad' => 'iPad', 'android' => 'Android', 'windows' => 'Windows', 'mac' => 'Mac', 'linux' => 'Linux'];

    /** A key of NAMES, or '' when it is something else. */
    public static function current(): string
    {
        $agent = (string) ($_SERVER['HTTP_USER_AGENT'] ?? '');
        foreach (self::SIGNS as $device => $sign) {
            if (preg_match($sign, $agent)) {
                return $device;
            }
        }
        return '';
    }

    /** @return array{url:string,mb:string}|null */
    public static function androidApp(): ?array
    {
        foreach ([BASE_PATH, BASE_PATH . '/public'] as $root) {
            $file = $root . self::ANDROID_APP;
            if (is_file($file)) {
                // The date in the address makes sure nobody gets an old version from a cache.
                return ['url' => url(self::ANDROID_APP) . '?v=' . filemtime($file), 'mb' => (string) max(1, (int) round(filesize($file) / 1e6))];
            }
        }
        return null;
    }
}