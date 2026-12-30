<div class="auth__head">
  <h1 class="auth__title"><?= t('Sign in to EMChat') ?></h1>
  <p class="auth__sub"><?= preg_replace('~single-use|sign-in link~', '<span class="auth__nb">$0</span>', t('Enter your email address to sign in or create an account. We will send you a single-use sign-in link.')) ?></p>
</div>

<form method="post" action="<?= e(url('/login')) ?>" class="form auth__form" novalidate>
  <?= csrf_field() ?>
  <label class="field field--icon">
    <span class="field__label"><?= t('Email address') ?></span>
    <span class="field__wrap">
      <span class="field__ico"><?= icon('mail', '', 18) ?></span>
      <input type="email" name="email" inputmode="email" autocomplete="email" required
             autofocus value="<?= e(old('email')) ?>" placeholder="you@example.com">
    </span>
  </label>
  <div class="field field--hp" aria-hidden="true">
    <label><?= t('Leave this blank') ?><input type="text" name="website_url" tabindex="-1" autocomplete="off"></label>
  </div>
  <?= \App\Security::turnstileWidget('dark') ?>
  <button class="btn btn--primary btn--block btn--lg" type="submit">
    <?= t('Email me a sign-in link') ?> <?= icon('arrow-right', '', 16) ?>
  </button>
</form>

<ul class="auth__notes">
  <li><?= icon('key', '', 17) ?> <?= t('Links are single-use and expire after 15 minutes') ?></li>
  <li><?= icon('shield', '', 17) ?> <?= t('We never sell or share your email address') ?></li>
</ul>
