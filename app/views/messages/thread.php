<?php
/** @var array $threads  @var array $messages  @var ?array $other  @var ?array $group
 *  @var bool $is_group  @var bool $is_request  @var ?string $seen_at  @var int $cid
 *  @var mixed $active  @var int $last_id */
$user = current_user();
$is_group   = $is_group ?? false;
$is_request = $is_request ?? false;
$group      = $group ?? null;
$seen_at    = $seen_at ?? null;
$peerName   = $is_group ? ($group['title'] ?? t('Group')) : ($other['display_name'] ?? t('Chat'));
$otherSuspended = !$is_group && $other && !empty($other['suspended_at']);

// "Seen" under the last outgoing message
$seenLine = false;
if ($seen_at && $messages) {
    $last = end($messages);
    if ((int) $last['sender_id'] === (int) $user['id'] && empty($last['deleted_at'])
        && strtotime($seen_at) >= strtotime($last['created_at'])) {
        $seenLine = true;
    }
}
?>
<div class="messenger">
  <div class="messenger__list">
    <?= $view->partial('thread_list', ['threads' => $threads, 'active' => $active]) ?>
  </div>
  <?php $e2eChat = ($is_group || $other) && \App\Models\E2E::enabledFor($user); ?>
  <div class="messenger__panel" data-conversation="<?= (int) $cid ?>"
       data-poll-url="<?= e(url('/messages/' . $cid)) ?>" data-last-id="<?= (int) $last_id ?>"
       <?= $e2eChat ? 'data-e2e-chat="1"' . ($is_group ? ' data-e2e-group="1"' : ' data-e2e-peer="' . e($other['username']) . '"') : '' ?>>
    <header class="messenger__head">
      <a class="back--inline" href="<?= e(url('/messages')) ?>" aria-label="<?= t('Back to messages') ?>"><?= icon('arrow-left', '', 20) ?></a>

      <?php if ($is_group): ?>
        <a class="messenger__peer" href="<?= e(url('/messages/' . $cid . '/info')) ?>">
          <?php if (!empty($group['photo_path'])): ?>
            <img class="avatar" src="<?= e(media_url($group['photo_path'])) ?>" alt="" width="96" height="96">
            <span class="avatar avatar--fallback" aria-hidden="true" hidden><?= icon('users', '', 18) ?></span>
          <?php else: ?>
            <span class="avatar avatar--fallback" aria-hidden="true"><?= icon('users', '', 18) ?></span>
          <?php endif; ?>
          <span><strong><?= e($group['title'] ?: t('Group')) ?></strong><small><?= t('{0} members', [(int) $group['member_count']]) ?></small></span>
        </a>
      <?php elseif ($other): ?>
        <a class="messenger__peer" href="<?= e(url('@' . $other['username'])) ?>">
          <?= $view->partial('avatar', ['u' => $other, 'size' => 'md']) ?>
          <span><strong><?= e($other['display_name']) ?></strong><small>@<?= e($other['username']) ?></small></span>
        </a>
      <?php endif; ?>

      <div class="messenger__headtools">
        <?php if ($is_group): ?>
          <a class="btn btn--icon" href="<?= e(url('/messages/' . $cid . '/info')) ?>" title="<?= t('Group info') ?>" aria-label="<?= t('Group info') ?>"><?= icon('info', '', 19) ?></a>
        <?php endif; ?>
        <details class="messenger__menu">
          <summary aria-label="<?= t('Chat options') ?>"><?= icon('more', '', 20) ?></summary>
          <div class="menu">
            <?php if ($is_group): ?>
              <a class="menu__item" href="<?= e(url('/messages/' . $cid . '/info')) ?>"><?= icon('info') ?> <?= t('Group info') ?></a>
            <?php elseif ($other): ?>
              <a class="menu__item" href="<?= e(url('@' . $other['username'])) ?>"><?= icon('user') ?> <?= t('View profile') ?></a>
            <?php endif; ?>
            <form method="post" action="<?= e(url('/messages/' . $cid . '/delete')) ?>"
                  data-group-action data-confirm="<?= t('Delete your copy of this chat? It comes back if a new message arrives.') ?>">
              <?= csrf_field() ?>
              <button class="menu__item menu__item--danger" type="submit"><?= icon('trash') ?> <?= t('Delete chat') ?></button>
            </form>
            <?php if ($is_group): ?>
              <form method="post" action="<?= e(url('/messages/' . $cid . '/leave')) ?>"
                    data-group-action data-confirm="<?= t('Leave this group?') ?>">
                <?= csrf_field() ?>
                <button class="menu__item menu__item--danger" type="submit"><?= icon('logout') ?> <?= t('Leave group') ?></button>
              </form>
            <?php elseif ($other): ?>
              <form method="post" action="<?= e(url('/x/block/' . $other['username'])) ?>" data-ajax="quiet" data-confirm="<?= t('Block @{0}? They won\'t be able to message or find you.', [e($other['username'])]) ?>">
                <?= csrf_field() ?>
                <button class="menu__item menu__item--danger" type="submit"><?= icon('ban') ?> <?= t('Block @{0}', [e($other['username'])]) ?></button>
              </form>
            <?php endif; ?>
          </div>
        </details>
      </div>
    </header>

    <div class="messenger__scroll" data-messages>
      <?= $view->partial('messages_list', ['messages' => $messages, 'user' => $user, 'isGroup' => $is_group]) ?>
      <?php if ($seenLine): ?><div class="dmt__seen" data-seen><?= t('Seen') ?></div><?php endif; ?>
    </div>

    <?php if ($is_request): ?>
      <div class="reqbar">
        <p class="reqbar__text"><?= $is_group ? t('<strong>{0}</strong> wants to send you a group message. Accept to reply, or delete it. The group won\'t be told.', [e($peerName)]) : t('<strong>{0}</strong> wants to send you a message. Accept to reply, or delete it. They won\'t be told.', [e($peerName)]) ?></p>
        <div class="reqbar__actions">
          <form method="post" action="<?= e(url('/messages/' . $cid . '/accept')) ?>" data-group-action>
            <?= csrf_field() ?><button class="btn btn--primary" type="submit"><?= t('Accept') ?></button>
          </form>
          <form method="post" action="<?= e(url('/messages/' . $cid . '/decline')) ?>"
                data-group-action data-confirm="<?= t('Delete this message request from {0}?', [e($peerName)]) ?>">
            <?= csrf_field() ?><button class="btn btn--ghost" type="submit"><?= t('Delete') ?></button>
          </form>
        </div>
      </div>
    <?php elseif (($block_state ?? null) === 'you'): ?>
      <div class="reqbar">
        <p class="reqbar__text"><?= t('You blocked @{0}. Neither of you can send messages here while they\'re blocked.', [e($other['username'])]) ?></p>
        <div class="reqbar__actions">
          <form method="post" action="<?= e(url('/x/unblock/' . $other['username'])) ?>" data-group-action>
            <?= csrf_field() ?><button class="btn btn--ghost" type="submit"><?= t('Unblock') ?></button>
          </form>
        </div>
      </div>
    <?php elseif (($block_state ?? null) === 'them'): ?>
      <div class="reqbar">
        <p class="reqbar__text"><?= t('You can\'t send messages in this chat anymore.') ?></p>
      </div>
    <?php elseif ($otherSuspended): ?>
      <div class="reqbar">
        <p class="reqbar__text"><?= t('This account is suspended. You can\'t send new messages here, but your chat history stays as it was.') ?></p>
      </div>
    <?php else: ?>
      <form class="messenger__compose" method="post" action="<?= e(url('/messages/' . $cid)) ?>"
            enctype="multipart/form-data" data-ajax="message">
        <?= csrf_field() ?>
        <input type="hidden" name="reply_to" value="" data-reply-input>
        <?php if ($e2eChat): ?><p class="e2e-status" data-e2e-status hidden></p><?php endif; ?>
        <div class="messenger__replybar" data-reply-bar hidden>
          <div class="messenger__replybar-body">
            <span class="messenger__replybar-to" data-reply-to></span>
            <span class="messenger__replybar-text" data-reply-text></span>
          </div>
          <button class="messenger__replybar-x" type="button" data-reply-cancel aria-label="<?= t('Cancel reply') ?>"><?= icon('x', '', 14) ?></button>
        </div>
        <div class="messenger__attachments" data-attach-previews hidden></div>
        <div class="messenger__composerow">
          <label class="btn btn--icon" title="<?= t('Attach photo, video or file') ?>">
            <?= icon('plus', '', 22) ?><input type="file" name="files[]" multiple hidden data-attach-input
                     accept="image/*,video/*,audio/*,.pdf,.doc,.docx,.xls,.xlsx,.csv,.txt,.zip">
          </label>
          <label class="sr-only" for="msg-body"><?= t('Message') ?></label>
          <textarea id="msg-body" name="body" rows="1" placeholder="<?= t('Message&hellip;') ?>" data-autogrow></textarea>
          <button class="messenger__send" type="submit" aria-label="<?= t('Send') ?>"><?= icon('arrow-up', '', 20) ?></button>
        </div>
      </form>
    <?php endif; ?>
  </div>
</div>
