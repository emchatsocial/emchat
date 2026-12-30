<?php
/** The one box for comments. app.js moves it below the comment that is being answered. @var array $user  @var int $postId */
?>
<form class="composer cbox" id="reply" method="post" action="<?= e(url('/posts')) ?>" enctype="multipart/form-data" data-ajax="compose" data-cbox="<?= (int) $postId ?>">
  <?= csrf_field() ?>
  <input type="hidden" name="reply_to" value="<?= (int) $postId ?>">
  <?= $view->partial('avatar', ['u' => $user, 'size' => 'sm']) ?>
  <div class="cbox__main">
    <p class="cbox__to" data-cbox-to hidden><span></span><button type="button" data-cbox-close aria-label="<?= t('Cancel') ?>"><?= icon('x', '', 15) ?></button></p>
    <div class="cbox__field">
      <textarea name="body" rows="1" maxlength="2000" placeholder="<?= t('Add a comment') ?>" aria-label="<?= t('Add a comment') ?>" data-autogrow></textarea>
      <label class="cbox__btn" title="<?= t('Add photos') ?>" aria-label="<?= t('Add photos') ?>"><?= icon('image', '', 20) ?><input type="file" name="images[]" accept="image/*" multiple hidden data-image-input></label>
      <button class="cbox__btn cbox__send" type="submit" aria-label="<?= t('Post comment') ?>"><?= icon('arrow-up', '', 18) ?></button>
    </div>
    <div class="composer__previews" data-previews hidden></div>
    <div class="cbox__more">
      <select name="visibility" class="composer__vis" aria-label="<?= t('Who can see this') ?>">
        <option value="public" title="<?= t('Visible to anyone who visits your profile, even people who don\'t follow you') ?>"><?= t('Public') ?></option>
        <option value="followers"><?= t('Followers') ?></option>
        <option value="private"><?= t('Only me') ?></option>
      </select>
      <span class="composer__count" data-count>2000</span>
    </div>
  </div>
</form>
