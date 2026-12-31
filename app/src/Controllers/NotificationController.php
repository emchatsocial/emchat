<?php
declare(strict_types=1);

namespace App\Controllers;

use App\Request;
use App\Models\Notification;
use App\Models\Social;

final class NotificationController extends Controller
{
    /** Up to this many follow requests are shown one by one above the list; more become a single line. */
    private const FEW = 3;

    public function index(): void
    {
        $user = require_login();
        $uid = (int) $user['id'];
        $waiting = Social::pendingCount($uid);
        $items = Notification::list($uid);
        Notification::markAllRead($uid);

        $this->render('notifications', [
            'meta'     => $this->meta(['title' => t('Notifications') . ' · ' . config('app_name'), 'robots' => 'noindex,nofollow']),
            'items'    => Notification::rows($items),
            'details'  => Notification::details($items, $uid),
            'requests' => $waiting ? Social::pendingRequests($uid, self::FEW) : [],
            'waiting'  => $waiting,
            'few'      => $waiting <= self::FEW,
            'viewer'   => $user,
        ]);
    }

    /** GET /notifications/requests: everybody who is waiting, newest first. "Show more" makes the list longer. */
    public function requests(): void
    {
        $user = require_login();
        $uid = (int) $user['id'];
        $show = min(1000, max(50, Request::int('show')));

        $this->render('follow_requests', [
            'meta'     => $this->meta(['title' => t('Follow requests') . ' · ' . config('app_name'), 'robots' => 'noindex,nofollow']),
            'requests' => Social::pendingRequests($uid, $show),
            'waiting'  => Social::pendingCount($uid),
            'show'     => $show,
            'viewer'   => $user,
        ]);
    }
}
