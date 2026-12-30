<?php
declare(strict_types=1);

namespace App;

/**
 * Picks the site language for each request and looks up translations.
 *
 * A language the visitor chose themselves wins. Otherwise the language set on
 * their device decides (browsers send it as the Accept-Language header).
 * English is the fallback, both for other languages and for any text that has
 * no translation yet. Only the site's own text goes through here, never posts,
 * messages or anything else people write.
 */
final class Lang
{
    public const COOKIE = 'emc_lang';

    /** Every language the site has, named the way its own speakers write it. */
    public const NAMES = [
        'en' => 'English',
        'de' => 'Deutsch',
        'it' => 'Italiano',
        'mk' => 'Македонски',
        'sq' => 'Shqip',
    ];

    private static ?string $current = null;

    /** @var array<string,array<string,string>> */
    private static array $words = [];

    public static function current(): string
    {
        if (self::$current === null) {
            self::$current = self::isChosen()
                ? (string) $_COOKIE[self::COOKIE]
                : self::fromDevice((string) ($_SERVER['HTTP_ACCEPT_LANGUAGE'] ?? ''));
        }
        return self::$current;
    }

    /** Best match for an Accept-Language header such as "de-AT,de;q=0.9,en;q=0.8". */
    public static function fromDevice(string $header): string
    {
        $best = 'en';
        $bestWeight = 0.0;
        foreach (explode(',', substr($header, 0, 500)) as $part) {
            if (!preg_match('/^\s*([a-z]{2,3})(?:-[a-z0-9-]+)?\s*(?:;\s*q=([0-9.]+)\s*)?$/i', $part, $m)) {
                continue;
            }
            $code = strtolower($m[1]);
            $weight = isset($m[2]) ? (float) $m[2] : 1.0;
            if (isset(self::NAMES[$code]) && $weight > $bestWeight) {
                $best = $code;
                $bestWeight = $weight;
            }
        }
        return $best;
    }

    /** True when the visitor picked a language, false while it follows their device. */
    public static function isChosen(): bool
    {
        $chosen = $_COOKIE[self::COOKIE] ?? '';
        return is_string($chosen) && isset(self::NAMES[$chosen]);
    }

    /** Remember the visitor's own choice on this device for a year; "auto" goes back to the device's language. */
    public static function choose(string $code): bool
    {
        if ($code !== 'auto' && !isset(self::NAMES[$code])) {
            return false;
        }
        self::$current = null;
        $_COOKIE[self::COOKIE] = $code === 'auto' ? '' : $code;
        setcookie(self::COOKIE, $code === 'auto' ? '' : $code, [
            'expires'  => $code === 'auto' ? 1 : time() + 31536000,
            'path'     => '/',
            'secure'   => str_starts_with((string) App::config('app_url', ''), 'https:'),
            'httponly' => true,
            'samesite' => 'Lax',
        ]);
        return true;
    }

    /** @return array{short:string[],long:string[],days:string[]} month and weekday names, Monday first */
    public static function dateNames(): array
    {
        return match (self::current()) {
            'de' => [
                'short' => ['Jan.', 'Feb.', 'März', 'Apr.', 'Mai', 'Juni', 'Juli', 'Aug.', 'Sept.', 'Okt.', 'Nov.', 'Dez.'],
                'long'  => ['Januar', 'Februar', 'März', 'April', 'Mai', 'Juni', 'Juli', 'August', 'September', 'Oktober', 'November', 'Dezember'],
                'days'  => ['Montag', 'Dienstag', 'Mittwoch', 'Donnerstag', 'Freitag', 'Samstag', 'Sonntag'],
            ],
            'it' => [
                'short' => ['gen', 'feb', 'mar', 'apr', 'mag', 'giu', 'lug', 'ago', 'set', 'ott', 'nov', 'dic'],
                'long'  => ['gennaio', 'febbraio', 'marzo', 'aprile', 'maggio', 'giugno', 'luglio', 'agosto', 'settembre', 'ottobre', 'novembre', 'dicembre'],
                'days'  => ['lunedì', 'martedì', 'mercoledì', 'giovedì', 'venerdì', 'sabato', 'domenica'],
            ],
            'mk' => [
                'short' => ['јан.', 'фев.', 'мар.', 'апр.', 'мај', 'јуни', 'јули', 'авг.', 'септ.', 'окт.', 'ноем.', 'дек.'],
                'long'  => ['јануари', 'февруари', 'март', 'април', 'мај', 'јуни', 'јули', 'август', 'септември', 'октомври', 'ноември', 'декември'],
                'days'  => ['понеделник', 'вторник', 'среда', 'четврток', 'петок', 'сабота', 'недела'],
            ],
            'sq' => [
                'short' => ['jan', 'shk', 'mar', 'pri', 'maj', 'qer', 'korr', 'gush', 'sht', 'tet', 'nën', 'dhj'],
                'long'  => ['janar', 'shkurt', 'mars', 'prill', 'maj', 'qershor', 'korrik', 'gusht', 'shtator', 'tetor', 'nëntor', 'dhjetor'],
                'days'  => ['e hënë', 'e martë', 'e mërkurë', 'e enjte', 'e premte', 'e shtunë', 'e diel'],
            ],
            default => ['short' => [], 'long' => [], 'days' => []],
        };
    }

    /**
     * The text in the visitor's language. {0}, {1}, {name} are filled from $vars,
     * which the caller must already have escaped if the result is used as HTML.
     * A "##note" at the end tells apart texts that are the same only in English.
     *
     * @param array<int|string,string|int> $vars
     */
    public static function get(string $text, array $vars = []): string
    {
        $lang = self::current();
        if ($lang !== 'en') {
            if (!isset(self::$words[$lang])) {
                $file = APP_PATH . '/lang/' . $lang . '.php';
                self::$words[$lang] = is_file($file) ? (array) require $file : [];
            }
            $text = self::$words[$lang][$text] ?? $text;
        }
        $text = explode('##', $text, 2)[0];
        if ($vars === []) {
            return $text;
        }
        $fill = [];
        foreach ($vars as $key => $value) {
            $fill['{' . $key . '}'] = (string) $value;
        }
        return strtr($text, $fill);
    }
}
