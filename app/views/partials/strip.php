<?php
/** The moving line of privacy facts on the homepage and on sign-in.
 *  Every claim here has to be true of the app itself: check /transparency before changing one. */
$strip = [
    ['file', t('Concise terms of service')],
    ['users', t('No access to your contacts')],
    ['user', t('No ID or biometric checks')],
    ['key', t('A unique key for every message')],
    ['shield', t('PIN-protected key backup')],
    ['ban', t('No AI processing of messages')],
    ['mail', t('Single-use sign-in links')],
    ['camera', t('Location data removed from chat photos')],
    ['pencil', t('You retain ownership of your content')],
];
?>
<div class="px-strip"><div class="px-strip__track">
  <?php foreach ([0, 1] as $copy): ?>
  <ul<?= $copy ? ' aria-hidden="true"' : '' ?>>
    <?php foreach ($strip as [$ic, $label]): ?><li><?= icon($ic, '', 20) ?> <?= e($label) ?></li><?php endforeach; ?>
  </ul>
  <?php endforeach; ?>
</div></div>
