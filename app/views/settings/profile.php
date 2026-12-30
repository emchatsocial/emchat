<?php /** @var array $user  @var string $section */ ?>
<?= $view->partial('settings_open', ['section' => $section, 'title' => t('Edit profile')]) ?>

<div class="settings-avatar">
  <span class="avatar avatar--xl settings-avatar__preview <?= $user['avatar_path'] ? 'has-img' : '' ?>"
        <?= $user['avatar_path'] ? 'style="background-image:url(' . e(media_url($user['avatar_path'])) . ')"' : '' ?>>
    <?= $user['avatar_path'] ? '' : e(initials($user['display_name'] ?: $user['username'])) ?>
  </span>
  <div class="settings-avatar__btns">
    <label class="btn btn--ghost btn--sm"><?= icon('camera', '', 17) ?> <?= t('Change photo') ?><input type="file" name="avatar" accept="image/*" form="profile-form" hidden></label>
    <?php if ($user['avatar_path']): ?>
      <form method="post" action="<?= e(url('/settings/profile/avatar/remove')) ?>" data-ajax="remove-avatar" data-confirm="<?= t('Remove your profile photo?') ?>">
        <?= csrf_field() ?>
        <button class="btn btn--ghost btn--danger btn--sm" type="submit"><?= t('Remove') ?></button>
      </form>
    <?php endif; ?>
  </div>
</div>

<form id="profile-form" class="form form--settings" method="post" action="<?= e(url('/settings/profile')) ?>" enctype="multipart/form-data" data-ajax="settings">
  <?= csrf_field() ?>

  <label class="field">
    <span class="field__label"><?= t('Name') ?></span>
    <input type="text" name="display_name" maxlength="60" value="<?= e($user['display_name']) ?>">
  </label>
  <label class="field">
    <span class="field__label"><?= t('Handle') ?></span>
    <span class="field__prefix"><span>@</span>
      <input type="text" name="username" maxlength="30" pattern="[A-Za-z0-9_]{3,30}" value="<?= e($user['username']) ?>">
    </span>
  </label>
  <label class="field">
    <span class="field__label"><?= t('Bio') ?></span>
    <textarea name="bio" rows="3" maxlength="280" data-autogrow><?= e($user['bio']) ?></textarea>
    <span class="field__hint"><?= t('Mentions like @name and #tags become links.') ?></span>
  </label>
  <div class="field-row">
    <label class="field">
      <span class="field__label"><?= t('Location') ?></span>
      <input type="text" name="location" maxlength="80" value="<?= e($user['location']) ?>">
    </label>
    <label class="field">
      <span class="field__label"><?= t('Website') ?></span>
      <input type="text" name="website" maxlength="190" value="<?= e($user['website']) ?>" placeholder="example.com">
    </label>
  </div>

  <button class="btn btn--primary btn--lg" type="submit"><?= t('Save changes') ?></button>
</form>
</section></div>
