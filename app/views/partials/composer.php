<?php
/** @var array $user  @var int|null $replyTo  @var string $placeholder */
$replyTo = $replyTo ?? null;
$placeholder = $placeholder ?? t('What\'s on your mind?');
?>
<form class="composer" method="post" action="<?= e(url('/posts')) ?>" enctype="multipart/form-data" data-ajax="compose">
  <?= csrf_field() ?>
  <?php if ($replyTo): ?><input type="hidden" name="reply_to" value="<?= (int) $replyTo ?>"><?php endif; ?>
  <?= $view->partial('avatar', ['u' => $user, 'size' => 'md']) ?>
  <div class="composer__fields">
    <label class="composer__label">
      <span class="sr-only"><?= $replyTo ? t('Write a reply') : t('Write a post') ?></span>
      <textarea name="body" rows="1" maxlength="2000" placeholder="<?= e($placeholder) ?>" data-autogrow></textarea>
    </label>
    <div class="composer__previews" data-previews hidden></div>
    <div class="composer__bar">
      <label class="btn btn--icon" title="<?= t('Add photos') ?>" aria-label="<?= t('Add photos') ?>">
        <?= icon('image', '', 22) ?><input type="file" name="images[]" accept="image/*" multiple hidden data-image-input>
      </label>
      <select name="visibility" class="composer__vis" aria-label="<?= t('Who can see this') ?>">
        <option value="public" title="<?= t('Visible to anyone who visits your profile, even people who don\'t follow you') ?>"><?= t('Public') ?></option>
        <option value="followers"><?= t('Followers') ?></option>
        <option value="private"><?= t('Only me') ?></option>
      </select>
      <span class="composer__count" data-count>2000</span>
      <button class="btn btn--primary" type="submit"><?= $replyTo ? t('Reply') : t('Post') ?></button>
    </div>
  </div>
</form>
