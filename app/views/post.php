<?php
/**
 * A post and the whole discussion below it. Replies to a comment sit in one list under it, however deep they were written.
 * @var array $post  @var array<int,array> $comments  @var int $focus  @var ?array $viewer
 */
$few = 3; // a comment shows this many replies at once; with more, the first two and a button for the rest
?>
<div class="<?= $viewer ? '' : 'wrap app pub ' ?>thread">
  <div class="page-head">
    <a class="back" href="<?= e($viewer ? url('/feed') : url('/explore')) ?>"><?= icon('arrow-left','',18) ?> <?= t('Back') ?></a>
    <h1><?= t('Post##title') ?></h1>
  </div>

  <?php if ($post['reply_to_id']): ?><p class="talk__note"><?= t('This is a reply to a post that isn\'t available.') ?></p><?php endif; ?>
  <?= $view->partial('post', ['post' => $post, 'viewer' => $viewer]) ?>

  <section class="talk" data-talk>
    <div class="talk__head">
      <h2><?= t('Comments') ?></h2>
      <?php if ($post['like_count']): ?><a href="<?= e(url("/p/{$post['id']}/likes")) ?>"><?= (int) $post['like_count'] === 1 ? t('<strong>1</strong> like') : t('<strong>{0}</strong> likes', [(int) $post['like_count']]) ?></a><?php endif; ?>
    </div>

    <?php if ($viewer): ?>
      <?= $view->partial('comment-box', ['user' => $viewer, 'postId' => (int) $post['id']]) ?>
    <?php else: ?>
      <p class="talk__note"><?= t('{0}Log in</a> to reply.', ['<a href="' . e(url('/login')) . '">']) ?></p>
    <?php endif; ?>

    <div data-talk-list>
      <?php foreach ($comments as $c):
          $replies = $c['under'];
          $rest = count($replies) > $few ? array_splice($replies, 2) : [];
          $one = fn (array $p) => $view->partial('comment', ['post' => $p, 'viewer' => $viewer, 'focus' => (int) $p['id'] === $focus]);
          $open = (int) $c['id'] === $focus || in_array($focus, array_map('intval', array_column($rest, 'id')), true);
      ?>
        <div class="talk__item">
          <?= $one($c) ?>
          <div class="talk__replies">
            <?php foreach ($replies as $r): ?><?= $one($r) ?><?php endforeach; ?>
            <?php if ($rest): ?>
              <details class="talk__rest"<?= $open ? ' open' : '' ?>>
                <summary><?= t('View more replies ({0})', [count($rest)]) ?></summary>
                <?php foreach ($rest as $r): ?><?= $one($r) ?><?php endforeach; ?>
              </details>
            <?php endif; ?>
          </div>
        </div>
      <?php endforeach; ?>
    </div>
    <p class="talk__note" data-talk-empty<?= $comments ? ' hidden' : '' ?>><?= t('No comments yet.') ?></p>
  </section>
</div>
