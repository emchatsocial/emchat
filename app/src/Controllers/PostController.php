<?php
declare(strict_types=1);

namespace App\Controllers;

use App\App;
use App\Image;
use App\Request;
use App\Models\Post;

final class PostController extends Controller
{
    public function store(): void
    {
        $this->verifyCsrf();
        $user = require_login();

        $body = strip_invisible_chars(trim((string) Request::input('body', '')));
        $visibility = (string) Request::input('visibility', 'public');
        $replyTo = Request::int('reply_to') ?: null;

        if (mb_strlen($body) > 2000) {
            $this->fail(t('Posts are limited to 2000 characters.'), '/feed');
        }
        if ($body !== '' && looks_like_flood($body)) {
            $this->fail(t('That looks like spam. Try writing something more varied.'), $replyTo ? "/p/{$replyTo}" : '/feed');
        }
        if (!App::limiter()->attempt('post:' . $user['id'], ...array_values(config('post_rate', ['max' => 15, 'per_seconds' => 300])))) {
            $this->fail(t('You\'re posting too fast. Please slow down.'), $replyTo ? "/p/{$replyTo}" : '/feed');
        }
        if ($replyTo && !Post::find($replyTo, (int) $user['id'])) {
            $this->fail(t('That post no longer exists.'), '/feed');
        }
        // Photos come last, so none are stored for a post that is turned away.
        if (!$this->roomForFiles((array) ($_FILES['images'] ?? []))) {
            $this->fail(t('That\'s a lot of files for one day. Please try again tomorrow.'), '/feed');
        }
        $media = $this->intakeImages();
        if ($body === '' && !$media) {
            $this->fail(t('Write something or add a photo.'), $replyTo ? "/p/{$replyTo}" : '/feed');
        }

        $postId = Post::create((int) $user['id'], $body, $visibility, $replyTo);
        if ($media) {
            Post::attachMedia($postId, $media);
        }
        \App\SpamCheck::later($postId);

        if (Request::wantsJson()) {
            $post = Post::find($postId, (int) $user['id']);
            json_response([
                'ok'   => true,
                'id'   => $postId,
                'html' => $replyTo ? $this->comment($post, $user) : $this->view->partial('post', ['post' => $post, 'viewer' => $user]),
            ]);
        }
        flash(t('Posted.'));
        redirect($replyTo ? "/p/{$replyTo}" : '/feed');
    }

    public function show(array $params): void
    {
        $viewer = current_user();
        $viewerId = $viewer ? (int) $viewer['id'] : null;
        $post = Post::find((int) $params['id'], $viewerId);
        if (!$post) {
            abort(404, t('This post is unavailable.'));
        }
        if (!empty($post['author_suspended_at']) && (($viewer['role'] ?? 'user') !== 'admin')) {
            abort(404, t('This post is unavailable.'));
        }
        // A comment is shown in its discussion, on the page of the post it belongs to.
        if ($post['reply_to_id'] && empty($post['author_suspended_at'])) {
            $root = Post::root($post, $viewerId);
            if ($root !== (int) $post['id']) {
                redirect("/p/{$root}?c={$post['id']}");
            }
        }
        if (!$post['reply_to_id']) {
            $post['reply_count'] = Post::recount((int) $post['id'], (int) $post['reply_count']);
        }

        // Index a post only if it's Public and its author is a public,
        // Discoverable, non-suspended account. Everything else stays noindex.
        $author = \App\Models\User::find((int) $post['user_id']);
        $indexable = $post['visibility'] === 'public'
            && $author && !$author['is_private'] && $author['discoverable'] && $author['suspended_at'] === null;

        $snippet = mb_substr(trim(preg_replace('/\s+/', ' ', $post['body'])), 0, 180)
            ?: "A post by @{$post['username']} on " . config('app_name');

        $this->render('post', [
            'meta' => $this->meta([
                'title'       => t('{0} on {1}', [$post['display_name'], config('app_name')]) . ": \"" . mb_substr($post['body'], 0, 60) . '"',
                'description' => $snippet,
                'canonical'   => url("/p/{$post['id']}"),
                'robots'      => $indexable ? 'index,follow' : 'noindex,nofollow',
                'og_image'    => !empty($post['media']) ? url(media_url($post['media'][0]['path'])) : url('/assets/img/og-default.png?v=3'),
                'type'        => 'article',
            ]),
            'post'     => $post,
            'comments' => Post::discussion((int) $post['id'], $viewerId),
            'focus'    => Request::int('c'),
            'viewer'   => $viewer,
        ], $viewer ? 'app' : 'marketing');
    }

