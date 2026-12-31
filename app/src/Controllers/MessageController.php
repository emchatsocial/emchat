<?php
declare(strict_types=1);

namespace App\Controllers;

use App\App;
use App\Request;
use App\Upload;
use App\Models\E2E;
use App\Models\Messaging;
use App\Models\Notification;
use App\Models\Social;
use App\Models\User;

final class MessageController extends Controller
{
    public function inbox(): void
    {
        $user = require_login();
        $this->render('messages/index', [
            'meta'    => $this->meta(['title' => t('Messages') . ' · ' . config('app_name'), 'robots' => 'noindex,nofollow']),
            'threads' => Messaging::inbox((int) $user['id']),
            'active'  => null,
        ]);
    }

    public function requests(): void
    {
        $user = require_login();
        $uid  = (int) $user['id'];
        $this->render('messages/requests', [
            'meta'    => $this->meta(['title' => t('Message requests') . ' · ' . config('app_name'), 'robots' => 'noindex,nofollow']),
            'threads' => Messaging::inbox($uid),
            'requests' => Messaging::requests($uid),
            'active'  => 'requests',
        ]);
    }

    public function acceptRequest(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $uid  = (int) $user['id'];
        $cid  = (int) $params['id'];
        if (!Messaging::acceptRequest($cid, $uid)) {
            $this->fail(t('That request is no longer available.'));
        }
        if (Request::wantsJson()) {
            json_response(['ok' => true, 'message' => t('Request accepted'), 'redirect' => url('/messages/' . $cid)]);
        }
        flash(t('Message request accepted.'), 'success');
        redirect('/messages/' . $cid);
    }

    public function declineRequest(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $uid  = (int) $user['id'];
        $cid  = (int) $params['id'];
        if (!Messaging::declineRequest($cid, $uid)) {
            $this->fail(t('That request is no longer available.'));
        }
        if (Request::wantsJson()) {
            json_response(['ok' => true, 'message' => t('Request deleted'), 'redirect' => url('/messages/requests')]);
        }
        flash(t('Message request deleted.'), 'success');
        redirect('/messages/requests');
    }

    public function deleteChat(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $uid  = (int) $user['id'];
        $cid  = (int) $params['id'];
        if (!Messaging::clearChat($cid, $uid)) {
            $this->fail(t('This conversation is unavailable.'));
        }
        if (Request::wantsJson()) {
            json_response(['ok' => true, 'message' => t('Chat deleted'), 'redirect' => url('/messages')]);
        }
        flash(t('Chat deleted.'), 'success');
        redirect('/messages');
    }

    public function compose(): void
    {
        $user = require_login();
        $q = trim((string) Request::input('q', ''));
        if ($q !== '') {
            $this->throttleSearch('/messages');
        }
        $people = Messaging::searchRecipients((int) $user['id'], $q, 25);

        if (Request::wantsJson()) {
            json_response([
                'ok'   => true,
                'html' => $this->view->partial('recipient_list', ['people' => $people]),
            ]);
        }
        $this->render('messages/new', [
            'meta'    => $this->meta(['title' => t('New message') . ' · ' . config('app_name'), 'robots' => 'noindex']),
            'threads' => Messaging::inbox((int) $user['id']),
            'people'  => $people,
            'query'   => $q,
            'active'  => 'new',
        ]);
    }

    public function start(array $params): void
    {
        $user = require_login();
        $other = User::findByUsername($params['username'] ?? '');
        if (!$other || $other['suspended_at'] !== null) {
            abort(404);
        }
        $this->throttle('open-chat', 60, 3600, '/messages');
        $cid = Messaging::conversationWith((int) $user['id'], (int) $other['id']);
        if (!$cid) {
            flash(t('You can\'t message that account.'), 'error');
            redirect('/@' . $other['username']);
        }
        redirect("/messages/{$cid}");
    }

