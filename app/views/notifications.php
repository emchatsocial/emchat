<?php /** @var array $items  @var array $requests  @var int $waiting  @var bool $few  @var array $viewer */
$verb = [
    'like' => t('liked your post'), 'follow' => t('followed you'),
    'accepted' => t('accepted your follow request'), 'comment' => t('replied to your post'),
    'mention' => t('mentioned you'), 'message' => t('sent you a message'),
];
$kindIcon = [
    'like' => 'heart-fill', 'follow' => 'user-fill', 'accepted' => 'user-fill',
    'comment' => 'chat-fill', 'mention' => 'chat-fill', 'message' => 'chat-fill', 'removed' => 'shield',
];
$lastGroup = '';
?>
<div class="page-head"><h1><?= t('Notifications') ?></h1></div>

<?php if ($requests && $few): ?>
  <section class="notif-list" data-requests>
    <h2 class="notif-group"><?= t('Follow requests') ?></h2>
    <?php foreach ($requests as $r): ?><?= $view->partial('follow_request', ['r' => $r]) ?><?php endforeach; ?>
  </section>
<?php elseif ($requests): ?>
  <a class="notif notif--requests" href="<?= e(url('/notifications/requests')) ?>">
    <span class="notif__pair"><?= $view->partial('avatar', ['u' => $requests[1], 'size' => 'sm']) ?><?= $view->partial('avatar', ['u' => $requests[0], 'size' => 'sm']) ?></span>
    <span class="notif__text"><strong><?= t('Follow requests') ?></strong><span><?= t('{0} and {1} others', [e($requests[0]['display_name']), $waiting - 1]) ?></span></span>
    <?= icon('chevron-right', 'setrow__go', 18) ?>
  </a>
<?php endif; ?>

<section class="notif-list">
  <?php if (!$items && !$requests): ?>
    <div class="empty"><div class="empty__icon"><?= icon('bell', '', 30) ?></div><h2><?= t('Nothing yet') ?></h2><p><?= t('Likes, follows, replies and mentions will appear here.') ?></p></div>
  <?php else: ?>
    <?php foreach ($items as $n): ?>
      <?php
        $href = match ($n['type']) {
            'removed' => url('/settings/contact'),
            'follow', 'accepted' => url('@' . $n['username']),
            'message' => url('/messages/' . (int) $n['subject_id']),
            default => $n['subject_id'] ? url('/p/' . (int) $n['subject_id']) : url('/notifications'),
        };
        $group = t($n['day']); // Today, This week, Earlier
        $about = $details['posts'][(int) $n['subject_id']] ?? ['text' => '', 'photo' => ''];
        $name = '<strong>' . e($n['display_name']) . '</strong>';
        $more = array_values($n['more']);
        $follow = $n['type'] === 'follow' ? $details['people'][(int) $n['actor_id']] : null;
      ?>
      <?php if ($group !== $lastGroup): $lastGroup = $group; ?><h2 class="notif-group"><?= e($group) ?></h2><?php endif; ?>
      <div class="notif notif--<?= e($n['type']) ?> <?= $n['read_at'] ? '' : 'is-unread' ?>">
        <span class="notif__who">
          <?php if ($more): ?><span class="notif__pair"><?= $view->partial('avatar', ['u' => $more[0], 'size' => 'sm']) ?><?= $view->partial('avatar', ['u' => $n, 'size' => 'sm']) ?></span><?php else: ?><?= $view->partial('avatar', ['u' => $n, 'size' => 'md']) ?><?php endif; ?>
          <span class="notif__kind"><?= icon($kindIcon[$n['type']] ?? 'bell-fill', '', 12) ?></span>
        </span>
        <div class="notif__text">
          <?php if ($n['type'] === 'removed'): ?>
            <a class="notif__go" href="<?= e($href) ?>"><strong><?= t('Your post was removed') ?></strong></a>
            <span><?= t('It looked like crypto promotion. If that\'s a mistake, tap here to contact us.') ?></span>
          <?php else: ?>
            <a class="notif__go" href="<?= e($href) ?>"><?php
              if (count($more) === 1) { echo t('{0} and {1} liked your post', [$name, '<strong>' . e($more[0]['display_name']) . '</strong>']); }
              elseif ($more) { echo t('{0} and {1} others liked your post', [$name, count($more)]); }
              else { echo $name . ' ' . e($verb[$n['type']] ?? t('did something')); }
            ?></a>
          <?php endif; ?>
          <time><?= e(time_ago($n['created_at'])) ?></time>
          <?php if ($about['text'] !== ''): ?><p class="notif__post"><?= e($about['text']) ?></p><?php endif; ?>
        </div>
        <?php if ($follow !== null): ?>
          <?= $view->partial('follow_button', ['username' => $n['username'], 'status' => $follow]) ?>
        <?php elseif ($about['photo'] !== ''): ?>
          <img class="notif__photo" src="<?= e($about['photo']) ?>" alt="" width="46" height="46" loading="lazy">
        <?php endif; ?>
      </div>
    <?php endforeach; ?>
  <?php endif; ?>
</section>
