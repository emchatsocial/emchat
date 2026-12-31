<?php
/** @var array $user  @var string $section
 *  @var list<array{id:string,phone:bool,here:bool,name:string,last:string,login:string}> $devices  this one first */
$others = array_values(array_filter($devices, static fn ($d) => !$d['here']));
$row = static function (array $d): void { ?>
  <div class="setrow setrow--device">
    <span class="setrow__ico"><?= icon($d['phone'] ? 'phone' : 'laptop', '', 20) ?></span>
    <span class="setrow__text"><strong><?= e($d['name']) ?></strong><small><span><?= e($d['last']) ?></span><?php if ($d['login'] !== ''): ?><span><?= e($d['login']) ?></span><?php endif; ?></small></span>
    <?php if (!$d['here']): ?>
      <form method="post" action="<?= e(url('/settings/devices/' . $d['id'] . '/logout')) ?>"><?= csrf_field() ?><button class="btn btn--ghost btn--sm" type="submit" aria-label="<?= t('Log out') ?>: <?= e($d['name']) ?>"><?= t('Log out') ?></button></form>
    <?php endif; ?>
  </div>
<?php };
?>
<?= $view->partial('settings_open', ['section' => $section, 'title' => t('Devices')]) ?>

<p class="setnote setnote--lead"><?= t('These browsers and phones are logged in to your account. Log out any that you no longer use or don\'t recognise.') ?></p>

<?php foreach ($devices as $d): if ($d['here']): ?>
  <h2 class="setnav__title"><?= t('This device') ?></h2>
  <div class="setlist"><?php $row($d); ?></div>
<?php endif; endforeach; ?>

<h2 class="setnav__title"><?= t('Other devices') ?></h2>
<div class="setlist">
  <?php if (!$others): ?><p class="setlist__none"><?= t('No other devices are listed.') ?></p><?php endif; ?>
  <?php foreach ($others as $d) { $row($d); } ?>
</div>

<form class="setall" method="post" action="<?= e(url('/settings/devices/logout-others')) ?>" data-confirm-submit="<?= t('Log out on every device except this one?') ?>">
  <?= csrf_field() ?>
  <button class="btn btn--ghost btn--danger" type="submit"><?= t('Log out all other devices') ?></button>
</form>

<h2 class="setnav__title"><?= t('Lost a phone?') ?></h2>
<p class="setnote"><?= t('Log it out here. If your email is open on that phone, change your email password too, because that\'s where login links and codes arrive.') ?></p>
</section></div>
