<?php
declare(strict_types=1);

namespace App\Controllers;

use App\Request;
use App\View;

abstract class Controller
{
    protected View $view;

    public function __construct()
    {
        $this->view = new View();
    }

    protected function render(string $view, array $data = [], string $layout = 'app'): void
    {
        $this->view->render($view, $data, $layout);
    }

    protected function verifyCsrf(): void
    {
        if (!csrf_verify(Request::raw('_csrf'))) {
            if (Request::wantsJson()) {
                json_response(['ok' => false, 'error' => t('Your session expired. Refresh and try again.')], 419);
            }
            abort(419, t('Your session expired. Please go back, refresh, and try again.'));
        }
    }

    /**
     * Stop one account (or visitor) repeating an action too often, e.g. a script
     * liking, following or reporting hundreds of times. Limits can be tuned in
     * config 'action_rates' => ['follow' => ['max' => 60, 'per_seconds' => 3600], ...].
     */
    protected function throttle(string $action, int $max, int $perSeconds, string $back = '/feed'): void
    {
        $rate = (array) (config('action_rates')[$action] ?? []);
        $max = (int) ($rate['max'] ?? $max);
        $perSeconds = (int) ($rate['per_seconds'] ?? $perSeconds);
        $user = current_user();
        $who = $user ? 'u' . (int) $user['id'] : 'ip' . \App\Security::visitorCode();
        if (\App\App::limiter()->attempt($action . ':' . $who, $max, $perSeconds)) {
            return;
        }
        $message = t('You\'re doing that too often. Please wait a few minutes and try again.');
        if (Request::wantsJson()) {
            json_response(['ok' => false, 'error' => $message], 429);
        }
        flash($message, 'error');
        redirect($back);
    }

    /** Enough for typing names, too little for a script that tries every letter to list the members. */
    protected function throttleSearch(string $back): void
    {
        $this->throttle('search', current_user() ? 200 : 40, 600, $back);
    }

    /**
     * How much one member can upload in a day, in megabytes (config 'upload_day_mb'), so nobody can fill the
     * server. Asked before anything is stored; every file counts for at least one.
     * @param array $files one field of $_FILES with several files
     */
    protected function roomForFiles(array $files): bool
    {
        $mb = 0;
        foreach ((array) ($files['size'] ?? []) as $size) {
            $mb += is_int($size) ? (int) ceil($size / 1048576) : 1;
        }
        return $mb === 0 || \App\App::limiter()->attempt('files:u' . (int) current_user()['id'], (int) config('upload_day_mb', 1024), 86400, $mb);
    }

    /** Files that were already stored when something after them went wrong. */
    protected function discardFiles(array $stored): void
    {
        foreach ($stored as $file) {
            @unlink(rtrim((string) config('media_path'), '/') . '/' . $file['path']);
        }
    }

    protected function meta(array $overrides = []): array
    {
        return array_merge([
            'title'       => config('app_name'),
            'description' => t((string) config('app_tagline')),
            'canonical'   => url(Request::path() === '/' ? '/' : Request::path()),
            'robots'      => 'index,follow',
            'og_image'    => url('/assets/img/og-default.png?v=3'),
            'type'        => 'website',
        ], $overrides);
    }
}