    public function thread(array $params): void
    {
        $user = require_login();
        $uid = (int) $user['id'];
        $cid = (int) $params['id'];
        if (!Messaging::isParticipant($cid, $uid)) {
            abort(404);
        }

        $isGroup = Messaging::isGroup($cid);

        // Incremental poll: ?after=<lastMessageId>&rev=<epoch>
        if (Request::wantsJson()) {
            $after = Request::int('after');
            if ($after > 0) {
                $fresh = array_reverse(Messaging::messages($cid, 60, $after, $uid));
                $rev = Request::int('rev');
                $revised = $rev > 0 ? Messaging::revisedSince($cid, $uid, $rev) : [];
                Messaging::markRead($cid, $uid);
                json_response([
                    'ok'    => true,
                    'now'   => time(),
                    'seen'  => $this->lastMessageSeen($cid, $uid, $isGroup),
                    'items' => array_map(fn ($m) => [
                        'id'   => (int) $m['id'],
                        'mine' => (int) $m['sender_id'] === $uid,
                        'html' => $this->view->partial('message_item', ['m' => $m, 'user' => $user, 'isGroup' => $isGroup]),
                    ], $fresh),
                    'revised' => array_map(fn ($m) => [
                        'id'   => (int) $m['id'],
                        'html' => $this->view->partial('message_item', ['m' => $m, 'user' => $user, 'isGroup' => $isGroup]),
                    ], $revised),
                ]);
            }
            $all = array_reverse(Messaging::messages($cid, 100, 0, $uid));
            Messaging::markRead($cid, $uid);
            json_response(['ok' => true, 'html' => $this->view->partial('messages_list', ['messages' => $all, 'user' => $user, 'isGroup' => $isGroup])]);
        }

        Messaging::markRead($cid, $uid);
        $messages = array_reverse(Messaging::messages($cid, 100, 0, $uid));
        $group = $isGroup ? Messaging::groupMeta($cid) : null;
        $other = $isGroup ? null : Messaging::other($cid, $uid);
        $isRequest = Messaging::participantState($cid, $uid) === 'request';
        // 'you' = viewer blocked them, 'them' = they blocked the viewer, null = no block
        $blockState = null;
        if ($other) {
            if (App::db()->column('SELECT 1 FROM blocks WHERE blocker_id = ? AND blocked_id = ?', [$uid, $other['id']])) {
                $blockState = 'you';
            } elseif (App::db()->column('SELECT 1 FROM blocks WHERE blocker_id = ? AND blocked_id = ?', [$other['id'], $uid])) {
                $blockState = 'them';
            }
        }
        $seenAt = (!$isGroup && !$isRequest) ? Messaging::readReceipt($cid, $uid) : null;

        $title = $isGroup
            ? (($group['title'] ?? t('Group')) . ' · ' . config('app_name'))
            : (t('Chat with @{0}', [$other['username'] ?? '']) . ' · ' . config('app_name'));

        $this->render('messages/thread', [
            'meta'     => $this->meta(['title' => $title, 'robots' => 'noindex,nofollow']),
            'threads'  => Messaging::inbox($uid),
            'messages' => $messages,
            'other'    => $other,
            'group'    => $group,
            'is_group'   => $isGroup,
            'is_admin'   => $isGroup && Messaging::isAdmin($cid, $uid),
            'is_request' => $isRequest,
            'block_state' => $blockState,
            'seen_at'  => $seenAt,
            'cid'      => $cid,
            'active'   => $isRequest ? 'requests' : $cid,
            'last_id'  => $messages ? (int) end($messages)['id'] : 0,
        ]);
    }

    // ---------------------------------------------------------------- groups

    public function newGroup(): void
    {
        $user = require_login();
        $people = Messaging::searchRecipients((int) $user['id'], '', 50);
        $this->render('messages/new_group', [
            'meta'    => $this->meta(['title' => t('New group') . ' · ' . config('app_name'), 'robots' => 'noindex']),
            'threads' => Messaging::inbox((int) $user['id']),
            'people'  => $people,
            'active'  => 'new',
        ]);
    }

    public function createGroup(): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $uid  = (int) $user['id'];
        $this->throttle('group', 10, 3600, '/messages');

        $title   = trim((string) Request::input('title', ''));
        $members = (array) Request::raw('members', []);
        $members = array_slice(array_filter(array_map('intval', $members), fn ($x) => $x > 0), 0, 50);

        if (count($members) < 1) {
            $this->fail(t('Add at least one other person to the group.'));
        }

