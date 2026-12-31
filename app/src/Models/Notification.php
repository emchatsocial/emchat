<?php
declare(strict_types=1);

namespace App\Models;

use App\App;

final class Notification
{
    public static function push(int $userId, int $actorId, string $type, ?int $subjectId): void
    {
        if ($userId === $actorId) {
            return;
        }
        if (Social::blockedEitherWay($userId, $actorId)) {
            return;
        }
        $db = App::db();
        // Collapse duplicate like/follow/message spam: same actor+subject within a
        // day bumps the existing notification back to unread instead of piling up
        // a new row per like, follow, or message.
        if (in_array($type, ['like', 'follow', 'follow_request', 'accepted', 'message', 'mention'], true)) {
            $recent = $db->column(
                'SELECT id FROM notifications WHERE user_id = ? AND actor_id = ? AND type = ?
                 AND (subject_id <=> ?) AND created_at > (NOW() - INTERVAL 1 DAY)',
                [$userId, $actorId, $type, $subjectId]
            );
            if ($recent) {
                $db->run('UPDATE notifications SET created_at = NOW(), read_at = NULL WHERE id = ?', [$recent]);
                return;
            }
        }
        $db->insert('notifications', [
            'user_id'    => $userId,
            'actor_id'   => $actorId,
            'type'       => $type,
            'subject_id' => $subjectId,
        ]);
    }

    /** A follow request was answered or taken back (without an actor: all of them). */
    public static function dropRequest(int $userId, ?int $actorId = null): void
    {
        App::db()->run(
            "DELETE FROM notifications WHERE user_id = ? AND type = 'follow_request'" . ($actorId === null ? '' : ' AND actor_id = ?'),
            $actorId === null ? [$userId] : [$userId, $actorId]
        );
    }

    // Messages have their own number on Chats, so the bell and its list leave them out.
    public static function unreadCount(int $userId): int
    {
        return (int) App::db()->column(
            "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND read_at IS NULL AND type <> 'message'", [$userId]
        );
    }

    /** What the unread ones are, for the bubble over the bell in the phone menu. */
    public static function news(int $userId): array
    {
        $rows = App::db()->all(
            "SELECT n.type, n.created_at, u.avatar_path FROM notifications n JOIN users u ON u.id = n.actor_id
             WHERE n.user_id = ? AND n.read_at IS NULL AND n.type <> 'message' ORDER BY n.created_at DESC LIMIT 100",
            [$userId]
        );
        $kinds = ['like' => 'likes', 'comment' => 'replies', 'mention' => 'replies', 'follow' => 'people', 'follow_request' => 'people', 'accepted' => 'people'];
        $out = ['likes' => 0, 'replies' => 0, 'people' => 0, 'other' => 0, 'faces' => [], 'at' => 0];
        foreach ($rows as $r) {
            $out[$kinds[$r['type']] ?? 'other']++;
            $out['at'] = max($out['at'], (int) strtotime($r['created_at']));
            $face = (string) media_url($r['avatar_path'] ?? null);
            if ($face !== '' && $r['type'] !== 'removed' && count($out['faces']) < 2 && !in_array($face, $out['faces'], true)) {
                $out['faces'][] = $face;
            }
        }
        return $out;
    }

    /** What a row shows besides the name: the start of the post and its first photo, and whether this member follows a new follower back. */
    public static function details(array $items, int $userId): array
    {
        $posts = $people = [];
        foreach ($items as $n) {
            if (in_array($n['type'], ['like', 'comment', 'mention'], true) && $n['subject_id']) {
                $posts[(int) $n['subject_id']] = ['text' => '', 'photo' => ''];
            } elseif ($n['type'] === 'follow') {
                $people[(int) $n['actor_id']] = 'none';
            }
        }
        foreach (array_keys($posts) as $id) {
            if ($post = Post::find($id, $userId)) { // null when this member can't see it any more
                $posts[$id] = [
                    'text'  => mb_substr(trim((string) $post['body']), 0, 140),
                    'photo' => $post['media'] ? (string) media_url($post['media'][0]['path']) : '',
                ];
            }
        }
        if ($people) {
            $in = implode(',', array_fill(0, count($people), '?'));
            foreach (App::db()->all("SELECT followee_id, status FROM follows WHERE follower_id = ? AND followee_id IN ($in)", [$userId, ...array_keys($people)]) as $f) {
                $people[(int) $f['followee_id']] = $f['status'];
            }
        }
        return ['posts' => $posts, 'people' => $people];
    }

    /** Sorts the list by day; likes for the same post on the same day become one row with everybody's names. */
    public static function rows(array $items): array
    {
        $rows = [];
        foreach ($items as $n) {
            $at = strtotime($n['created_at']);
            $n['day'] = $at >= strtotime('today') ? 'Today' : ($at >= strtotime('-7 days') ? 'This week' : 'Earlier');
            $key = $n['type'] === 'like' ? $n['day'] . $n['subject_id'] : 'n' . $n['id'];
            if (!isset($rows[$key])) {
                $rows[$key] = $n + ['more' => []];
            } elseif ($n['actor_id'] != $rows[$key]['actor_id']) {
                $rows[$key]['more'][$n['actor_id']] = $n;
                $rows[$key]['read_at'] = $rows[$key]['read_at'] && $n['read_at'] ? $rows[$key]['read_at'] : null;
            }
        }
        return array_values($rows);
    }

    public static function markAllRead(int $userId): void
    {
        App::db()->run('UPDATE notifications SET read_at = NOW() WHERE user_id = ? AND read_at IS NULL', [$userId]);
    }

    /** Follow requests are not in here: they have their own place above the list (Social::pendingRequests). */
    public static function list(int $userId, int $limit = 40): array
    {
        return self::rowsWhere("n.type NOT IN ('message', 'follow_request')", $userId, $limit);
    }

    /** The unread follow requests, which the app counts under its bell. */
    public static function newRequests(int $userId): array
    {
        return self::rowsWhere("n.type = 'follow_request' AND n.read_at IS NULL", $userId, 99);
    }

    private static function rowsWhere(string $which, int $userId, int $limit): array
    {
        return App::db()->all(
            "SELECT n.*, u.username, u.display_name, u.avatar_path
             FROM notifications n JOIN users u ON u.id = n.actor_id
             WHERE n.user_id = ? AND $which ORDER BY n.id DESC LIMIT ?",
            [$userId, $limit]
        );
    }
}
