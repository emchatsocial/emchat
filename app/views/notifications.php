<?php /** @var array $items  @var array $requests  @var array $viewer */
$verb = [
    'like' => t('liked your post'), 'follow' => t('followed you'),
    'follow_request' => t('asked to follow you'), 'comment' => t('replied to your post'),
    'mention' => t('mentioned you'), 'message' => t('sent you a message'),
];
$kindIcon = [
    'like' => 'heart-fill', 'follow' => 'user-fill', 'follow_request' => 'user-fill',
    'comment' => 'chat-fill', 'mention' => 'chat-fill', 'message' => 'chat-fill', 'removed' => 'shield',
];
$lastGroup = '';
?>
<div class="page-head"><h1><?= t('Notifications') ?></h1></div>

<?php if ($requests): ?>
  <section class="notif-list">
    <h2 class="notif-group"><?= t('Follow requests') ?></h2>
    <?php foreach ($requests as $r): ?>
      <div class="notif notif--request">
        <a href="<?= e(url('@' . $r['username'])) ?>" aria-label="<?= t('{0}\'s profile', [e($r['display_name'])]) ?>"><?= $view->partial('avatar', ['u' => $r, 'size' => 'md']) ?></a>
        <div class="notif__text">
          <a href="<?= e(url('@' . $r['username'])) ?>"><strong><?= e($r['display_name']) ?></strong></a>
          <span>@<?= e($r['username']) ?></span>
        </div>
        <div class="notif__cta">
          <form method="post" action="<?= e(url('/x/approve/' . $r['username'])) ?>" data-ajax="request"><?= csrf_field() ?><button class="btn btn--primary btn--sm"><?= t('Accept') ?></button></form>
          <form method="post" action="<?= e(url('/x/deny/' . $r['username'])) ?>" data-ajax="request"><?= csrf_field() ?><button class="btn btn--ghost btn--sm"><?= t('Decline') ?></button></form>
        </div>
      </div>
    <?php endforeach; ?>
  </section>
<?php endif; ?>

<section class="notif-list">
  <?php if (!$items): ?>
    <div class="empty"><div class="empty__icon"><?= icon('bell', '', 30) ?></div><h2><?= t('Nothing yet') ?></h2><p><?= t('Likes, follows, replies and mentions will appear here.') ?></p></div>
  <?php else: ?>
    <?php foreach ($items as $n): ?>
      <?php
        $href = match ($n['type']) {
            'removed' => url('/settings/contact'),
            'follow', 'follow_request' => url('@' . $n['username']),
            'message' => url('/messages/' . (int) $n['subject_id']),
            default => $n['subject_id'] ? url('/p/' . (int) $n['subject_id']) : '#',
        };
        $ts = strtotime($n['created_at']);
        $group = $ts >= strtotime('today') ? t('Today') : ($ts >= strtotime('-7 days') ? t('This week') : t('Earlier'));
      ?>
      <?php if ($group !== $lastGroup): $lastGroup = $group; ?><h2 class="notif-group"><?= e($group) ?></h2><?php endif; ?>
      <a class="notif notif--<?= e($n['type']) ?> <?= $n['read_at'] ? '' : 'is-unread' ?>" href="<?= e($href) ?>">
        <span class="notif__who">
          <?= $view->partial('avatar', ['u' => $n, 'size' => 'md']) ?>
          <span class="notif__kind"><?= icon($kindIcon[$n['type']] ?? 'bell-fill', '', 12) ?></span>
        </span>
        <div class="notif__text">
          <?php if ($n['type'] === 'removed'): ?>
            <strong><?= t('Your post was removed') ?></strong>
            <span><?= t('It looked like crypto promotion. If that\'s a mistake, tap here to contact us.') ?></span>
          <?php else: ?>
            <strong><?= e($n['display_name']) ?></strong>
            <span><?= e($verb[$n['type']] ?? t('did something')) ?></span>
          <?php endif; ?>
          <time><?= e(time_ago($n['created_at'])) ?></time>
        </div>
      </a>
    <?php endforeach; ?>
  <?php endif; ?>
</section>
