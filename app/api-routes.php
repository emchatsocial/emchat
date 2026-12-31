<?php
declare(strict_types=1);

/**
 * Routes for the mobile app, all under /api/. Loaded instead of the website's routes.
 *
 * There is no cookie or session here. The app sends its own token as a header,
 * which another website can't do in someone's name, so no form token is needed.
 *
 * @var App\Router $router
 */

use App\Controllers\ApiController;
use App\Controllers\AuthController;
use App\Controllers\E2EController;
use App\Controllers\InteractionController;
use App\Controllers\MessageController;
use App\Controllers\PostController;
use App\Controllers\PulseController;
use App\Controllers\SettingsController;
use App\Models\AppToken;

header('Cache-Control: no-store, private');
$member = AppToken::userId();
$_SESSION = $member === null ? [] : ['uid' => $member];
E2EController::holdForPin(['/api/me', '/api/auth/', '/api/e2e/', '/api/account/']); // new members choose their PIN first

$get = static fn (string $path, string $class, string $method) => $router->get('/api' . $path, static fn ($p) => (new $class())->$method($p));
$post = static fn (string $path, string $class, string $method) => $router->post('/api' . $path, static fn ($p) => (new $class())->$method($p));

// Sign-in
$post('/auth/start', ApiController::class, 'start');
$post('/auth/verify', ApiController::class, 'verify');
$post('/auth/create', ApiController::class, 'create');
$post('/auth/logout', ApiController::class, 'logout');
$get('/auth/username', AuthController::class, 'usernameAvailable');

// Feed, posts and people
$get('/me', ApiController::class, 'me');
$get('/pulse', PulseController::class, 'pulse');
$get('/feed', ApiController::class, 'feed');
$get('/discover', ApiController::class, 'discover');
$get('/notifications', ApiController::class, 'notifications');
$post('/posts', PostController::class, 'store');
$get('/posts/{id:\d+}', ApiController::class, 'post');
$get('/posts/{id:\d+}/likes', ApiController::class, 'likers');
$post('/posts/{id:\d+}/like', InteractionController::class, 'like');
$post('/posts/{id:\d+}/edit', PostController::class, 'edit');
$post('/posts/{id:\d+}/delete', PostController::class, 'destroy');
$post('/posts/{id:\d+}/pin', PostController::class, 'pin');
$post('/posts/{id:\d+}/unpin', PostController::class, 'unpin');
$post('/posts/{id:\d+}/report', PostController::class, 'report');
$get('/users/{username}', ApiController::class, 'profile');
$get('/users/{username}/posts', ApiController::class, 'profilePosts');
$get('/users/{username}/followers', ApiController::class, 'followers');
$get('/users/{username}/following', ApiController::class, 'following');
foreach (['follow', 'unfollow', 'approve', 'deny', 'block', 'unblock', 'mute', 'unmute', 'report'] as $action) {
    $post('/users/{username}/' . $action, InteractionController::class, $action);
}

// Chats
$get('/chats', ApiController::class, 'chats');
$post('/chats', ApiController::class, 'openChat');
$get('/recipients', ApiController::class, 'recipients');
$post('/groups', MessageController::class, 'createGroup');
$get('/chats/{id:\d+}', ApiController::class, 'chat');
$get('/chats/{id:\d+}/messages', ApiController::class, 'messages');
$post('/chats/{id:\d+}/messages', MessageController::class, 'send');
$post('/chats/{id:\d+}/accept', MessageController::class, 'acceptRequest');
$post('/chats/{id:\d+}/decline', MessageController::class, 'declineRequest');
$post('/chats/{id:\d+}/delete', MessageController::class, 'deleteChat');
$post('/chats/{cid:\d+}/messages/{mid:\d+}/edit', MessageController::class, 'editMessage');
$post('/chats/{cid:\d+}/messages/{mid:\d+}/delete', MessageController::class, 'deleteMessage');
$post('/chats/{cid:\d+}/messages/{mid:\d+}/report', MessageController::class, 'reportMessage');
$post('/chats/{cid:\d+}/members', MessageController::class, 'addMembers');
$post('/chats/{cid:\d+}/members/{uid:\d+}/remove', MessageController::class, 'removeMember');
$post('/chats/{cid:\d+}/members/{uid:\d+}/role', MessageController::class, 'setRole');
$post('/chats/{cid:\d+}/rename', MessageController::class, 'renameGroup');
$post('/chats/{cid:\d+}/photo', MessageController::class, 'setPhoto');
$post('/chats/{cid:\d+}/leave', MessageController::class, 'leaveGroup');

// Encryption keys (the server only ever sees public keys and locked backups)
$get('/e2e/state', E2EController::class, 'state');
$get('/e2e/keys', E2EController::class, 'keys');
$get('/e2e/members/{cid:\d+}', E2EController::class, 'members');
$get('/e2e/backup', E2EController::class, 'backup');
$post('/e2e/setup', E2EController::class, 'setup');
$post('/e2e/backup', E2EController::class, 'saveBackup');
$post('/e2e/backup/delete', E2EController::class, 'deleteBackups');

// Settings
$get('/privacy', ApiController::class, 'privacy');
$post('/privacy', SettingsController::class, 'updatePrivacy');
$post('/profile', SettingsController::class, 'updateProfile');
$post('/profile/remove-photo', SettingsController::class, 'removeAvatar');
$get('/devices', ApiController::class, 'devices');
$post('/devices/logout-others', SettingsController::class, 'logoutOthers');
$post('/devices/{id:[wa]\d+}/logout', SettingsController::class, 'logoutDevice');
$post('/account/export', SettingsController::class, 'exportData');
$post('/account/delete', SettingsController::class, 'deleteAccount');

$router->get('/api/{rest:.*}', static fn () => (new ApiController())->missing());
$router->post('/api/{rest:.*}', static fn () => (new ApiController())->missing());
