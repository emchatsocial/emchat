<?php
declare(strict_types=1);

namespace App\Models;

use App\App;

/** Follows, likes, blocks, mutes. */
final class Social
{
    /** @return string 'accepted'|'pending'|'none' */
    public static function follow(int $followerId, int $targetId): string
    {
        if ($followerId === $targetId) {
            return 'none';
        }
        $db = App::db();
        if ($db->column('SELECT 1 FROM blocks WHERE blocker_id = ? AND blocked_id = ?', [$targetId, $followerId])) {
            return 'none';
        }
        $target = User::find($targetId);
        if (!$target) {
            return 'none';
        }
        $status = $target['is_private'] ? 'pending' : 'accepted';
        $db->run(
            'INSERT INTO follows (follower_id, followee_id, status) VALUES (?, ?, ?)
             ON DUPLICATE KEY UPDATE status = status',
            [$followerId, $targetId, $status]
        );
        $current = $db->column(
            'SELECT status FROM follows WHERE follower_id = ? AND followee_id = ?', [$followerId, $targetId]
        );
        if ($current === 'accepted') {
            Notification::push($targetId, $followerId, 'follow', null);
        } elseif ($current === 'pending') {
            Notification::push($targetId, $followerId, 'follow_request', null);
        }
        return $current ?: 'none';
    }

    public static function unfollow(int $followerId, int $targetId): void
    {
        App::db()->run('DELETE FROM follows WHERE follower_id = ? AND followee_id = ?', [$followerId, $targetId]);
        Notification::dropRequest($targetId, $followerId);
    }

    public static function approve(int $ownerId, int $requesterId): void
    {
        $asked = App::db()->run(
            "UPDATE follows SET status = 'accepted' WHERE follower_id = ? AND followee_id = ? AND status = 'pending'",
            [$requesterId, $ownerId]
        )->rowCount();
        if ($asked) {
            Notification::dropRequest($ownerId, $requesterId);
            Notification::push($requesterId, $ownerId, 'accepted', null);
        }
    }

    /** When an account goes public, everybody who was waiting is let in. */
    public static function approveAll(int $ownerId): void
    {
        App::db()->run("UPDATE follows SET status = 'accepted' WHERE followee_id = ? AND status = 'pending'", [$ownerId]);
        Notification::dropRequest($ownerId);
    }

    private const PENDING = "FROM follows f JOIN users u ON u.id = f.follower_id
             WHERE f.followee_id = ? AND f.status = 'pending' AND u.suspended_at IS NULL";

    /** Who is waiting for an answer, newest first; "mine" says whether this member follows them already. */
    public static function pendingRequests(int $ownerId, int $limit): array
    {
        return App::db()->all(
            'SELECT u.*, (SELECT m.status FROM follows m WHERE m.follower_id = f.followee_id AND m.followee_id = u.id) AS mine '
            . self::PENDING . ' ORDER BY f.created_at DESC, u.id DESC LIMIT ?',
            [$ownerId, $limit]
        );
    }

    public static function pendingCount(int $ownerId): int
    {
        return (int) App::db()->column('SELECT COUNT(*) ' . self::PENDING, [$ownerId]);
    }

    public static function toggleLike(int $userId, int $postId): bool
    {
        $db = App::db();
        $exists = $db->column('SELECT 1 FROM likes WHERE user_id = ? AND post_id = ?', [$userId, $postId]);
        if ($exists) {
            $db->run('DELETE FROM likes WHERE user_id = ? AND post_id = ?', [$userId, $postId]);
            $db->run('UPDATE posts SET like_count = GREATEST(like_count - 1, 0) WHERE id = ?', [$postId]);
            return false;
        }
        $db->run('INSERT INTO likes (user_id, post_id) VALUES (?, ?)', [$userId, $postId]);
        $db->run('UPDATE posts SET like_count = like_count + 1 WHERE id = ?', [$postId]);
        $ownerId = (int) $db->column('SELECT user_id FROM posts WHERE id = ?', [$postId]);
        if ($ownerId && $ownerId !== $userId) {
            Notification::push($ownerId, $userId, 'like', $postId);
        }
        return true;
    }

    public static function block(int $blockerId, int $blockedId): void
    {
        if ($blockerId === $blockedId) {
            return;
        }
        $db = App::db();
        $db->run('INSERT IGNORE INTO blocks (blocker_id, blocked_id) VALUES (?, ?)', [$blockerId, $blockedId]);
        $db->run('DELETE FROM follows WHERE (follower_id = ? AND followee_id = ?) OR (follower_id = ? AND followee_id = ?)',
            [$blockerId, $blockedId, $blockedId, $blockerId]);
        Notification::dropRequest($blockerId, $blockedId);
        Notification::dropRequest($blockedId, $blockerId);
    }

    /** True when either user has blocked the other. */
    public static function blockedEitherWay(int $a, int $b): bool
    {
        return App::db()->column(
            'SELECT 1 FROM blocks WHERE (blocker_id = ? AND blocked_id = ?) OR (blocker_id = ? AND blocked_id = ?)',
            [$a, $b, $b, $a]
        ) !== null;
    }

    public static function unblock(int $blockerId, int $blockedId): void
    {
        App::db()->run('DELETE FROM blocks WHERE blocker_id = ? AND blocked_id = ?', [$blockerId, $blockedId]);
    }

    public static function mute(int $muterId, int $mutedId): void
    {
        App::db()->run('INSERT IGNORE INTO mutes (muter_id, muted_id) VALUES (?, ?)', [$muterId, $mutedId]);
    }

    public static function unmute(int $muterId, int $mutedId): void
    {
        App::db()->run('DELETE FROM mutes WHERE muter_id = ? AND muted_id = ?', [$muterId, $mutedId]);
    }

    public static function blockedIds(int $userId): array
    {
        return array_map('intval', array_column(App::db()->all(
            'SELECT blocked_id FROM blocks WHERE blocker_id = ?
             UNION SELECT blocker_id FROM blocks WHERE blocked_id = ?', [$userId, $userId]
        ), 'blocked_id'));
    }

    public static function followingList(int $userId): array
    {
        return App::db()->all(
            "SELECT u.*, f.status FROM follows f JOIN users u ON u.id = f.followee_id
             WHERE f.follower_id = ? AND f.status = 'accepted' ORDER BY f.created_at DESC",
            [$userId]
        );
    }

    public static function followerList(int $userId): array
    {
        return App::db()->all(
            "SELECT u.* FROM follows f JOIN users u ON u.id = f.follower_id
             WHERE f.followee_id = ? AND f.status = 'accepted' ORDER BY f.created_at DESC",
            [$userId]
        );
    }
}
