<?php
declare(strict_types=1);

namespace App\Controllers;

use App\Models\Notification;
use App\Models\Social;

final class NotificationController extends Controller
{
    public function index(): void
    {
        $user = require_login();
        $requests = Social::pendingRequests((int) $user['id']);
        $asking = array_map('intval', array_column($requests, 'id')); // these are listed at the top already
        $items = array_values(array_filter(
            Notification::list((int) $user['id']),
            static fn (array $n): bool => $n['type'] !== 'follow_request' || !in_array((int) $n['actor_id'], $asking, true)
        ));
        Notification::markAllRead((int) $user['id']);

        $this->render('notifications', [
            'meta'     => $this->meta(['title' => t('Notifications') . ' · ' . config('app_name'), 'robots' => 'noindex,nofollow']),
            'items'    => Notification::rows($items),
            'details'  => Notification::details($items, (int) $user['id']),
            'requests' => $requests,
            'viewer'   => $user,
        ]);
    }
}
