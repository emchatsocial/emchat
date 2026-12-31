<?php /** @var array $requests  @var int $waiting  @var int $show */ ?>
<div class="page-head">
  <a class="back" href="<?= e(url('/notifications')) ?>" aria-label="<?= t('Back') ?>"><?= icon('arrow-left', '', 18) ?></a>
  <h1><?= t('Follow requests') ?> <span class="page-head__n" data-requests-left<?= $waiting ? '' : ' hidden' ?>><?= $waiting ?></span></h1>
  <span></span>
</div>

<section class="notif-list notif-list--long" data-requests>
  <?php foreach ($requests as $r): ?><?= $view->partial('follow_request', ['r' => $r]) ?><?php endforeach; ?>
  <?php if ($waiting > count($requests)): ?>
    <a class="btn btn--ghost notif-more" href="<?= e(url('/notifications/requests?show=' . ($show + 50))) ?>" data-requests-more><?= t('Show more') ?></a>
  <?php endif; ?>
</section>
<div class="empty" data-requests-none<?= $requests ? ' hidden' : '' ?>>
  <div class="empty__icon"><?= icon('check', '', 30) ?></div>
  <h2><?= t('You\'re all caught up') ?></h2>
  <p><?= t('No follow requests right now.') ?></p>
</div>
