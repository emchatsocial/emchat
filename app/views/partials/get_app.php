<?php
/* The main buttons on the homepage and on /download, fitted to the visitor's device.
   Until there is an app for it, the homepage says so and "Open in browser" stands out instead.
   @var bool $here  true on /download itself, where EMChat can be installed from the browser */
use App\Device;

$here = !empty($here);
$device = Device::current();
$app = Device::androidApp();
$row = $device === 'ipad' ? 'iphone' : $device;
$file = $device === 'android' && $app;
$mark = ['android' => 'os-android', 'windows' => 'os-windows', 'linux' => 'os-linux', '' => ''][$device] ?? 'os-apple';
$soon = !$file && !$here;
$bright = 'btn btn--primary btn--lg';
$quiet = 'btn btn--ghost btn--lg';
?>
<div class="px-cta px-get<?= $soon ? ' px-get--soon' : '' ?>">
<?php if ($file): ?>
  <a class="<?= $bright ?>" href="<?= e($here ? $app['url'] : url('/download/android')) ?>"><?= icon('download', '', 21) ?><span><?= t('Download for {0}', ['Android']) ?></span></a>
<?php elseif ($soon): ?>
  <a class="<?= $quiet ?>" href="<?= e(url('/download' . ($row !== '' ? '/' . $row : ''))) ?>"<?= $device === 'mac' ? ' data-ipad="' . t('Coming soon to {0}', ['iPad']) . '"' : '' ?>><?= icon($mark, '', 21) ?><span><?= $device === '' ? t('Apps coming soon') : t('Coming soon to {0}', [Device::NAMES[$device]]) ?></span></a>
<?php elseif ($device !== ''): ?>
  <a class="<?= $bright ?>" href="<?= e(url('/download/' . $row)) ?>" data-install><?= icon('download', '', 21) ?><span><?= t('Install from browser') ?></span></a>
<?php endif; ?>
  <a class="<?= $soon || $device === '' ? $bright : $quiet ?>" href="<?= e(url('/login')) ?>"><?= t('Open in browser') ?></a>
</div>