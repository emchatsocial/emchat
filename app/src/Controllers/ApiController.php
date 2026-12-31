<?php
declare(strict_types=1);

namespace App\Controllers;

use App\App;
use App\Request;
use App\Security;
use App\Models\AppToken;
use App\Models\E2E;
use App\Models\Messaging;
use App\Models\Notification;
use App\Models\Post;
use App\Models\SignIn;
use App\Models\Social;
use App\Models\User;

/**
 * What the mobile app reads, as JSON. Everything the app changes (posting, liking,
 * sending, settings) goes through the same controllers as the website, so both
 * follow the same rules. Routes are in app/api-routes.php.
 */
final class ApiController extends Controller
{
    private const PAGE = 20;
    private const MESSAGES = 50;

    // ---------------------------------------------------------------- sign-in

    /** POST /api/auth/start {email}: email a six-digit code. */
    public function start(): void
    {
        $email = mb_strtolower((string) Request::input('email', ''));
        if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
            $this->fail(t('Enter a valid email address.'));
        }
        $limiter = App::limiter();
        $ip = config('login_ip_rate', ['max' => 8, 'per_seconds' => 3600]);
        if (!$limiter->attempt('login_ip:' . Security::visitorCode(), $ip['max'], $ip['per_seconds'])) {
            $this->fail(t('Too many sign-in requests from your connection. Please wait a while before trying again.'), 429);
        }
        $rate = config('login_rate');
        if (!$limiter->attempt('login_email:' . $email, $rate['max'], $rate['per_seconds'])) {
            $this->fail(t('You have requested too many codes. Please wait a while before trying again.'), 429);
        }
        // App and website send through the same email account, so they share one daily cap. The app only
        // gets part of it: it has no captcha, so it must not be able to use up the website's share.
        $cap = (int) config('login_daily_cap', 90);
        if (!$limiter->attempt('login_all_app', (int) config('login_daily_cap_app', 40), 86400)
            || ($cap > 0 && !$limiter->attempt('login_all', $cap, 86400))) {
            $this->fail(t('We\'re receiving too many sign-in requests right now. Please try again later.'), 429);
        }

