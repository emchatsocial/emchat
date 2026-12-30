<?php /** Editing a post or comment in place. @var array $post */ ?>
<form class="post__edit" method="post" action="<?= e(url("/p/{$post['id']}/edit")) ?>" data-ajax="edit-post" hidden>
  <?= csrf_field() ?>
  <?php if (!empty($comment)): ?><input type="hidden" name="as" value="comment"><?php endif; ?>
  <textarea name="body" rows="3" maxlength="2000" data-autogrow><?= e($post['body']) ?></textarea>
  <div class="post__edit-bar">
    <select name="visibility" aria-label="<?= t('Visibility') ?>">
      <?php foreach (['public' => t('Public'), 'followers' => t('Followers only'), 'private' => t('Only me')] as $v => $lbl): ?>
        <option value="<?= $v ?>" <?= $post['visibility'] === $v ? 'selected' : '' ?> <?= $v === 'public' ? 'title="' . t('Visible to anyone who visits your profile, even people who don\'t follow you') . '"' : '' ?>><?= $lbl ?></option>
      <?php endforeach; ?>
    </select>
    <button class="btn btn--ghost btn--sm" type="button" data-cancel-edit><?= t('Cancel') ?></button>
    <button class="btn btn--primary btn--sm" type="submit"><?= t('Save') ?></button>
  </div>
</form>
