<?php /** @var array $user  @var string $section */
$themes = ['dark' => t('Dark'), 'light' => t('Light'), 'system' => t('Same as device')];
$sizes = ['s' => t('Small'), 'm' => t('Default'), 'l' => t('Large')];
?>
<?= $view->partial('settings_open', ['section' => $section, 'title' => t('Appearance')]) ?>

<h2 class="setnav__title" id="theme-label"><?= t('Theme') ?></h2>
<div class="themes" role="radiogroup" aria-labelledby="theme-label">
  <?php foreach ($themes as $key => $label): ?>
    <label class="themepick">
      <input type="radio" name="theme" value="<?= e($key) ?>" data-pref="emc-theme">
      <span class="themepick__art themepick__art--<?= e($key) ?>" aria-hidden="true"><i></i><i></i><i></i></span>
      <span class="themepick__label"><?= e($label) ?></span>
    </label>
  <?php endforeach; ?>
</div>

<h2 class="setnav__title" id="size-label"><?= t('Text size') ?></h2>
<div class="segmented" role="radiogroup" aria-labelledby="size-label">
  <?php foreach ($sizes as $key => $label): ?>
    <label><input type="radio" name="size" value="<?= e($key) ?>" data-pref="emc-size"><span><?= e($label) ?></span></label>
  <?php endforeach; ?>
</div>

<div class="setlist setpreview" aria-hidden="true">
  <?= $view->partial('avatar', ['u' => $user, 'size' => 'md']) ?>
  <div>
    <strong><?= e($user['display_name']) ?></strong>
    <p class="post__body"><?= t('This is how posts and messages will look.') ?></p>
  </div>
</div>
<h2 class="setnav__title"><?= t('Language') ?></h2>
<?= $view->partial('languages', ['class' => 'langs--set', 'device' => true]) ?>
<p class="setnote"><?= t('Saved on this device only.') ?></p>
<noscript><p class="setnote"><?= t('Changing the theme needs JavaScript.') ?></p></noscript>
</section></div>
