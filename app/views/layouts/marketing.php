<?php
/** @var string $content  @var array $meta */
$user = current_user();
/* /privacy/cookies is /privacy, opened at "cookies": search engines only know the whole page. */
[, $page, $part] = preg_match('~^/(about|privacy|terms|transparency|download)(?:/([a-z-]+))?$~', \App\Request::path(), $at) ? $at + ['', '', ''] : ['', '', ''];
if ($part !== '') {
    $meta['canonical'] = url('/' . $page);
}
?><!doctype html>
<html lang="<?= e(\App\Lang::current()) ?>" data-theme="dark">
<head><?= $view->renderPartial('partials/head', ['meta' => $meta ?? []]) ?></head>
<body class="marketing">
<a class="skip-link" href="#main"><?= t('Skip to content') ?></a>
<header class="site-header">
  <div class="wrap site-header__inner">
    <?php if (\App\Request::path() === '/'): ?>
      <a class="site-header__brand" href="<?= e(url('/')) ?>"><?= $view->renderPartial('partials/logo', ['class' => 'elogo--header']) ?></a>
    <?php else: ?>
      <a class="site-header__brand brand-wordmark" href="<?= e(url('/')) ?>">EMChat<span class="brand-wordmark__soft"> Media</span></a>
    <?php endif; ?>
    <nav class="site-header__nav">
      <a href="<?= e(url('/download')) ?>"><?= t('Download') ?></a>
      <a href="<?= e(url('/explore')) ?>"><?= t('Explore') ?></a>
      <a href="<?= e(url('/about')) ?>"><?= t('About') ?></a>
      <a href="<?= e(url('/blog')) ?>"><?= t('Blog') ?></a>
      <a href="<?= e(url('/updates')) ?>"><?= t('Updates') ?></a>
      <a href="<?= e(url('/privacy')) ?>"><?= t('Privacy') ?></a>
      <?php if ($user): ?>
        <a class="btn btn--primary" href="<?= e(url('/feed')) ?>"><?= t('Open EMChat') ?></a>
      <?php else: ?>
        <a class="btn btn--primary" href="<?= e(url('/login')) ?>"><?= t('Log in') ?><span class="site-header__more"><?= t('or sign up') ?></span></a>
      <?php endif; ?>
      <details class="site-menu">
        <summary aria-label="<?= t('Menu') ?>"><svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true"><path d="M4 7h16M4 12h16M4 17h16"/></svg></summary>
        <div class="site-menu__panel">
          <a href="<?= e(url('/download')) ?>"><?= t('Download') ?></a>
      <a href="<?= e(url('/explore')) ?>"><?= t('Explore') ?></a>
          <a href="<?= e(url('/about')) ?>"><?= t('About') ?></a>
          <a href="<?= e(url('/blog')) ?>"><?= t('Blog') ?></a>
          <a href="<?= e(url('/updates')) ?>"><?= t('Updates') ?></a>
          <a href="<?= e(url('/privacy')) ?>"><?= t('Privacy') ?></a>
        </div>
      </details>
    </nav>
  </div>
</header>
<main id="main" tabindex="-1"<?= $page !== '' ? ' data-page="/' . e($page) . '" data-part="' . e($part) . '"' : '' ?><?= !empty($meta['english']) ? ' lang="en"' : '' ?>>
  <div class="wrap"><?= $view->renderPartial('partials/flash') ?></div>
  <?php if (!empty($meta['english']) && \App\Lang::current() !== 'en'): ?><div class="wrap"><p class="langnote"><?= t('This page is only available in English.') ?></p></div><?php endif; ?>
  <?= $content ?>
</main>
<footer class="site-footer">
  <div class="wrap site-footer__inner">
    <div class="site-footer__brand">
      <strong><?= e(config('app_name')) ?></strong>
      <p><?= e(config('app_tagline')) ?></p>
    </div>
    <nav>
      <span class="site-footer__label"><?= t('Product') ?></span>
      <a href="<?= e(url('/download')) ?>"><?= t('Download') ?></a>
      <a href="<?= e(url('/explore')) ?>"><?= t('Explore') ?></a>
      <a href="<?= e(url('/about')) ?>"><?= t('About') ?></a>
      <a href="<?= e(url('/blog')) ?>"><?= t('Blog') ?></a>
      <a href="<?= e(url('/updates')) ?>"><?= t('Updates') ?></a>
      <a href="<?= e(url('/login')) ?>"><?= t('Log in') ?></a>
    </nav>
    <nav>
      <span class="site-footer__label"><?= t('Legal') ?></span>
      <a href="<?= e(url('/privacy')) ?>"><?= t('Privacy Policy') ?></a>
      <a href="<?= e(url('/terms')) ?>"><?= t('Terms') ?></a>
      <a href="<?= e(url('/transparency')) ?>"><?= t('Transparency') ?></a>
      <a href="<?= e(url('/privacy/cookies')) ?>" data-cookie-settings><?= t('Cookie settings') ?></a>
      <a href="https://github.com/emchatsocial/emchat" rel="noopener" target="_blank"><?= t('Source code') ?></a>
    </nav>
    <nav>
      <span class="site-footer__label"><?= t('Contact') ?></span>
      <a href="mailto:egzon@emchat.social">egzon@emchat.social</a>
    </nav>
    <?= $view->partial('languages', ['class' => 'langs--footer']) ?>
    <p class="site-footer__legal"><?= t('&copy; {0} {1} &middot; Made independently in North Macedonia', [date('Y'), e(config('app_name'))]) ?></p>
  </div>
</footer>
<div id="toasts" class="toasts" aria-live="polite"></div>
<script src="/assets/js/app.js?v=83" defer></script>
<script src="/assets/js/ui.js?v=5" defer></script>
</body>
</html>
