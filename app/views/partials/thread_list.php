<?php
/** @var array $threads  @var mixed $active */
$me = current_user();
$reqCount = \App\Models\Messaging::requestCount((int) ($me['id'] ?? 0));
?>
<div class="threads">
  <div class="threads__head">
    <a class="threads__back" href="<?= e(url('/feed')) ?>" aria-label="<?= t('Back') ?>"><?= icon('arrow-left', '', 22) ?></a>
    <h2><?= t('Messages') ?></h2>
    <div class="threads__head-actions">
      <a class="btn btn--icon" href="<?= e(url('/messages/new/group')) ?>" title="<?= t('New group') ?>" aria-label="<?= t('New group') ?>"><?= icon('users', '', 22) ?></a>
      <a class="btn btn--icon" href="<?= e(url('/messages/new')) ?>" title="<?= t('New message') ?>" aria-label="<?= t('New message') ?>"><?= icon('pencil', '', 22) ?></a>
    </div>
  </div>
  <?php if (count($threads) > 5): ?>
    <label class="searchbar threads__filter">
      <span class="searchbar__ico" aria-hidden="true"><?= icon('search', '', 18) ?></span>
      <input type="search" placeholder="<?= t('Search chats') ?>" aria-label="<?= t('Search chats') ?>" autocomplete="off" data-thread-filter>
    </label>
  <?php endif; ?>

  <?php if ($reqCount > 0 || $active === 'requests'): ?>
    <a class="threadrow threadrow--requests <?= $active === 'requests' ? 'is-active' : '' ?>" href="<?= e(url('/messages/requests')) ?>">
      <span class="avatar avatar--md avatar--fallback" aria-hidden="true"><?= icon('mail', '', 19) ?></span>
      <div class="threadrow__body">
        <div class="threadrow__top"><strong><?= t('Message requests') ?></strong></div>
        <p class="threadrow__preview"><?= $reqCount > 0 ? (int) $reqCount . ' waiting for your reply' : t('None right now') ?></p>
      </div>
      <?php if ($reqCount > 0): ?><span class="threadrow__count"><?= (int) $reqCount ?></span><?php endif; ?>
    </a>
  <?php endif; ?>

  <?php if (!$threads): ?>
    <p class="threads__empty"><?= t('No messages yet. Start a chat from someone\'s profile.') ?></p>
  <?php endif; ?>

  <?php foreach ($threads as $t): ?>
    <?php
      $isGroup = !empty($t['is_group']);
      $name = $isGroup ? ($t['title'] ?: t('Group')) : $t['display_name'];
      $sys  = ($t['last_kind'] ?? '') === 'system';
      $meLast = !$sys && (int) ($t['last_sender_id'] ?? 0) === (int) ($me['id'] ?? 0);
      if (\App\Models\E2E::isEnvelope((string) $t['last_body'])) { $t['last_body'] = t('Encrypted message'); }
      if ($sys) {
          $preview = trim(($t['last_sender_name'] ?? '') . ' ' . group_notice((string) $t['last_body']));
      } elseif ($meLast) {
          $preview = t('You') . ': ' . (string) $t['last_body'];
      } elseif ($isGroup && !empty($t['last_sender_name'])) {
          $preview = explode(' ', trim((string) $t['last_sender_name']))[0] . ': ' . (string) $t['last_body'];
      } else {
          $preview = (string) $t['last_body'];
      }
    ?>
    <div class="threadrow <?= (string) $t['id'] === (string) $active ? 'is-active' : '' ?> <?= $t['unread'] > 0 ? 'is-unread' : '' ?>">
      <a class="threadrow__hit" href="<?= e(url('/messages/' . $t['id'])) ?>" aria-label="<?= t('Open chat with {0}', [e($name)]) ?>"></a>
      <?php if ($isGroup && !empty($t['photo_path'])): ?>
        <img class="avatar avatar--md" src="<?= e(media_url($t['photo_path'])) ?>" alt="" loading="lazy" width="96" height="96">
        <span class="avatar avatar--md avatar--fallback" aria-hidden="true" hidden><?= icon('users', '', 18) ?></span>
      <?php elseif ($isGroup): ?>
        <span class="avatar avatar--md avatar--fallback" aria-hidden="true"><?= icon('users', '', 18) ?></span>
      <?php else: ?>
        <?= $view->partial('avatar', ['u' => $t, 'size' => 'md']) ?>
      <?php endif; ?>
      <div class="threadrow__body">
        <div class="threadrow__top">
          <strong><?= e($name) ?></strong>
          <?php if ($t['last_message_at']): ?><time><?= e(time_ago($t['last_message_at'])) ?></time><?php endif; ?>
        </div>
        <p class="threadrow__preview <?= $sys ? 'threadrow__preview--sys' : '' ?>"><?= e(mb_strimwidth($preview, 0, 46, '…')) ?></p>
      </div>
      <?php if ($t['unread'] > 0): ?><span class="threadrow__dot"></span><?php endif; ?>
      <details class="threadrow__menu">
        <summary aria-label="<?= t('Chat options') ?>"><?= icon('more', '', 18) ?></summary>
        <div class="menu">
          <form method="post" action="<?= e(url('/messages/' . $t['id'] . '/delete')) ?>"
                data-group-action data-confirm="<?= t('Delete your copy of this chat? It comes back if a new message arrives.') ?>">
            <?= csrf_field() ?>
            <button class="menu__item menu__item--danger" type="submit"><?= icon('trash') ?> <?= t('Delete chat') ?></button>
          </form>
        </div>
      </details>
    </div>
  <?php endforeach; ?>
</div>
