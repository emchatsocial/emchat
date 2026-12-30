<?php
/** The ··· menu of a post or comment. @var array $post  @var bool $isOwner */
$permalink = url("/p/{$post['id']}");
$followStatus = $post['author_follow_status'] ?? null;
$comment = $comment ?? false;
?>
<details class="post__menu">
  <summary aria-label="<?= t('Post options') ?>"><?= icon('more', '', 20) ?></summary>
  <div class="menu">
    <?php if ($isOwner): ?>
      <button class="menu__item" type="button" data-edit-post><?= icon('pencil') ?> <?= $comment ? t('Edit') : t('Edit post') ?></button>
      <button class="menu__item" type="button" data-copy="<?= e($permalink) ?>"><?= icon('link') ?> <?= t('Copy link') ?></button>
      <?php if ($post['reply_to_id'] === null): $pinned = !empty($post['pinned']); ?>
        <form method="post" action="<?= e(url("/p/{$post['id']}/" . ($pinned ? 'unpin' : 'pin'))) ?>" data-ajax="pin">
          <?= csrf_field() ?><button class="menu__item" type="submit"><?= icon('pushpin') ?> <span><?= $pinned ? t('Unpin from profile') : t('Pin to profile') ?></span></button>
        </form>
      <?php endif; ?>
      <form method="post" action="<?= e(url("/p/{$post['id']}/delete")) ?>" data-ajax="delete">
        <?= csrf_field() ?>
        <button class="menu__item menu__item--danger" type="submit"><?= icon('trash') ?> <?= $comment ? t('Delete') : t('Delete post') ?></button>
      </form>
    <?php else: ?>
      <button class="menu__item" type="button" data-copy="<?= e($permalink) ?>"><?= icon('link') ?> <?= t('Copy link') ?></button>
      <?php if ($followStatus === 'accepted'): ?>
        <form method="post" action="<?= e(url('/x/unfollow/' . $post['username'])) ?>" data-ajax="follow">
          <?= csrf_field() ?><button class="menu__item" type="submit"><?= icon('user-minus') ?> <?= t('Unfollow @{0}', [e($post['username'])]) ?></button>
        </form>
      <?php else: ?>
        <form method="post" action="<?= e(url('/x/follow/' . $post['username'])) ?>" data-ajax="follow">
          <?= csrf_field() ?><button class="menu__item" type="submit"><?= icon('user-plus') ?> <?= t('Follow @{0}', [e($post['username'])]) ?></button>
        </form>
      <?php endif; ?>
      <form method="post" action="<?= e(url('/x/mute/' . $post['username'])) ?>" data-ajax="quiet">
        <?= csrf_field() ?><button class="menu__item" type="submit"><?= icon('bell-off') ?> <?= t('Mute @{0}', [e($post['username'])]) ?></button>
      </form>
      <form method="post" action="<?= e(url('/x/block/' . $post['username'])) ?>" data-ajax="quiet" data-confirm="<?= t('Block @{0}?', [e($post['username'])]) ?>">
        <?= csrf_field() ?><button class="menu__item" type="submit"><?= icon('ban') ?> <?= t('Block @{0}', [e($post['username'])]) ?></button>
      </form>
      <form method="post" action="<?= e(url("/p/{$post['id']}/report")) ?>" data-ajax="report" data-report<?= $comment ? ' data-report-label="comment"' : '' ?>>
        <?= csrf_field() ?><input type="hidden" name="reason" value="other">
        <button class="menu__item menu__item--danger" type="submit"><?= icon('flag') ?> <?= $comment ? t('Report') : t('Report post') ?></button>
      </form>
    <?php endif; ?>
  </div>
</details>