        $new = AppToken::startCode($email);
        if (!$this->mailCode($email, $new['code'])) {
            $this->fail(t('We couldn\'t send the email just now. Please try again in a few minutes.'), 503);
        }
        json_response(['ok' => true, 'request' => $new['request']]);
    }

    /** POST /api/auth/verify {request, code, device}: a token, or a sign-up pass for a new address. */
    public function verify(): void
    {
        $request = (string) Request::input('request', '');
        $limiter = App::limiter();
        if (!$limiter->attempt('app_code:' . sha1($request), 6, 900)
            || !$limiter->attempt('app_code_ip:' . Security::visitorCode(), 40, 3600)) {
            $this->fail(t('Too many attempts. Please request a new code.'), 429);
        }
        $email = AppToken::redeemCode($request, (string) Request::input('code', ''));
        if ($email === null) {
            $this->fail(t('That code isn\'t right or has expired. Check the email or request a new one.'));
        }
        $user = User::findByEmail($email);
        if (!$user) {
            json_response(['ok' => true, 'signup' => AppToken::startSignup($email), 'email' => $email]);
        }
        if ($user['suspended_at'] !== null) {
            $this->fail(t('Your account has been suspended.'), 403);
        }
        json_response(['ok' => true, 'token' => AppToken::issue((int) $user['id'], (string) Request::input('device', ''))]);
    }

    /** POST /api/auth/create {signup, username, display_name, is_private, avatar, device}: same checks as the website's welcome page. */
    public function create(): void
    {
        $email = AppToken::signupEmail((string) Request::input('signup', ''));
        if ($email === null || User::findByEmail($email)) {
            $this->fail(t('That code isn\'t right or has expired. Check the email or request a new one.'), 410);
        }
        $_SESSION['_pending_email'] = $email;
        (new AuthController())->completeOnboard();
    }

    public function logout(): void
    {
        AppToken::revokeCurrent();
        json_response(['ok' => true]);
    }

    /** GET /api/devices: where this account is signed in. */
    public function devices(): void
    {
        json_response(['ok' => true, 'devices' => SignIn::all((int) $this->user()['id'])]);
    }

    private function mailCode(string $email, string $code): bool
    {
        $app = config('app_name');
        $minutes = (int) round(((int) config('login_token_ttl', 900)) / 60);
        $what = t('Enter this code in the app to sign in. It works once and expires in {0} minutes.', [$minutes]);
        $ignore = t('If you didn\'t request this, you can safely ignore it.');
        $html = '<div style="font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif;max-width:480px;margin:0 auto;color:#1a1a2e">'
            . '<h2 style="margin:0 0 8px">' . t('Sign in to {0}', [e($app)]) . '</h2>'
            . '<p style="color:#555">' . $what . '</p>'
            . '<p style="margin:24px 0;font-size:34px;font-weight:700;letter-spacing:8px">' . e($code) . '</p>'
            . '<p style="color:#888;font-size:13px">' . $ignore . '</p></div>';
        return App::mailer()->send($email, t('{0} is your {1} code', [$code, $app]), $html, "{$code}\n\n{$what}\n\n{$ignore}", false);
    }

    // ---------------------------------------------------------------- people and posts

    public function me(): void
    {
        $me = $this->user();
        json_response(['ok' => true, 'user' => $this->profileOut($me, (int) $me['id']) + [
            'email'        => $me['email'],
            'discoverable' => (bool) $me['discoverable'],
            'e2e'          => E2E::enabledFor($me),
            'pin_required' => E2E::pinRequired($me), // the PIN can be changed, but not removed
            'needs_pin'    => E2E::needsPin($me),    // nothing else opens until it is chosen
            'limits'       => [
                'post_images'   => (int) config('max_images_perpost', 4),
                'message_files' => (int) config('max_attach_permsg', 6),
                'edit_seconds'  => Messaging::EDIT_WINDOW,
            ],
        ]]);
    }

    public function feed(): void
    {
        $uid = (int) $this->user()['id'];
        $posts = Post::timeline($uid, Request::int('before') ?: null, self::PAGE);
        $this->postsOut($posts, self::PAGE);
    }

    /** GET /api/discover?q=: search. Members are never listed or suggested without one. */
    public function discover(): void
    {
        $uid = (int) $this->user()['id'];
        $q = trim((string) Request::input('q', ''));
        if ($q !== '') {
            $this->throttle('search', 200, 600, '/explore');
        }
        $people = $q !== '' ? User::search(ltrim($q, '@'), 30, $uid) : [];
        $this->peopleOut($people, $uid);
    }

    public function post(array $params): void
    {
        $uid = (int) $this->user()['id'];
        $post = $this->visiblePost((int) $params['id'], $uid);
        if (Request::boolean('thread')) {
            $this->discussion($post, $uid);
        }
        $parent =$post['reply_to_id'] ? Post::find((int) $post['reply_to_id'], $uid) : null;
        json_response([
            'ok'      => true,
            'post'    => $this->postOut($post),
            'parent'  => $parent && empty($parent['author_suspended_at']) ? $this->postOut($parent) : null,
            'replies' => array_map([$this, 'postOut'], Post::replies((int) $post['id'], $uid)),
        ]);
    }

    /** For ?thread=1: the post, and under it every comment followed by its replies. A comment leads to the post it belongs to. */
    private function discussion(array $post, int $uid): never
    {
        $root = empty($post['author_suspended_at']) ? Post::root($post, $uid) : (int) $post['id'];
        $main = $root === (int) $post['id'] ? $post : $this->visiblePost($root, $uid);
        if (!$main['reply_to_id']) {
            $main['reply_count'] = Post::recount($root, (int) $main['reply_count']);
        }
        $list = [];
        foreach (Post::discussion($root, $uid) as $comment) {
            $list[] = $this->postOut($comment);
            foreach ($comment['under'] as $reply) {
                $list[] = $this->postOut($reply) + ['under' => (int) $comment['id'], 'answers' => $reply['answers']];
            }
        }
        json_response(['ok' => true, 'thread' => true, 'post' => $this->postOut($main), 'replies' => $list]);
    }

    public function likers(array $params): void
    {
        $uid = (int) $this->user()['id'];
        $this->peopleOut(Post::likers((int) $this->visiblePost((int) $params['id'], $uid)['id']), $uid);
    }

    public function profile(array $params): void
    {
        $uid = (int) $this->user()['id'];
        json_response(['ok' => true, 'user' => $this->profileOut($this->account($params), $uid)]);
    }

    /** GET /api/users/{username}/posts?tab=posts|replies|media&before= */
    public function profilePosts(array $params): void
    {
        $uid = (int) $this->user()['id'];
        $account = $this->account($params);
        if (Social::blockedEitherWay($uid, (int) $account['id'])) {
            json_response(['ok' => true, 'posts' => [], 'next' => null]);
        }
        $tab = Request::input('tab');
        $before = Request::int('before') ?: null;
        $posts = in_array($tab, ['replies', 'media'], true)
            ? Post::byUser((int) $account['id'], $uid, $tab === 'replies', self::PAGE, $before)
            : Post::profile((int) $account['id'], $uid, self::PAGE, $before);
        $this->postsOut($posts, self::PAGE, $tab === 'media');
    }

    public function followers(array $params): void
    {
        $this->connections($params, true);
    }

    public function following(array $params): void
    {
        $this->connections($params, false);
    }

    private function connections(array $params, bool $followers): void
    {
        $uid = (int) $this->user()['id'];
        $account = $this->account($params);
        if (!User::canViewProfilePosts($account, $uid) || Social::blockedEitherWay($uid, (int) $account['id'])) {
            $this->fail(t('This account is private.'), 403);
        }
        $id = (int) $account['id'];
        $this->peopleOut($followers ? Social::followerList($id) : Social::followingList($id), $uid);
    }

    public function notifications(): void
    {
        $uid = (int) $this->user()['id'];
        $items = array_merge(Notification::newRequests($uid), Notification::list($uid, 60));
        $about = Notification::details($items, $uid);
        $requests = Social::pendingRequests($uid, 200);
        if (Request::boolean('read')) {
            Notification::markAllRead($uid);
        }
        json_response([
            'ok'       => true,
            'requests' => array_map(fn ($p) => $this->personOut($p) + ['follow' => $p['mine'] ?? 'none'], $requests),
            'requests_total' => count($requests) < 200 ? count($requests) : Social::pendingCount($uid),
            'items'    => array_map(fn ($n) => [
                'id'      => (int) $n['id'],
                'type'    => $n['type'],
                'user'    => $this->personOut(['id' => $n['actor_id']] + $n),
                'subject' => $n['subject_id'] === null ? null : (int) $n['subject_id'],
                'text'    => $about['posts'][(int) $n['subject_id']]['text'] ?? '',
                'photo'   => $about['posts'][(int) $n['subject_id']]['photo'] ?? '',
                'follow'  => $n['type'] === 'follow' ? $about['people'][(int) $n['actor_id']] : null,
                'at'      => strtotime($n['created_at']),
                'unread'  => $n['read_at'] === null,
            ], $items),
        ]);
    }

    /** GET /api/privacy: the switches plus who is blocked and muted. */
    public function privacy(): void
    {
        $me = $this->user();
        $list = fn (string $sql) => array_map([$this, 'personOut'], App::db()->all($sql, [$me['id']]));
        json_response([
            'ok'           => true,
            'is_private'   => (bool) $me['is_private'],
            'discoverable' => (bool) $me['discoverable'],
            'blocked'      => $list('SELECT u.* FROM blocks b JOIN users u ON u.id = b.blocked_id WHERE b.blocker_id = ? ORDER BY b.created_at DESC'),
            'muted'        => $list('SELECT u.* FROM mutes m JOIN users u ON u.id = m.muted_id WHERE m.muter_id = ? ORDER BY m.created_at DESC'),
        ]);
    }

    // ---------------------------------------------------------------- chats

    public function chats(): void
    {
        $uid = (int) $this->user()['id'];
        json_response([
            'ok'       => true,
            'chats'    => array_map([$this, 'chatOut'], Messaging::inbox($uid)),
            'requests' => array_map([$this, 'chatOut'], Messaging::requests($uid)),
        ]);
    }

    /** GET /api/recipients?q=: people to start a chat or group with. */
    public function recipients(): void
    {
        $uid = (int) $this->user()['id'];
        $q = ltrim(trim((string) Request::input('q', '')), '@');
        if ($q !== '') {
            $this->throttle('search', 200, 600, '/messages');
        }
        json_response(['ok' => true, 'people' => array_map([$this, 'personOut'], Messaging::searchRecipients($uid, $q, 40))]);
    }

    /** POST /api/chats {username}: the one-to-one chat with this person, new or existing. */
    public function openChat(): void
    {
        $uid = (int) $this->user()['id'];
        $other = $this->account(['username' => (string) Request::input('username', '')]);
        $this->throttle('open-chat', 60, 3600);
        $cid = Messaging::conversationWith($uid, (int) $other['id']);
        if (!$cid) {
            $this->fail(t('You can\'t message that account.'));
        }
        json_response(['ok' => true, 'id' => $cid]);
    }

    public function chat(array $params): void
    {
        [$uid, $cid] = $this->inChat($params);
        $isGroup = Messaging::isGroup($cid);
        $group = $isGroup ? Messaging::groupMeta($cid) : null;
        $other = $isGroup ? null : Messaging::other($cid, $uid);
        $db = App::db();
        $blocked = fn (int $a, int $b) => $db->column('SELECT 1 FROM blocks WHERE blocker_id = ? AND blocked_id = ?', [$a, $b]) !== null;
        json_response(['ok' => true, 'chat' => [
            'id'      => $cid,
            'group'   => $isGroup,
            'title'   => $group['title'] ?? '',
            'photo'   => media_url($group['photo_path'] ?? null),
            'other'   => $other ? $this->personOut($other) : null,
            'request' => Messaging::participantState($cid, $uid) === 'request',
            'admin'   => $isGroup && Messaging::isAdmin($cid, $uid),
            'block'   => !$other ? '' : ($blocked($uid, (int) $other['id']) ? 'you' : ($blocked((int) $other['id'], $uid) ? 'them' : '')),
            'members' => array_map(fn ($m) => $this->personOut($m) + ['admin' => $m['role'] === 'admin'], Messaging::participants($cid)),
        ]]);
    }

    /**
     * GET /api/chats/{id}/messages: the newest page; ?before=id for older ones;
     * ?after=id&rev=time for what is new, edited or deleted since the last look.
     */
    public function messages(array $params): void
    {
        [$uid, $cid] = $this->inChat($params);
        $after = Request::int('after');
        $before = Request::int('before');
        $rows = Messaging::messages($cid, self::MESSAGES, $after, $uid, $before);
        $rev = Request::int('rev');
        $revised = $rev > 0 ? Messaging::revisedSince($cid, $uid, $rev) : [];
        $isRequest = Messaging::participantState($cid, $uid) === 'request';
        if ($before === 0 && !$isRequest) {
            Messaging::markRead($cid, $uid);
        }
        $seen = Messaging::isGroup($cid) || $isRequest ? null : Messaging::readReceipt($cid, $uid);
        json_response([
            'ok'      => true,
            'now'     => time(),
            'seen'    => $seen ? strtotime($seen) : 0,
            'more'    => $after === 0 && count($rows) >= self::MESSAGES,
            'items'   => array_map([$this, 'messageOut'], array_reverse($rows)),
            'revised' => array_map([$this, 'messageOut'], $revised),
        ]);
    }

    public function missing(): void
    {
        $this->fail(t('That page could not be found.'), 404);
    }

    // ---------------------------------------------------------------- shared

    private function user(): array
    {
        return require_login();
    }

    /** @return array{0:int,1:int} [user id, conversation id] */
    private function inChat(array $params): array
    {
        $uid = (int) $this->user()['id'];
        $cid = (int) $params['id'];
        if (!Messaging::isParticipant($cid, $uid)) {
            $this->fail(t('This conversation is unavailable.'), 404);
        }
        return [$uid, $cid];
    }

    private function account(array $params): array
    {
        $account = User::findByUsername(ltrim((string) ($params['username'] ?? ''), '@'));
        if (!$account || $account['suspended_at'] !== null) {
            $this->fail(t('That account is unavailable.'), 404);
        }
        return $account;
    }

    private function visiblePost(int $id, int $uid): array
    {
        $post = Post::find($id, $uid);
        if (!$post || !empty($post['author_suspended_at'])) {
            $this->fail(t('This post is unavailable.'), 404);
        }
        return $post;
    }

    private function postsOut(array $posts, int $page, bool $onlyMedia = false): never
    {
        // The next page starts after the last post read, also when some of them are left out here.
        $next = count($posts) >= $page ? (int) end($posts)['id'] : null;
        if ($onlyMedia) {
            $posts = array_values(array_filter($posts, static fn ($p) => !empty($p['media'])));
        }
        json_response(['ok' => true, 'posts' => array_map([$this, 'postOut'], $posts), 'next' => $next]);
    }

    private function peopleOut(array $people, int $uid): never
    {
        $status = [];
        foreach (App::db()->all('SELECT followee_id, status FROM follows WHERE follower_id = ?', [$uid]) as $f) {
            $status[(int) $f['followee_id']] = $f['status'];
        }
        json_response(['ok' => true, 'people' => array_map(fn ($p) => $this->personOut($p) + [
            'bio'    => (string) ($p['bio'] ?? ''),
            'follow' => $status[(int) $p['id']] ?? 'none',
            'self'   => (int) $p['id'] === $uid,
        ], $people)]);
    }

    private function personOut(array $u): array
    {
        return [
            'id'       => (int) $u['id'],
            'username' => (string) $u['username'],
            'name'     => (string) $u['display_name'],
            'avatar'   => media_url($u['avatar_path'] ?? null),
        ];
    }

    private function profileOut(array $u, int $uid): array
    {
        $u = User::withStats($u, $uid);
        $blocksYou = !empty($u['blocks_you']);
        return $this->personOut($u) + [
            'bio'         => $blocksYou ? '' : (string) $u['bio'],
            'location'    => $blocksYou ? '' : (string) $u['location'],
            'website'     => $blocksYou ? '' : (string) $u['website'],
            'joined'      => strtotime((string) $u['created_at']),
            'private'     => (bool) $u['is_private'],
            'followers'   => $u['followers_count'],
            'following'   => $u['following_count'],
            'posts'       => $u['posts_count'],
            'self'        => $u['is_self'],
            'follow'      => $u['follow_status'] ?: 'none',
            'follows_you' => !empty($u['follows_you']),
            'blocked'     => $u['blocked'],
            'blocks_you'  => $blocksYou,
            'muted'       => App::db()->column('SELECT 1 FROM mutes WHERE muter_id = ? AND muted_id = ?', [$uid, $u['id']]) !== null,
            'lists'       => !$blocksYou && User::canViewProfilePosts($u, $uid),
        ];
    }

    private function postOut(array $p): array
    {
        return [
            'id'         => (int) $p['id'],
            'user'       => $this->personOut(['id' => $p['user_id']] + $p),
            'body'       => (string) $p['body'],
            'visibility' => $p['visibility'],
            'reply_to'   => $p['reply_to_id'] === null ? null : (int) $p['reply_to_id'],
            'likes'      => (int) $p['like_count'],
            'replies'    => (int) $p['reply_count'],
            'liked'      => $p['liked_by_viewer'],
            'at'         => strtotime((string) $p['created_at']),
            'edited'     => $p['edited_at'] !== null,
            'pinned'     => $p['pinned'],
            'media'      => array_map(static fn ($m) => [
                'url' => media_url($m['path']), 'w' => (int) $m['width'], 'h' => (int) $m['height'], 'alt' => (string) $m['alt'],
            ], $p['media']),
        ];
    }

    private function chatOut(array $c): array
    {
        $isGroup = (int) $c['is_group'] === 1;
        return [
            'id'      => (int) $c['id'],
            'group'   => $isGroup,
            'title'   => (string) $c['title'],
            'photo'   => media_url($c['photo_path']),
            'other'   => $isGroup ? null : $this->personOut(['id' => $c['other_id']] + $c),
            'members' => (int) $c['member_count'],
            'at'      => $c['last_message_at'] ? strtotime($c['last_message_at']) : 0,
            'unread'  => (int) $c['unread'],
            'last'    => $c['last_sender_id'] === null ? null : [
                'sender' => (int) $c['last_sender_id'],
                'name'   => (string) $c['last_sender_name'],
                'kind'   => (string) $c['last_kind'],
                'body'   => $c['last_kind'] === 'system' ? group_notice((string) $c['last_body']) : (string) $c['last_body'],
            ],
        ];
    }

    private function messageOut(array $m): array
    {
        $r = $m['reply'];
        return [
            'id'      => (int) $m['id'],
            'sender'  => $this->personOut(['id' => $m['sender_id']] + $m),
            'kind'    => (string) $m['kind'],
            'body'    => $m['kind'] === 'system' ? group_notice((string) $m['body']) : (string) $m['body'],
            'at'      => strtotime((string) $m['created_at']),
            'edited'  => $m['edited_at'] !== null,
            'deleted' => $m['deleted_at'] !== null,
            'reply'   => $r === null ? null : [
                'id' => (int) $r['id'], 'sender' => (int) $r['sender_id'], 'name' => (string) $r['display_name'],
                'body' => $r['deleted_at'] !== null ? '' : (string) $r['body'], 'deleted' => $r['deleted_at'] !== null,
            ],
            'files'   => array_map(static fn ($a) => [
                'kind' => $a['kind'], 'url' => media_url($a['path']), 'name' => (string) $a['name'], 'mime' => (string) $a['mime'],
                'size' => (int) $a['size'], 'w' => (int) $a['width'], 'h' => (int) $a['height'],
            ], $m['attachments']),
        ];
    }

    private function fail(string $message, int $status = 422): never
    {
        json_response(['ok' => false, 'error' => $message], $status);
    }
}
