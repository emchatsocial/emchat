<?php /** Opens a settings page: menu on the left (hidden on phones) and the page on the right. Close with </section></div>.
 *  @var string $section  @var string $title */ ?>
<div class="settings">
  <div class="settings__nav">
    <div class="page-head"><h1><?= t('Settings') ?></h1></div>
    <?= $view->partial('settings_nav', ['section' => $section]) ?>
  </div>
  <section class="settings__pane">
    <div class="page-head">
      <a class="headbtn settings__back" href="<?= e(url('/settings')) ?>" aria-label="<?= t('Back to settings') ?>"><?= icon('arrow-left', '', 22) ?></a>
      <h1><?= e($title) ?></h1>
    </div>