        $cid = Messaging::createGroup($uid, $title, $members);
        if (!$cid) {
            $this->fail(t('Add at least one other person to the group.'));
        }
        if (Request::wantsJson()) {
            json_response(['ok' => true, 'id' => $cid, 'redirect' => url('/messages/' . $cid)]);
        }
        redirect('/messages/' . $cid);
    }

    public function groupInfo(array $params): void
    {
        $user = require_login();
        $uid  = (int) $user['id'];
        $cid  = (int) $params['cid'];

        $group = Messaging::groupMeta($cid);
        if (!$group || !Messaging::isParticipant($cid, $uid)) {
            abort(404);
        }

        $isAdmin = Messaging::isAdmin($cid, $uid);
        $members = Messaging::participants($cid);
        $addable = $isAdmin ? $this->addableTo($cid, $uid) : [];

        $this->render('messages/group_info', [
            'meta'     => $this->meta(['title' => ($group['title'] ?: t('Group')) . ' · ' . config('app_name'), 'robots' => 'noindex,nofollow']),
            'threads'  => Messaging::inbox($uid),
            'group'    => $group,
            'members'  => $members,
            'addable'  => $addable,
            'is_admin' => $isAdmin,
            'cid'      => $cid,
            'active'   => $cid,
        ]);
    }

    /** @return array<int,array> people the actor may add who aren't already in */
    private function addableTo(int $cid, int $uid): array
    {
        $people = Messaging::searchRecipients($uid, '', 50);
        $inIds = array_map(fn ($m) => (int) $m['id'], Messaging::participants($cid));
        return array_values(array_filter($people, fn ($p) => !in_array((int) $p['id'], $inIds, true)));
    }

    public function addMembers(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $uid  = (int) $user['id'];
        $cid  = (int) $params['cid'];

        $this->throttleGroup($cid);

        $ids = array_slice(array_filter(array_map('intval', (array) Request::raw('members', [])), fn ($x) => $x > 0), 0, 50);
        if (!$ids) {
            $this->fail(t('Pick someone to add.'));
        }
        $n = Messaging::addMembers($cid, $uid, $ids);
        if (!$n) {
            $this->fail(Messaging::isAdmin($cid, $uid) ? t('You can\'t message that account.') : t('Only group admins can add people.'));
        }
        $this->groupDone($cid, $n === 1 ? t('Added 1 person.') : t('Added {0} people.', [$n]));
    }

    public function removeMember(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $cid  = (int) $params['cid'];
        $this->throttleGroup($cid);
        if (!Messaging::removeMember($cid, (int) $user['id'], (int) $params['uid'])) {
            $this->fail(t('Only group admins can remove people.'));
        }
        $this->groupDone($cid, t('Member removed.'));
    }

    public function setRole(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $cid  = (int) $params['cid'];
        $role = Request::input('role') === 'admin' ? 'admin' : 'member';
        $this->throttleGroup($cid);
        if (!Messaging::setRole($cid, (int) $user['id'], (int) $params['uid'], $role)) {
            $this->fail(t('Only group admins can change roles.'));
        }
        $this->groupDone($cid, $role === 'admin' ? t('Now an admin.') : t('Admin removed.'));
    }

    public function renameGroup(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $cid  = (int) $params['cid'];
        $this->throttleGroup($cid);
        if (!Messaging::renameGroup($cid, (int) $user['id'], (string) Request::input('title', ''))) {
            $this->fail(t('Only group admins can rename the group.'));
        }
        $this->groupDone($cid, t('Group name updated.'));
    }

    /** Every change leaves a notice in the chat, so nobody can flood a group with them. */
    private function throttleGroup(int $cid): void
    {
        $this->throttle('group-change', 60, 3600, '/messages/' . $cid . '/info');
    }

    /** Success response for a group-management action: JSON for AJAX, redirect otherwise. */
    private function groupDone(int $cid, string $message): never
    {
        if (Request::wantsJson()) {
            json_response(['ok' => true, 'message' => $message, 'reload' => true]);
        }
        flash($message, 'success');
        redirect('/messages/' . $cid . '/info');
    }

    public function setPhoto(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $cid  = (int) $params['cid'];
        if (!Messaging::isAdmin($cid, (int) $user['id'])) {
            $this->fail(t('Only group admins can change the photo.'));
        }
        $file = $_FILES['photo'] ?? null;
        if (!$file || ($file['error'] ?? UPLOAD_ERR_NO_FILE) !== UPLOAD_ERR_OK) {
            $this->fail(t('Choose an image.'));
        }
        $this->throttle('photo', 20, 3600, '/messages/' . $cid . '/info');
        $res = \App\Image::process($file, 'groups', 512, 512);
        if (isset($res['error'])) {
            $this->fail($res['error']);
        }
        Messaging::setGroupPhoto($cid, (int) $user['id'], $res['path']);
        $this->groupDone($cid, t('Group photo updated.'));
    }

    public function leaveGroup(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $cid  = (int) $params['cid'];
        if (!Messaging::leaveGroup($cid, (int) $user['id'])) {
            $this->fail(t('You are not in that group.'));
        }
        if (Request::wantsJson()) {
            json_response(['ok' => true, 'message' => t('You left the group.'), 'redirect' => url('/messages')]);
        }
        flash(t('You left the group.'), 'success');
        redirect('/messages');
    }

    public function send(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $uid = (int) $user['id'];
        $cid = (int) $params['id'];

        if (!Messaging::isParticipant($cid, $uid)) {
            $this->fail(t('This conversation is unavailable.'));
        }
        if (!Messaging::isGroup($cid)) {
            $other = Messaging::other($cid, $uid);
            if ($other && $other['suspended_at'] !== null) {
                $this->fail(t('You can\'t send messages to this account right now.'));
            }
            if ($other && Social::blockedEitherWay($uid, (int) $other['id'])) {
                $this->fail(t('You can\'t send messages to this account.'));
            }
        }

        $body = trim((string) Request::input('body', ''));
        $replyTo = Request::int('reply_to') ?: null;
        $encrypted = E2E::isEnvelope($body);
        if ($encrypted && !$this->validEnvelopeFor($cid, $uid, $body)) {
            $this->fail(t('This encrypted message could not be sent. Refresh the page and try again.'));
        }
        if ($body !== '' && !$encrypted && looks_like_flood($body)) {
            $this->fail(t('That looks like spam. Try writing something more varied.'));
        }
        // Limits come before the files, so nothing is stored for a message that isn't sent.
        if (!App::limiter()->attempt('message:' . $uid, ...array_values(config('message_rate', ['max' => 60, 'per_seconds' => 300])))) {
            $this->fail(t('You\'re sending messages too fast. Please slow down.'));
        }
        if (!$this->roomForFiles((array) ($_FILES['files'] ?? []))) {
            $this->fail(t('That\'s a lot of files for one day. Please try again tomorrow.'));
        }
        // v2 encrypted messages upload their attachments as ciphertext.
        $attachments = ($encrypted && str_starts_with($body, 'e2e2:')) ? $this->intakeFiles(true) : $this->intakeFiles();
        if ($body === '' && !$attachments) {
            $this->fail(t('Type a message or attach a file.'));
        }

        $id = Messaging::send($cid, $uid, $body, $attachments, $replyTo);
        if (!$id) {
            $this->discardFiles($attachments);
            $this->fail(t('Message not sent.'));
        }

        if (Request::wantsJson()) {
            $msg = Messaging::messageById($id, $uid);
            json_response([
                'ok'   => true,
                'id'   => $id,
                'html' => $msg ? $this->view->partial('message_item', ['m' => $msg, 'user' => $user]) : '',
            ]);
        }
        redirect("/messages/{$cid}");
    }

    public function editMessage(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $uid = (int) $user['id'];
        $mid = (int) $params['mid'];

        if (Messaging::conversationOf($mid) !== (int) $params['cid'] || !Messaging::isParticipant((int) $params['cid'], $uid)) {
            $this->fail(t('That message is unavailable.'));
        }
        $this->throttle('edit', 100, 3600, '/messages/' . (int) $params['cid']);
        $editBody = (string) Request::input('body', '');
        if (E2E::isEnvelope($editBody)) {
            if (!$this->validEnvelopeFor((int) $params['cid'], $uid, $editBody)) {
                $this->fail(t('This encrypted message could not be saved. Refresh the page and try again.'));
            }
        } elseif (looks_like_flood($editBody)) {
            $this->fail(t('That looks like spam. Try writing something more varied.'));
        }
        $updated = Messaging::editMessage($mid, $uid, $editBody);
        if (!$updated) {
            $this->fail(t('This message can no longer be edited.'));
        }
        json_response([
            'ok'   => true,
            'id'   => $mid,
            'html' => $this->view->partial('message_item', ['m' => $updated, 'user' => $user]),
        ]);
    }

    public function deleteMessage(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $uid = (int) $user['id'];
        $mid = (int) $params['mid'];
        $scope = Request::input('scope') === 'all' ? 'all' : 'me';

        if (Messaging::conversationOf($mid) !== (int) $params['cid'] || !Messaging::isParticipant((int) $params['cid'], $uid)) {
            $this->fail(t('That message is unavailable.'));
        }

        if ($scope === 'all') {
            if (!Messaging::deleteForEveryone($mid, $uid)) {
                $this->fail(t('You can only delete your own messages for everyone.'));
            }
            $fresh = Messaging::messageById($mid, $uid);
            json_response([
                'ok'    => true,
                'scope' => 'all',
                'id'    => $mid,
                'html'  => $fresh ? $this->view->partial('message_item', ['m' => $fresh, 'user' => $user]) : '',
            ]);
        }

        Messaging::deleteForMe($mid, $uid);
        json_response(['ok' => true, 'scope' => 'me', 'id' => $mid]);
    }

    public function reportMessage(array $params): void
    {
        $this->verifyCsrf();
        $user = require_login();
        $uid = (int) $user['id'];
        $mid = (int) $params['mid'];
        $this->throttle('report', 20, 3600, '/messages/' . (int) $params['cid']);

        if (Messaging::conversationOf($mid) !== (int) $params['cid'] || !Messaging::isParticipant((int) $params['cid'], $uid)) {
            $this->fail(t('That message is unavailable.'));
        }
        // For an encrypted message the server can't read, the reporter's browser
        // shares the decrypted text it is reporting.
        $evidence = '';
        $msg = Messaging::messageById($mid, $uid);
        if ($msg && E2E::isEnvelope((string) $msg['body'])) {
            $evidence = mb_substr(strip_invisible_chars((string) Request::input('evidence', '')), 0, 4000);
        }
        \App\Models\Report::file(
            $uid, 'message', $mid,
            (string) Request::input('reason', 'other'),
            (string) Request::input('note', ''),
            $evidence
        );
        json_response(['ok' => true]);
    }

    /** 1:1 chats: has the other person read the latest message, if the viewer sent it? (drives the live "Seen" marker) */
    private function lastMessageSeen(int $cid, int $uid, bool $isGroup): bool
    {
        if ($isGroup || Messaging::participantState($cid, $uid) === 'request') {
            return false;
        }
        $last = Messaging::messages($cid, 1, 0, $uid)[0] ?? null;
        if (!$last || (int) $last['sender_id'] !== $uid || !empty($last['deleted_at'])) {
            return false;
        }
        $seenAt = Messaging::readReceipt($cid, $uid);
        return $seenAt !== null && strtotime($seenAt) >= strtotime($last['created_at']);
    }

    /** An encrypted body must use the sender's own key and only keys of people in this chat (e2e1: 1:1 only). */
    private function validEnvelopeFor(int $cid, int $uid, string $body): bool
    {
        if (!E2E::enabledFor(current_user())) {
            return false;
        }
        if (str_starts_with($body, 'e2e2:')) {
            return E2E::validEnvelope2($body, $uid, array_map(fn ($p) => (int) $p['id'], Messaging::participants($cid)));
        }
        if (Messaging::isGroup($cid)) {
            return false;
        }
        $other = Messaging::other($cid, $uid);
        return $other !== null && E2E::validEnvelope($body, $uid, (int) $other['id']);
    }

    /** @return array<int,array> */
    private function intakeFiles(bool $encrypted = false): array
    {
        $files = $_FILES['files'] ?? null;
        if (!$files || !is_array($files['name'] ?? null)) {
            return [];
        }
        $max = (int) config('max_attach_permsg', 6);
        $out = [];
        $count = min(count($files['name']), $max);
        for ($i = 0; $i < $count; $i++) {
            if (($files['error'][$i] ?? UPLOAD_ERR_NO_FILE) === UPLOAD_ERR_NO_FILE) {
                continue;
            }
            $res = ($encrypted ? [Upload::class, 'encryptedBlob'] : [Upload::class, 'messageFile'])([
                'name'     => $files['name'][$i],
                'type'     => $files['type'][$i],
                'tmp_name' => $files['tmp_name'][$i],
                'error'    => $files['error'][$i],
                'size'     => $files['size'][$i],
            ]);
            if (isset($res['error'])) {
                $this->discardFiles($out);
                $this->fail($res['error']);
            }
            $out[] = $res;
        }
        return $out;
    }

    private function fail(string $message): never
    {
        if (Request::wantsJson()) {
            json_response(['ok' => false, 'error' => $message], 422);
        }
        flash($message, 'error');
        redirect('/messages');
    }
}