    public function edit(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $body = (string) Request::input('body', '');
        $visibility = Request::input('visibility');
        $this->throttle('edit', 100, 3600, "/p/{$params['id']}");
        if (looks_like_flood($body)) {
            $this->fail(t('That looks like spam. Try writing something more varied.'), "/p/{$params['id']}");
        }
        $updated = Post::update((int) $params['id'], (int) $user['id'], $body, $visibility);
        if ($updated) {
            \App\SpamCheck::later((int) $params['id']);
        }

        if (Request::wantsJson()) {
            if (!$updated) {
                json_response(['ok' => false, 'error' => t('Could not update that post.')], 422);
            }
            json_response([
                'ok'   => true,
                'html' => Request::input('as') === 'comment' && $updated['reply_to_id']
                    ? $this->comment($updated, $user)
                    : $this->view->partial('post', ['post' => $updated, 'viewer' => $user]),
            ]);
        }
        flash($updated ? t('Post updated.') : t('Could not update that post.'), $updated ? 'success' : 'error');
        redirect($updated ? "/p/{$params['id']}" : '/feed');
    }

    public function report(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $this->throttle('report', 20, 3600, '/p/' . (int) $params['id']);
        $post = Post::find((int) $params['id'], (int) $user['id']);
        if ($post) {
            \App\Models\Report::file(
                (int) $user['id'], 'post', (int) $post['id'],
                (string) Request::input('reason', 'other'),
                (string) Request::input('note', '')
            );
        }
        if (Request::wantsJson()) {
            json_response(['ok' => true]);
        }
        flash(t('Thanks — our team will review this post.'));
        redirect("/p/{$params['id']}");
    }

    public function destroy(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $ok = Post::delete((int) $params['id'], (int) $user['id']);
        if (Request::wantsJson()) {
            json_response(['ok' => $ok]);
        }
        flash($ok ? t('Post deleted.') : t('Could not delete that post.'));
        redirect('/feed');
    }

    /** POST /p/{id}/pin: keep this post at the top of its author's profile. */
    public function pin(array $params): void
    {
        $this->setPin((int) $params['id'], true);
    }

    public function unpin(array $params): void
    {
        $this->setPin((int) $params['id'], false);
    }

    private function setPin(int $postId, bool $on): never
    {
        $this->verifyCsrf();
        $user = require_login();
        $this->throttle('pin', 60, 3600, '/@' . $user['username']);
        if (!$on) {
            Post::unpin((int) $user['id'], $postId);
        } elseif (!Post::pin($postId, (int) $user['id'])) {
            $this->fail(t('Could not update that post.'), '/@' . $user['username']);
        }
        if (Request::wantsJson()) {
            json_response(['ok' => true]);
        }
        flash($on ? t('Pinned to your profile') : t('Unpinned from your profile'));
        redirect('/@' . $user['username']);
    }

    public function likers(array $params): void
    {
        $viewer = current_user();
        $post = Post::find((int) $params['id'], $viewer ? (int) $viewer['id'] : null);
        if (!$post) {
            abort(404);
        }
        $this->render('likers', [
            'meta'  => $this->meta(['title' => t('Liked by') . ' · ' . config('app_name'), 'robots' => 'noindex']),
            'post'  => $post,
            'people' => Post::likers((int) $post['id']),
            'viewer' => $viewer,
        ], $viewer ? 'app' : 'marketing');
    }

    /** @return array<int,array{path:string,width:int,height:int,alt:string}> */
    private function intakeImages(): array
    {
        $files = $_FILES['images'] ?? null;
        if (!$files || !is_array($files['name'])) {
            return [];
        }
        $max = (int) config('max_images_perpost', 4);
        $alts = (array) Request::raw('image_alt', []);
        $out = [];
        $count = min(count($files['name']), $max);
        for ($i = 0; $i < $count; $i++) {
            if (($files['error'][$i] ?? UPLOAD_ERR_NO_FILE) === UPLOAD_ERR_NO_FILE) {
                continue;
            }
            $result = Image::process([
                'name'     => $files['name'][$i],
                'type'     => $files['type'][$i],
                'tmp_name' => $files['tmp_name'][$i],
                'error'    => $files['error'][$i],
                'size'     => $files['size'][$i],
            ], 'posts', (int) config('image_max_edge', 1600));

            if (isset($result['error'])) {
                $this->discardFiles($out);
                $this->fail($result['error'], '/feed');
            }
            $result['alt'] = (string) ($alts[$i] ?? '');
            $out[] = $result;
        }
        return $out;
    }

    private function comment(array $reply, array $user): string
    {
        return $this->view->partial('comment', ['post' => ['answers' => Post::answers($reply)] + $reply, 'viewer' => $user]);
    }

    private function fail(string $message, string $back): never
    {
        if (Request::wantsJson()) {
            json_response(['ok' => false, 'error' => $message], 422);
        }
        flash($message);
        redirect($back);
    }

}
