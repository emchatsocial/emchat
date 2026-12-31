<?php
/** @var string $section  the open page, or 'home' on /settings itself */
$user = current_user();
$groups = [
    t('Your account') => [
        ['profile', '/settings/profile', 'user', t('Edit profile'), t('Photo, name, bio and links')],
        ['account', '/settings/account', 'key', t('Account'), t('Email, your data, delete account')],
    ],
    t('Privacy and security') => [
        ['privacy', '/settings/privacy', 'lock', t('Privacy'), t('Who sees you, blocked and muted')],
        ['devices', '/settings/devices', 'phone', t('Devices'), t('Where you\'re logged in')],
        ['encryption', '/settings/encryption', 'shield', t('Encryption'), t('Your key and backup PIN')],
    ],
    t('App') => [
        ['appearance', '/settings/appearance', 'theme', t('Appearance'), t('Theme, text size and language')],
    ],
    t('Help') => [
        ['contact', '/settings/contact', 'help-circle', t('Contact us'), t('Questions, problems and ideas')],
        ['about', '/settings/about', 'info', t('About EMChat'), t('Updates, policies and source code')],
    ],
];
if (!\App\Models\E2E::enabledFor($user)) {
    array_pop($groups[t('Privacy and security')]);
}
?>
<nav class="setnav" aria-label="<?= t('Settings') ?>">
  <?php foreach ($groups as $title => $rows): ?>
    <h2 class="setnav__title"><?= e($title) ?></h2>
    <div class="setlist">
      <?php foreach ($rows as [$key, $href, $ic, $label, $hint]): ?>
        <a class="setrow <?= $section === $key ? 'is-active' : '' ?>" href="<?= e(url($href)) ?>"<?= $section === $key ? ' aria-current="page"' : '' ?>>
          <span class="setrow__ico"><?= icon($ic, '', 20) ?></span>
          <span class="setrow__text"><strong><?= e($label) ?></strong><small><?= e($hint) ?></small></span>
          <?= icon('chevron-right', 'setrow__go', 18) ?>
        </a>
      <?php endforeach; ?>
    </div>
  <?php endforeach; ?>

  <div class="setlist setnav__out">
    <?php if (($user['role'] ?? 'user') === 'admin'): ?>
      <a class="setrow" href="<?= e(url('/admin')) ?>">
        <span class="setrow__ico"><?= icon('crown', '', 20) ?></span>
        <span class="setrow__text"><strong><?= t('Admin') ?></strong></span>
        <?= icon('chevron-right', 'setrow__go', 18) ?>
      </a>
    <?php endif; ?>
    <form method="post" action="<?= e(url('/logout')) ?>">
      <?= csrf_field() ?>
      <button class="setrow" type="submit">
        <span class="setrow__ico"><?= icon('logout', '', 20) ?></span>
        <span class="setrow__text"><strong><?= t('Log out') ?></strong></span>
      </button>
    </form>
  </div>
</nav>
