<?php
/** @var string $content  @var array $meta */
$user = current_user();
if (!$user) { redirect('/login'); }
$tp = \App\Request::path();
$on = fn (string $p): bool => str_starts_with($tp, $p);
$selfPath = '/@' . $user['username'];
?><!doctype html>
<html lang="<?= e(\App\Lang::current()) ?>" data-theme="dark">
<head><?= $view->renderPartial('partials/head', ['meta' => $meta ?? []]) ?></head>
<body class="app">
<a class="skip-link" href="#main"><?= t('Skip to content') ?></a>
<div class="shell">
  <aside class="shell__nav"><?= $view->partial('nav', ['user' => $user]) ?></aside>
  <main id="main" class="shell__main" tabindex="-1">
    <?= $view->renderPartial('partials/flash') ?>
    <?= $content ?>
  </main>
  <div class="shell__aside">
    <?= $view->renderPartial('partials/aside', ['user' => $user]) ?>
  </div>
</div>

<div class="composer-modal" id="composer" role="dialog" aria-label="<?= t('New post') ?>" hidden>
  <div class="composer-modal__panel">
    <div class="composer-modal__head">
      <strong><?= t('New post') ?></strong>
      <button class="composer-modal__close" type="button" data-close-composer aria-label="<?= t('Close') ?>"><?= icon('x', '', 18) ?></button>
    </div>
    <?= $view->partial('composer', ['user' => $user]) ?>
  </div>
</div>

<nav class="tabbar" aria-label="<?= t('Main menu') ?>">
  <a href="<?= e(url('/feed')) ?>" aria-label="<?= t('Home') ?>" class="<?= $on('/feed') ? 'is-active' : '' ?>"><?= icon($on('/feed') ? 'home-fill' : 'home', '', 26) ?></a>
  <a href="<?= e(url('/explore')) ?>" aria-label="<?= t('Search') ?>" class="<?= $on('/explore') ? 'is-active' : '' ?>"><?= icon($on('/explore') ? 'search-fill' : 'search', '', 26) ?></a>
  <button data-open-composer type="button" aria-label="<?= t('New post') ?>" class="tabbar__post"><?= icon('plus', '', 24) ?></button>
  <a href="<?= e(url('/notifications')) ?>" aria-label="<?= t('Notifications') ?>" data-badge="notifications" class="tabbar__bell <?= $on('/notifications') ? 'is-active' : '' ?>"><?= icon($on('/notifications') ? 'bell-fill' : 'bell', '', 26) ?><span class="newsup" data-news hidden aria-hidden="true"><span class="newsup__faces"></span><?php foreach (['likes' => 'heart-fill', 'replies' => 'chat-fill', 'people' => 'user-fill', 'other' => 'bell-fill'] as $kind => $sign): ?><span data-news-kind="<?= $kind ?>"><?= icon($sign, '', 17) ?><b></b></span><?php endforeach; ?></span></a>
  <a href="<?= e(url('@' . $user['username'])) ?>" aria-label="<?= t('Profile') ?>" class="tabbar__profile <?= $on($selfPath) || $on('/settings') ? 'is-active' : '' ?>"><?= $view->partial('avatar', ['u' => $user, 'size' => 'xs']) ?></a>
</nav>

<div id="toasts" class="toasts" aria-live="polite" aria-atomic="false"></div>

<script src="/assets/js/app.js?v=83" defer></script>
<script src="/assets/js/ui.js?v=5" defer></script>
<?php if (\App\Models\E2E::enabledFor($user)): ?><script src="/assets/js/e2e.js?v=13" defer></script><?php endif; ?>
</body>
</html>
