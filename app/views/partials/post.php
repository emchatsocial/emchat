<?php
/** @var array $post  @var array|null $viewer */
$viewer = $viewer ?? current_user();
$isOwner = $viewer && (int) $viewer['id'] === (int) $post['user_id'];
$permalink = url("/p/{$post['id']}");
$author = ['username' => $post['username'], 'display_name' => $post['display_name'], 'avatar_path' => $post['avatar_path']];
$edited = !empty($post['edited_at']);
$hasMedia = !empty($post['media']);
$short = !$hasMedia && mb_strlen(trim($post['body'])) < 90;
?>
<article class="post<?= $hasMedia ? ' post--media' : ($short ? ' post--short' : '') ?>" id="post-<?= (int) $post['id'] ?>" data-post="<?= (int) $post['id'] ?>" data-owner="<?= $isOwner ? '1' : '0' ?>">
  <?php if (!empty($post['pinned'])): /* ui.css only shows it on a profile */ ?><span class="post__pin"><?= icon('pushpin', '', 14) ?> <?= t('Pinned') ?></span><?php endif; ?>
  <a class="post__avatar" href="<?= e(url('@' . $post['username'])) ?>" aria-label="<?= t('{0}\'s profile', [e($post['display_name'])]) ?>">
    <?= $view->partial('avatar', ['u' => $author, 'size' => 'md']) ?>
  </a>
  <div class="post__main">
    <header class="post__head">
      <span class="post__meta">
        <a class="post__author" href="<?= e(url('@' . $post['username'])) ?>"><?= e($post['display_name']) ?></a>
        <span class="post__sub">
          <span class="post__handle">@<?= e($post['username']) ?></span>
          <span class="post__sep">·</span>
          <a class="post__time" href="<?= e($permalink) ?>"><time datetime="<?= e(date('c', strtotime($post['created_at']))) ?>"><?= e(time_ago($post['created_at'])) ?></time></a>
          <?php if ($edited): ?><span class="post__edited" title="<?= t('Edited {0}', [e(nice_date('M j, Y g:i a', strtotime($post['edited_at'])))]) ?>"><?= t('· edited') ?></span><?php endif; ?>
          <?php if ($post['visibility'] !== 'public'): ?>
            <span class="post__vis" title="<?= $post['visibility'] === 'private' ? t('Only you can see this') : t('Followers only') ?>"><?= icon($post['visibility'] === 'private' ? 'lock' : 'users', '', 13) ?></span>
          <?php endif; ?>
        </span>
      </span>

      <?php if ($viewer): ?>
        <?= $view->partial('post-menu', ['post' => $post, 'isOwner' => $isOwner]) ?>
      <?php endif; ?>
    </header>

    <div class="post__body" data-post-body<?= trim($post['body']) === '' ? ' hidden' : '' ?>><?= $post['body_html'] ?></div>

    <?php if ($isOwner): ?>
      <?= $view->partial('post-edit', ['post' => $post]) ?>
    <?php endif; ?>

    <?php if ($hasMedia): ?>
      <?= $view->partial('post-media', ['post' => $post]) ?>
    <?php endif; ?>

    <footer class="post__actions">
      <?php if ($viewer): ?>
        <form method="post" action="<?= e(url("/x/like/{$post['id']}")) ?>" data-ajax="like" class="post__like <?= $post['liked_by_viewer'] ? 'is-liked' : '' ?>">
          <?= csrf_field() ?>
          <button class="post__action" aria-pressed="<?= $post['liked_by_viewer'] ? 'true' : 'false' ?>" aria-label="<?= t('Like') ?>">
            <span class="post__heart"><?= icon('heart', 'ic--o', 24) ?><?= icon('heart-fill', 'ic--f', 24) ?></span>
            <span class="cnt" data-like-count><?= (int) $post['like_count'] ?: '' ?></span>
          </button>
        </form>
      <?php else: ?>
        <a class="post__action" href="<?= e(url('/login')) ?>" aria-label="<?= t('Like') ?>"><?= icon('heart', '', 24) ?><span class="cnt"><?= (int) $post['like_count'] ?: '' ?></span></a>
      <?php endif; ?>
      <a class="post__action" href="<?= e($permalink) ?>/reply" aria-label="<?= t('Reply') ?>">
        <?= icon('comment', '', 24) ?><span class="cnt" data-replies><?= (int) $post['reply_count'] ?: '' ?></span>
      </a>
      <button class="post__action post__action--share" type="button" data-copy="<?= e($permalink) ?>" data-share aria-label="<?= t('Share') ?>"><?= icon('share', '', 24) ?></button>
    </footer>
  </div>
</article>
