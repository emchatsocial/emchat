<?php /** @var array $user  @var string $section */ ?>
<?= $view->partial('settings_open', ['section' => $section, 'title' => t('Account')]) ?>

<h2 class="setnav__title"><?= t('Signing in') ?></h2>
<div class="setlist">
  <div class="setrow">
    <span class="setrow__ico"><?= icon('mail', '', 20) ?></span>
    <span class="setrow__text"><strong><?= e($user['email']) ?></strong><small><?= t('Verified {0}', [e(nice_date('M j, Y', strtotime($user['email_verified_at'] ?? 'now')))]) ?></small></span>
  </div>
</div>
<p class="setnote"><?= t('Your account has no password. We email you a link each time you sign in.') ?></p>

<h2 class="setnav__title"><?= t('Your data') ?></h2>
<div class="setlist">
  <form method="post" action="<?= e(url('/settings/account/export')) ?>">
    <?= csrf_field() ?>
    <button class="setrow" type="submit">
      <span class="setrow__ico"><?= icon('download', '', 20) ?></span>
      <span class="setrow__text"><strong><?= t('Download your data') ?></strong><small><?= t('Your account, posts, comments, likes, follows and the messages you sent, as a JSON file') ?></small></span>
    </button>
  </form>
</div>

<h2 class="setnav__title"><?= t('Delete account') ?></h2>
<form class="setlist setlist--form setdelete" method="post" action="<?= e(url('/settings/account/delete')) ?>" data-confirm-submit="<?= t('Permanently delete your account? This can\'t be undone.') ?>">
  <?= csrf_field() ?>
  <p><?= t('This permanently removes your profile, posts, photos, messages and connections. It can\'t be undone.') ?></p>
  <label class="field">
    <span class="field__label"><?= t('Type <strong>{0}</strong> to confirm', [e($user['username'])]) ?></span>
    <input type="text" name="confirm" autocomplete="off" autocapitalize="none" spellcheck="false">
  </label>
  <button class="btn btn--danger" type="submit"><?= t('Delete my account') ?></button>
</form>
</section></div>
