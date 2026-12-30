<?php
/** The last step of signing up: a PIN that locks the backup of the member's encryption key. Script: "last step of signing up" in assets/js/e2e.js.
 *  The fields have no names and the button stays off until the script runs, so a PIN can never be sent to the server.
 *  @var array $user */
?>
<form class="onboard" data-pin-step novalidate>
  <div class="onboard__progress" aria-hidden="true"><span class="is-active"></span><span class="is-active"></span><span class="is-active"></span><span class="is-active"></span></div>
  <h1 class="auth__title"><?= t('Protect your messages') ?></h1>
  <p class="auth__sub"><?= t('Your private messages are end-to-end encrypted. Choose a PIN so you can also open them on a new phone or in another browser.') ?></p>
  <input type="text" autocomplete="username" value="<?= e($user['email']) ?>" readonly hidden>
  <label class="field">
    <span class="field__label onboard__pinlabel"><?= t('PIN') ?> <small><?= t('At least 6 characters') ?></small></span>
    <span class="field__prefix onboard__pin">
      <input type="password" autocomplete="new-password" autocapitalize="none" spellcheck="false" data-pin autofocus>
      <button type="button" data-pin-show data-hide="<?= t('Hide') ?>" data-show="<?= t('Show') ?>"><?= t('Show') ?></button>
    </span>
  </label>
  <label class="field">
    <span class="field__label"><?= t('Repeat PIN') ?></span>
    <input type="password" autocomplete="new-password" autocapitalize="none" spellcheck="false" data-pin-again>
  </label>
  <p class="onboard__warn"><?= icon('key', '', 18) ?><span><?= t('We never see your PIN and can\'t reset it. If you forget it, your earlier messages can\'t be opened on another device.') ?></span></p>
  <p class="e2e-error onboard__error" role="alert" data-err hidden></p>
  <noscript><p class="e2e-error onboard__error"><?= t('This step needs JavaScript. Turn it on in your browser settings and reload the page.') ?></p></noscript>
  <button class="btn btn--primary btn--block btn--lg" type="submit" disabled><?= t('Finish &amp; enter EMChat') ?></button>
</form>
<div class="onboard__out">
  <form method="post" action="<?= e(url('/logout')) ?>"><?= csrf_field() ?><button type="submit"><?= t('Log out') ?></button></form>
  <a href="<?= e(url('/settings/account')) ?>"><?= t('Delete account') ?></a>
</div>
