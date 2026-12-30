<?php
/**
 * One comment under a post. 'answers' names the person a reply to a reply is meant for (see Post::discussion).
 * @var array $post  @var array|null $viewer
 */
$viewer = $viewer ?? current_user();
$isOwner = $viewer && (int) $viewer['id'] === (int) $post['user_id'];
$permalink = url("/p/{$post['id']}");
$author = ['username' => $post['username'], 'display_name' => $post['display_name'], 'avatar_path' => $post['avatar_path']];
$to = $post['answers'] ?? null;
if ($to !== null && stripos(ltrim($post['body']), '@' . $to) === 0) {
    $to = null; // already written in the text
}
$empty = trim($post['body']) === '';
?>
<article class="post cmt<?= !empty($focus) ? ' is-focus' : '' ?>" id="post-<?= (int) $post['id'] ?>" data-post="<?= (int) $post['id'] ?>" data-to="<?= (int) $post['reply_to_id'] ?>" data-name="<?= e($post['display_name']) ?>" data-owner="<?= $isOwner ? '1' : '0' ?>">
  <a class="cmt__avatar" href="<?= e(url('@' . $post['username'])) ?>" aria-label="<?= t('{0}\'s profile', [e($post['display_name'])]) ?>"><?= $view->partial('avatar', ['u' => $author, 'size' => 'sm']) ?></a>
  <div class="cmt__main">
    <header class="cmt__head">
      <a class="cmt__name" href="<?= e(url('@' . $post['username'])) ?>"><?= e($post['display_name']) ?></a>
      <span class="cmt__handle">@<?= e($post['username']) ?></span>
      <a class="cmt__time" href="<?= e($permalink) ?>"><time datetime="<?= e(date('c', strtotime($post['created_at']))) ?>"><?= e(time_ago($post['created_at'])) ?></time></a>
      <?php if (!empty($post['edited_at'])): ?><span class="cmt__time" title="<?= t('Edited {0}', [e(nice_date('M j, Y g:i a', strtotime($post['edited_at'])))]) ?>"><?= t('· edited') ?></span><?php endif; ?>
      <?php if ($post['visibility'] !== 'public'): ?>
        <span class="cmt__time" title="<?= $post['visibility'] === 'private' ? t('Only you can see this') : t('Followers only') ?>"><?= icon($post['visibility'] === 'private' ? 'lock' : 'users', '', 13) ?></span>
      <?php endif; ?>
    </header>

    <div class="post__body" data-post-body<?= $empty && $to === null ? ' hidden' : '' ?>><?php if ($to !== null): ?><a href="<?= e(url('@' . $to)) ?>">@<?= e($to) ?></a> <?php endif; ?><?= $post['body_html'] ?></div>
    <?php if ($isOwner): ?><?= $view->partial('post-edit', ['post' => $post, 'comment' => true]) ?><?php endif; ?>
    <?php if (!empty($post['media'])): ?><?= $view->partial('post-media', ['post' => $post]) ?><?php endif; ?>

    <footer class="cmt__actions">
      <?php if ($viewer): ?>
        <button class="cmt__reply" type="button" data-answer><?= t('Reply') ?></button>
        <?= $view->partial('post-menu', ['post' => $post, 'isOwner' => $isOwner, 'comment' => true]) ?>
      <?php else: ?>
        <a class="cmt__reply" href="<?= e(url('/login')) ?>"><?= t('Reply') ?></a>
      <?php endif; ?>
    </footer>
  </div>

  <?php if ($viewer): ?>
    <form method="post" action="<?= e(url("/x/like/{$post['id']}")) ?>" data-ajax="like" class="post__like cmt__like <?= $post['liked_by_viewer'] ? 'is-liked' : '' ?>">
      <?= csrf_field() ?>
      <button class="post__action" aria-pressed="<?= $post['liked_by_viewer'] ? 'true' : 'false' ?>" aria-label="<?= t('Like') ?>">
        <span class="post__heart"><?= icon('heart', 'ic--o', 18) ?><?= icon('heart-fill', 'ic--f', 18) ?></span>
        <span class="cnt" data-like-count><?= (int) $post['like_count'] ?: '' ?></span>
      </button>
    </form>
  <?php else: ?>
    <span class="cmt__like"><a class="post__action" href="<?= e(url('/login')) ?>" aria-label="<?= t('Like') ?>"><?= icon('heart', '', 18) ?><span class="cnt"><?= (int) $post['like_count'] ?: '' ?></span></a></span>
  <?php endif; ?>
</article>
