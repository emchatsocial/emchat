<?php /** @var array $posts  @var ?int $next  @var array $steps  what is left to set up: name => done */
$user = current_user();
$rows = [
    'photo'  => ['camera', t('Add a profile photo'), '/settings/profile'],
    'bio'    => ['pencil', t('Write a short bio'), '/settings/profile'],
    'people' => ['search', t('Find people you know'), '/explore'],
    'post'   => ['image', t('Share your first post'), null],
];
$done = count(array_filter($steps)); ?>
<div class="page-head page-head--home">
  <h1><?= t('Home') ?></h1>
  <a class="homechats" href="<?= e(url('/messages')) ?>" data-badge="messages" aria-label="<?= t('Messages') ?>"><?= icon('chat', '', 26) ?></a>
</div>

<?php if (!$posts): ?>
  <section class="homehero" data-home-hero>
    <h2><?= t('Welcome to EMChat') ?></h2>
    <p><?= t('Posts from the people you follow appear here, newest first.') ?></p>
  </section>
<?php endif; ?>

<?php if ($steps): ?>
  <section class="homecard start" aria-labelledby="start-title" data-start>
    <div class="start__head">
      <h2 id="start-title"><?= t('Set up your account') ?></h2>
      <span class="start__bar" aria-hidden="true"><i style="width:<?= (int) round($done / count($steps) * 100) ?>%" data-start-bar></i></span>
      <span class="start__count" data-start-count="<?= count($steps) ?>"><?= $done ?>/<?= count($steps) ?></span>
    </div>
    <div class="setlist">
      <?php foreach ($rows as $step => [$ic, $title, $href]): if ($steps[$step]) continue; $tag = $href ? 'a' : 'button'; ?>
        <<?= $tag ?> class="setrow" data-step="<?= $step ?>"<?= $href ? ' href="' . e(url($href)) . '"' : ' type="button" data-open-composer' ?>>
          <span class="setrow__ico"><?= icon($ic, '', 20) ?></span>
          <span class="setrow__text"><strong><?= $title ?></strong></span>
          <?= icon('chevron-right', 'setrow__go', 16) ?>
        </<?= $tag ?>>
      <?php endforeach; ?>
    </div>
  </section>
<?php endif; ?>

<div class="stream" data-stream>
  <?php foreach ($posts as $post): ?>
    <?= $view->partial('post', ['post' => $post, 'viewer' => $user]) ?>
  <?php endforeach; ?>
</div>

<?php if ($next): ?>
  <button class="btn btn--ghost btn--block load-more" data-load-more data-autoload data-next="<?= (int) $next ?>" data-url="<?= e(url('/feed')) ?>">
    <?= t('Load older posts') ?>
  </button>
<?php endif; ?>

<?php /* the end of the feed: hidden by ui.css while there are older posts to load */ ?>
<div class="feedend">
  <?php if ($posts): ?>
    <div class="feedend__note">
      <span class="feedend__ico"><?= icon('check', '', 17) ?></span>
      <strong><?= t('You\'re all caught up') ?></strong>
      <span><?= t('No more posts from the people you follow.') ?></span>
    </div>
  <?php endif; ?>
  <button class="btn btn--ghost btn--sm feedend__invite" type="button" data-copy="<?= e(url('@' . $user['username'])) ?>" data-share><?= icon('user-plus', '', 18) ?> <?= t('Invite friends') ?></button>
</div>
