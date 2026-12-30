<?php
/** @var array $user */
?>
<form class="searchbar searchbar--aside" method="get" action="<?= e(url('/explore')) ?>" role="search">
  <span class="searchbar__ico" aria-hidden="true"><?= icon('search', '', 18) ?></span>
  <input type="search" name="q" placeholder="<?= t('Search people') ?>" aria-label="<?= t('Search people') ?>">
</form>

<footer class="aside__foot">
  <nav aria-label="<?= t('About EMChat') ?>">
    <a href="<?= e(url('/settings/contact')) ?>"><?= t('Contact') ?></a>
    <a href="<?= e(url('/about')) ?>"><?= t('About') ?></a>
    <a href="<?= e(url('/blog')) ?>"><?= t('Blog') ?></a>
    <a href="<?= e(url('/updates')) ?>"><?= t('Updates') ?></a>
    <a href="<?= e(url('/privacy')) ?>"><?= t('Privacy') ?></a>
    <a href="<?= e(url('/terms')) ?>"><?= t('Terms') ?></a>
    <a href="<?= e(url('/transparency')) ?>"><?= t('Transparency') ?></a>
    <a href="https://github.com/emchatsocial/emchat" rel="noopener" target="_blank"><?= t('Source code') ?></a>
  </nav>
  <p><?= t('&copy; {0} {1}. No ads, no ad trackers.', [date('Y'), e(config('app_name'))]) ?></p>
</footer>
