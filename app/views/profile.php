<?php /** @var array $profile  @var array $posts  @var string $tab  @var bool $can_view  @var ?array $viewer */ ?>
<div class="<?= $viewer ? '' : 'wrap app pub ' ?>profile-page">
  <?= $view->partial('profile_card', ['profile' => $profile, 'viewer' => $viewer, 'variant' => 'full']) ?>

  <?php if ($viewer && !empty($profile['is_self'])): ?>
    <div class="profile-tools">
      <a class="headbtn" href="<?= e(url('/settings')) ?>" aria-label="<?= t('Settings') ?>"><?= icon('settings', '', 22) ?></a>
    </div>
  <?php elseif ($viewer): ?>
    <details class="profile-more">
      <summary class="headbtn" aria-label="<?= t('More options') ?>"><?= icon('more', '', 22) ?></summary>
      <div class="menu">
        <button class="menu__item" type="button" data-copy="<?= e(url('@' . $profile['username'])) ?>"><?= icon('link') ?> <?= t('Copy profile link') ?></button>
        <?php if (empty($profile['blocked'])): ?>
          <form method="post" action="<?= e(url('/x/mute/' . $profile['username'])) ?>" data-ajax="quiet"><?= csrf_field() ?><button class="menu__item" type="submit"><?= icon('bell-off') ?> <?= t('Mute @{0}', [e($profile['username'])]) ?></button></form>
          <form method="post" action="<?= e(url('/x/report/' . $profile['username'])) ?>" data-ajax="report" data-report-label="account"><?= csrf_field() ?><button class="menu__item menu__item--danger" type="submit"><?= icon('flag') ?> <?= t('Report @{0}', [e($profile['username'])]) ?></button></form>
          <form method="post" action="<?= e(url('/x/block/' . $profile['username'])) ?>" data-group-action data-confirm="<?= t('Block @{0}? They won\'t be able to message or find you.', [e($profile['username'])]) ?>"><?= csrf_field() ?><button class="menu__item menu__item--danger" type="submit"><?= icon('ban') ?> <?= t('Block @{0}', [e($profile['username'])]) ?></button></form>
        <?php else: ?>
          <form method="post" action="<?= e(url('/x/unblock/' . $profile['username'])) ?>" data-group-action><?= csrf_field() ?><button class="menu__item" type="submit"><?= icon('check') ?> <?= t('Unblock @{0}', [e($profile['username'])]) ?></button></form>
        <?php endif; ?>
      </div>
    </details>
  <?php endif; ?>

  <?php if (!$can_view && !$posts && $tab === 'posts'): ?>
    <div class="empty empty--locked">
      <div class="empty__icon"><?= icon('lock', '', 30) ?></div>
      <h2><?= t('This account is private') ?></h2>
      <p><?= t('Follow @{0} to see their posts.', [e($profile['username'])]) ?></p>
    </div>
  <?php else: ?>
    <?php if (!$can_view): ?>
      <p class="profile-page__note"><?= icon('lock', '', 14) ?> <?= t('This account is private, so you\'re only seeing public posts.') ?></p>
    <?php endif; ?>
    <nav class="tabs" aria-label="<?= t('Profile sections') ?>">
      <a class="tab <?= $tab === 'posts' ? 'is-active' : '' ?>" href="<?= e(url('@' . $profile['username'])) ?>"><?= t('Posts') ?></a>
      <a class="tab <?= $tab === 'media' ? 'is-active' : '' ?>" href="<?= e(url('@' . $profile['username'] . '?tab=media')) ?>"><?= t('Photos') ?></a>
      <a class="tab <?= $tab === 'replies' ? 'is-active' : '' ?>" href="<?= e(url('@' . $profile['username'] . '?tab=replies')) ?>"><?= t('Replies') ?></a>
    </nav>

    <?php if (!$posts): ?>
      <div class="empty">
        <div class="empty__icon"><?= icon($tab === 'media' ? 'image' : 'pencil', '', 28) ?></div>
        <h2><?= $tab === 'media' ? t('No photos yet') : ($tab === 'replies' ? t('No replies yet') : t('No posts yet')) ?></h2>
      </div>
    <?php elseif ($tab === 'media'): ?>
      <div class="photogrid">
        <?php foreach ($posts as $post): $cover = $post['media'][0]; ?>
          <a class="photogrid__item" href="<?= e(url('/p/' . (int) $post['id'])) ?>" aria-label="<?= t('Open post') ?>">
            <img src="<?= e(media_url($cover['path'])) ?>" alt="<?= e($cover['alt']) ?>" loading="lazy">
            <?php if (count($post['media']) > 1): ?><span class="photogrid__multi"><?= icon('layers', '', 18) ?></span><?php endif; ?>
            <span class="photogrid__stats">
              <span><?= icon('heart-fill', '', 18) ?> <?= (int) $post['like_count'] ?></span>
              <span><?= icon('chat-fill', '', 18) ?> <?= (int) $post['reply_count'] ?></span>
            </span>
          </a>
        <?php endforeach; ?>
      </div>
    <?php else: ?>
      <div class="stream">
        <?php foreach ($posts as $post): ?>
          <?= $view->partial('post', ['post' => $post, 'viewer' => $viewer]) ?>
        <?php endforeach; ?>
      </div>
    <?php endif; ?>
  <?php endif; ?>
</div>
