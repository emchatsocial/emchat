<?php /** One follow request. Once accepted, the row offers to follow back.  @var array $r */ ?>
<div class="notif notif--request">
  <?= $view->partial('avatar', ['u' => $r, 'size' => 'md']) ?>
  <div class="notif__text">
    <a class="notif__go" href="<?= e(url('@' . $r['username'])) ?>"><strong><?= e($r['display_name']) ?></strong></a>
    <span>@<?= e($r['username']) ?></span>
  </div>
  <div class="notif__cta">
    <form method="post" action="<?= e(url('/x/approve/' . $r['username'])) ?>" data-ajax="request"><?= csrf_field() ?><button class="btn btn--primary btn--sm"><?= t('Accept') ?></button></form>
    <form method="post" action="<?= e(url('/x/deny/' . $r['username'])) ?>" data-ajax="request"><?= csrf_field() ?><button class="notif__no" aria-label="<?= t('Decline') ?>" title="<?= t('Decline') ?>"><?= icon('x', '', 17) ?></button></form>
    <?= $view->partial('follow_button', ['username' => $r['username'], 'status' => $r['mine'] ?? 'none', 'hidden' => true]) ?>
  </div>
</div>
