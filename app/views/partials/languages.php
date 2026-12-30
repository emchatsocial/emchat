<?php
/** Language switch. @var string|null $class  @var bool|null $device also offer "same as device" */
$now = \App\Lang::current();
$auto = !empty($device) && !\App\Lang::isChosen();
?>
<form class="langs <?= e($class ?? '') ?>" method="post" action="<?= e(url('/language')) ?>" aria-label="<?= t('Language') ?>">
  <?= csrf_field() ?>
  <input type="hidden" name="back" value="<?= e(safe_path($_SERVER['REQUEST_URI'] ?? '/', '/')) ?>">
  <?php if (!empty($device)): ?>
    <button type="submit" name="lang" value="auto"<?= $auto ? ' aria-current="true"' : '' ?>><?= t('Same as device') ?></button>
  <?php endif; ?>
  <?php foreach (\App\Lang::NAMES as $code => $name): ?>
    <button type="submit" name="lang" value="<?= e($code) ?>" lang="<?= e($code) ?>"<?= $code === $now && !$auto ? ' aria-current="true"' : '' ?>><?= e($name) ?></button>
  <?php endforeach; ?>
</form>