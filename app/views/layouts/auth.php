<?php
/** Sign-in, "check your email" and the first steps: one night sky, words on the left, the form on the right.
 *  Styles: "Sign-in" near the end of assets/css/app.css. The sky itself: assets/js/home.js.
 *  @var string $content  @var array $meta */
?><!doctype html>
<html lang="<?= e(\App\Lang::current()) ?>" data-theme="dark">
<head><?= $view->renderPartial('partials/head', ['meta' => $meta ?? []]) ?>
<script nonce="<?= e(csp_nonce()) ?>">document.documentElement.dataset.theme='dark';/* it is always night here */</script></head>
<body class="auth">
<div class="auth__page" data-home>
  <canvas class="px-sky" data-sky="alive" aria-hidden="true"></canvas>
  <header class="auth__top">
    <a class="auth__logo" href="<?= e(url('/')) ?>"><?= $view->renderPartial('partials/logo', ['class' => 'elogo--header']) ?></a>
    <?= $view->partial('languages', ['class' => 'langs--auth']) ?>
  </header>
  <div class="auth__grid">
    <section class="auth__side">
      <div class="px-moon" aria-hidden="true"><img src="/assets/img/home-moon.webp" alt="" width="480" height="480"></div>
      <h2 class="auth__pitch"><?= t('The social media network built for&nbsp;privacy.') ?></h2>
      <p class="auth__pitchsub"><?= t('An independent social network for sharing posts, photos and private messages with the people you&nbsp;choose.') ?></p>
      <ul class="auth__facts">
        <li><?= icon('lock', '', 21) ?> <?= t('End-to-end encrypted messages and groups') ?></li>
        <li><?= icon('ban', '', 21) ?> <?= t('Free to use, without advertising') ?></li>
        <li><?= icon('globe', '', 21) ?> <?= t('Built in North Macedonia') ?></li>
      </ul>
    </section>
    <main id="main" class="auth__main">
      <div class="auth__card">
        <?= $view->renderPartial('partials/flash') ?>
        <?= $content ?>
      </div>
      <?php if (!current_user()): ?><p class="auth__legal">
        <?= t('By continuing you agree to our {0}Terms</a> and {1}Privacy&nbsp;Policy</a>.', ['<a href="' . e(url('/terms')) . '">', '<a href="' . e(url('/privacy')) . '">']) ?>
      </p><?php endif; ?>
    </main>
  </div>
  <?= $view->renderPartial('partials/strip') ?>
</div>
<div id="toasts" class="toasts" aria-live="polite"></div>
<script src="/assets/js/app.js?v=79" defer></script>
<script src="/assets/js/home.js?v=12" defer></script>
<?php if (\App\Models\E2E::enabledFor(current_user())): /* the PIN step */ ?><script src="/assets/js/e2e.js?v=11" defer></script><?php endif; ?>

</body>
</html>
