<?php /** @var ?array $viewer */ $user = current_user(); ?>
<div class="<?= $user ? '' : 'wrap ' ?>contact">
  <div class="page-head">
    <h1><?= t('Contact') ?></h1>
  </div>
  <p class="muted" style="margin:0 0 20px"><?= t('Questions, feedback, or anything else: send a message below, or email {0}egzon@emchat.social</a> directly.', ['<a href="mailto:egzon@emchat.social">']) ?></p>

  <form method="post" action="<?= e(url('/contact')) ?>" class="form" novalidate>
    <?= csrf_field() ?>
    <label class="field field--icon">
      <span class="field__label"><?= t('Your email') ?></span>
      <span class="field__wrap">
        <span class="field__ico"><?= icon('mail', '', 18) ?></span>
        <input type="email" name="email" inputmode="email" autocomplete="email" required
               value="<?= e(old('email') ?: ($user['email'] ?? '')) ?>" placeholder="you@example.com">
      </span>
    </label>
    <label class="field">
      <span class="field__label"><?= t('Message') ?></span>
      <textarea name="message" rows="6" maxlength="4000" required placeholder="<?= t('What\'s on your mind?') ?>"><?= e(old('message')) ?></textarea>
    </label>
    <div class="field field--hp" aria-hidden="true">
      <label><?= t('Leave this blank') ?><input type="text" name="website_url" tabindex="-1" autocomplete="off"></label>
    </div>
    <?= \App\Security::turnstileWidget() ?>
    <button class="btn btn--primary btn--lg" type="submit"><?= t('Send message') ?></button>
  </form>
</div>
