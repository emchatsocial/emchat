<?php /** @var string $query  @var array $people  @var array $featured */
$user = current_user(); ?>
<div class="<?= $user ? '' : 'wrap app pub ' ?>explore">
  <div class="page-head page-head--search">
    <h1><?= $user ? t('Search') : t('Find people') ?></h1>
  </div>

  <form class="searchbar searchbar--big" method="get" action="<?= e(url('/explore')) ?>" role="search">
    <span class="searchbar__ico" aria-hidden="true"><?= icon('search', '', 20) ?></span>
    <input type="search" name="q" value="<?= e($query) ?>" placeholder="<?= t('Search by name or @handle') ?>" aria-label="<?= t('Search people') ?>" autocomplete="off">
    <button class="btn btn--primary btn--sm"><?= t('Search') ?></button>
  </form>

  <section class="explore__section">
    <?php if ($query === ''): ?>
      <?php if (!$featured): ?>
        <div class="empty">
          <div class="empty__icon"><?= icon('search', '', 30) ?></div>
          <h2><?= t('Find someone') ?></h2>
          <p><?= t('Search by name or @handle to see their profile and follow them.') ?></p>
        </div>
      <?php endif; ?>
    <?php elseif (!$people): ?>
      <div class="empty">
        <div class="empty__icon"><?= icon('search', '', 30) ?></div>
        <h2><?= t('No results for “{0}”', [e($query)]) ?></h2>
        <p><?= t('Check the spelling, or try their @handle.') ?></p>
      </div>
    <?php else: ?>
      <div class="urow-list">
        <?php foreach ($people as $person): ?>
          <?= $view->partial('user_row', [
              'u'      => \App\Models\User::withStats($person, $user ? (int) $user['id'] : null),
              'viewer' => $user,
          ]) ?>
        <?php endforeach; ?>
      </div>
    <?php endif; ?>
  </section>

  <?php if (!empty($featured)): ?>
    <section class="explore__section">
      <h2 class="explore__label"><?= t('Latest from EMChat Media') ?></h2>
      <div class="stream">
        <?php foreach ($featured as $post): ?>
          <?= $view->partial('post', ['post' => $post, 'viewer' => null]) ?>
        <?php endforeach; ?>
      </div>
    </section>
  <?php endif; ?>

  <?php if (!$user): ?>
    <div class="cta-band cta-band--inset">
      <h2><?= t('Like what you see?') ?></h2>
      <a class="btn btn--primary btn--lg" href="<?= e(url('/login')) ?>"><?= t('Join EMChat Media') ?></a>
    </div>
  <?php endif; ?>
</div>
