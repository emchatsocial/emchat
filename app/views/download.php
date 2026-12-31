<?php /* /download: one row per device. The Android file is only offered when it is on the server (App\Device). */
use App\Device;

$device = Device::current();
$app = Device::androidApp();
$soon = t('App coming soon');
$rows = [
    'android' => ['os-android', 'Android', $app ? t('Android 9 or newer') : $soon, $app
        ? t('Download the file and open it. Android asks once whether your browser may install apps.')
        : t('Open emchat.social in Chrome, then choose Add to Home screen in the menu.')],
    'iphone'  => ['os-apple', t('iPhone and iPad'), $soon, t('Open emchat.social in Safari, tap Share, then Add to Home Screen.')],
    'windows' => ['os-windows', 'Windows', $soon, t('Open emchat.social in Edge or Chrome and select the install icon in the address bar.')],
    'mac'     => ['os-apple', 'Mac', $soon, t('In Safari on macOS 14 or newer, choose File, then Add to Dock. In Chrome or Edge, select the install icon in the address bar.')],
    'linux'   => ['os-linux', 'Linux', $soon, t('Open emchat.social in Chrome or Chromium and select the install icon in the address bar.')],
];
$this_one = $device === 'ipad' ? 'iphone' : $device;
if (isset($rows[$this_one])) {
    $rows = [$this_one => $rows[$this_one]] + $rows;
}
?>
<div class="wrap dl">
  <header class="dl__head">
    <h1><?= t('Download EMChat') ?></h1>
    <p><?= $app ? t('Get the app for Android, install EMChat from your browser, or use it without installing anything.') : t('Apps are coming soon. Until then, install EMChat from your browser, or use it without installing anything.') ?></p>
    <?= $view->renderPartial('partials/get_app', ['here' => true]) ?>
  </header>

  <section>
    <h2><?= t('All devices') ?></h2>
    <p class="dl__about"><?= t('EMChat can already be installed from the browser. It opens in its own window and always stays up to date.') ?></p>
    <ul class="dl__list">
      <?php foreach ($rows as $key => [$ic, $name, $needs, $steps]): ?>
      <li id="<?= $key ?>"<?= $key === $this_one ? ' class="is-this"' : '' ?>>
        <?= icon($ic, '', 26) ?>
        <div class="dl__name"><h3><?= e($name) ?></h3><?php if ($needs): ?><small><?= $needs ?></small><?php endif; ?><small class="dl__this"><?= t('This device') ?></small></div>
        <p><?= $steps ?></p>
        <?php if ($key === 'android' && $app): ?><a class="btn btn--ghost" href="<?= e($app['url']) ?>"><?= t('Download') ?><span class="dl__mb"><?= e($app['mb']) ?> MB</span></a>
        <?php else: ?><button class="btn btn--ghost dl__install" type="button" data-install><?= t('Install') ?></button><?php endif; ?>
      </li>
      <?php endforeach; ?>
      <li>
        <?= icon('globe', '', 26) ?>
        <div class="dl__name"><h3><?= t('Web browser') ?></h3></div>
        <p><?= t('Works in current versions of Chrome, Edge, Firefox and Safari.') ?></p>
        <a class="btn btn--ghost" href="<?= e(url('/login')) ?>"><?= t('Open in browser') ?></a>
      </li>
    </ul>
    <p class="dl__pin"><?= icon('key', '', 20) ?><span><?= t('Already a member? Set a backup PIN under Settings &rarr; Encryption first, so that your encrypted chats also open on the new device.') ?></span></p>
  </section>
</div>
<script defer src="/assets/js/install.js?v=2"></script>