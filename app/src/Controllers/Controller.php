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
