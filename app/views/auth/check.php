<?php /** @var string $email  @var ?string $debug_link */ ?>
<div class="auth__icon"><?= icon('mail','',34) ?></div>
<h1 class="auth__title"><?= t('Check your email') ?></h1>
<p class="auth__sub">
  <?= t('We sent a sign-in link to <strong>{0}</strong>. Open it on this device to continue. It expires in 15 minutes.', [e($email)]) ?>
</p>

<form method="post" action="<?= e(url('/login/resend')) ?>" class="auth__form">
  <?= csrf_field() ?>
  <button class="btn btn--ghost btn--block" type="submit"><?= icon('mail','',15) ?> <?= t('Resend email') ?></button>
</form>

<p class="auth__meta">
  <?= t('Wrong address? {0}Start over</a>. Didn\'t arrive? Check your spam folder.', ['<a href="' . e(url('/login')) . '">']) ?>
</p>

<?php if ($debug_link): ?>
  <div class="devbox">
    <p><?= t('<strong>Local dev only.</strong> Email sending is off, use this link to sign in:') ?></p>
    <a href="<?= e($debug_link) ?>" class="btn btn--primary btn--block"><?= t('Skip email &amp; sign in') ?></a>
  </div>
<?php endif; ?>
