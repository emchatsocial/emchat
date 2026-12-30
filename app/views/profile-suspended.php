<?php /** @var array $profile  @var bool $is_admin_viewer */ ?>
<section class="wrap errorpage">
  <p class="errorpage__code"><?= icon('ban', '', 48) ?></p>
  <h1><?= t('@{0}\'s account has been suspended', [e($profile['username'])]) ?></h1>
  <p><?= t('Their posts and profile aren\'t available while their account is suspended.') ?></p>
  <?php if (!empty($is_admin_viewer)): ?>
    <p><a class="btn btn--ghost" href="<?= e(url('/admin/users')) ?>"><?= t('Manage in Admin') ?></a></p>
  <?php else: ?>
    <p><a class="btn btn--primary" href="<?= e(url('/')) ?>"><?= t('Back to home') ?></a></p>
  <?php endif; ?>
</section>
