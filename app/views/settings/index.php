<?php /** @var array $user  @var string $section */ ?>
<div class="settings settings--home">
  <div class="settings__nav">
    <div class="page-head"><h1><?= t('Settings') ?></h1></div>
    <a class="setme" href="<?= e(url('@' . $user['username'])) ?>">
      <?= $view->partial('avatar', ['u' => $user, 'size' => 'lg']) ?>
      <span class="setme__id"><strong><?= e($user['display_name']) ?></strong><small>@<?= e($user['username']) ?></small></span>
      <?= icon('chevron-right', 'setrow__go', 18) ?>
    </a>
    <?= $view->partial('settings_nav', ['section' => $section]) ?>
  </div>
  <section class="settings__pane">
    <div class="sethero">
      <?= $view->partial('avatar', ['u' => $user, 'size' => 'xl']) ?>
      <h2><?= e($user['display_name']) ?></h2>
      <p><?= e($user['email']) ?></p>
      <a class="btn btn--ghost" href="<?= e(url('/settings/profile')) ?>"><?= t('Edit profile') ?></a>
    </div>
    <div class="setlist">
      <a class="setrow" href="<?= e(url('/settings/privacy')) ?>">
        <span class="setrow__text"><strong><?= t('Private account') ?></strong></span>
        <span class="setrow__value"><?= $user['is_private'] ? t('On') : t('Off') ?></span><?= icon('chevron-right', 'setrow__go', 18) ?>
      </a>
      <a class="setrow" href="<?= e(url('/settings/privacy')) ?>">
        <span class="setrow__text"><strong><?= t('Shown in search') ?></strong></span>
        <span class="setrow__value"><?= $user['discoverable'] ? t('On') : t('Off') ?></span><?= icon('chevron-right', 'setrow__go', 18) ?>
      </a>
      <a class="setrow" href="<?= e(url('/settings/account')) ?>">
        <span class="setrow__text"><strong><?= t('Download your data') ?></strong></span>
        <?= icon('chevron-right', 'setrow__go', 18) ?>
      </a>
    </div>
  </section>
</div>
