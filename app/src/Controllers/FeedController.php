<?php
declare(strict_types=1);

namespace App\Controllers;

use App\App;
use App\Request;
use App\Models\Post;
use App\Models\User;

final class FeedController extends Controller
{
    public function home(): void
    {
        $user = require_login();
        $before = Request::int('before') ?: null;
        $limit = 20;
        $posts = Post::timeline((int) $user['id'], $before, $limit);
        $next = count($posts) >= $limit ? (int) end($posts)['id'] : null;

        if (Request::wantsJson()) {
            json_response([
                'ok'   => true,
                'html' => $this->renderPosts($posts),
                'next' => $next,
            ]);
        }

        $this->render('feed', [
            'meta'        => $this->meta(['title' => t('Home') . ' · ' . config('app_name'), 'robots' => 'noindex,nofollow']),
            'posts'       => $posts,
            'next'        => $next,
            'steps'       => count($posts) < 5 ? $this->steps($user) : [],
        ]);
    }

    /** The first steps in a new account: name => done. Empty once all of them are. */
    private function steps(array $user): array
    {
        $id = (int) $user['id'];
        $steps = [
            'photo'  => !empty($user['avatar_path']),
            'bio'    => trim((string) ($user['bio'] ?? '')) !== '',
            'people' => (bool) App::db()->column('SELECT 1 FROM follows WHERE follower_id = ? LIMIT 1', [$id]),
            'post'   => (bool) App::db()->column('SELECT 1 FROM posts WHERE user_id = ? AND deleted_at IS NULL AND reply_to_id IS NULL LIMIT 1', [$id]),
        ];
        return in_array(false, $steps, true) ? $steps : [];
    }

    public function explore(): void
    {
        $viewer = current_user();
        $q = trim((string) Request::input('q', ''));
        if ($q !== '') {
            $this->throttleSearch('/explore');
        }

        $people = $q !== '' ? User::search($q, 12, $viewer ? (int) $viewer['id'] : null) : [];
        // Logged-out visitors see the owner's latest public posts, so the page isn't empty.
        $featured = (!$viewer && $q === '') ? \App\Models\Post::featured(10) : [];

        $title = $q !== '' ? t('Search: {0}', [$q]) . ' · ' . config('app_name') : t('Find people') . ' · ' . config('app_name');

        $this->render('explore', [
            'meta' => $this->meta([
                'title'       => $title,
                'description' => t('Search for people to follow on EMChat Media.'),
                'canonical'   => url('/explore'),
                // A search box with no results has nothing worth indexing.
                'robots'      => 'noindex,follow',
            ]),
            'query'  => $q,
            'people'   => $people,
            'featured' => $featured,
        ], $viewer ? 'app' : 'marketing');
    }

    private function renderPosts(array $posts): string
    {
        $out = '';
        foreach ($posts as $post) {
            $out .= $this->view->partial('post', ['post' => $post, 'viewer' => current_user()]);
        }
        return $out;
    }
}
