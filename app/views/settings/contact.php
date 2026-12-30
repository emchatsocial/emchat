<?php /** @var array $user  @var string $section  @var string[] $topics */
$picked = old('topic') ?: array_key_first($topics); ?>
<?= $view->partial('settings_open', ['section' => $section, 'title' => t('Contact us')]) ?>

<form method="post" action="<?= e(url('/contact')) ?>" class="form form--settings">
  <?= csrf_field() ?>
  <fieldset class="topics">
    <legend class="field__label"><?= t('What\'s it about?') ?></legend>
    <?php foreach ($topics as $key => $label): ?>
      <label class="topic"><input type="radio" name="topic" value="<?= e($key) ?>" <?= $picked === $key ? 'checked' : '' ?>><span><?= e(t($label)) ?></span></label>
    <?php endforeach; ?>
  </fieldset>
  <label class="field">
    <span class="field__label"><?= t('Message') ?></span>
    <textarea name="message" rows="6" maxlength="4000" required placeholder="<?= t('Tell us what happened, or what you\'d like to see') ?>"><?= e(old('message')) ?></textarea>
  </label>
  <label class="field">
    <span class="field__label"><?= t('We\'ll reply to') ?></span>
    <input type="email" name="email" inputmode="email" autocomplete="email" required value="<?= e(old('email') ?: $user['email']) ?>">
  </label>
  <div class="field field--hp" aria-hidden="true">
    <label><?= t('Leave this blank') ?><input type="text" name="website_url" tabindex="-1" autocomplete="off"></label>
  </div>
  <?= \App\Security::turnstileWidget() ?>
  <button class="btn btn--primary btn--lg" type="submit"><?= t('Send message') ?></button>
</form>

<h2 class="setnav__title"><?= t('Or email us') ?></h2>
<div class="setlist">
  <a class="setrow" href="mailto:egzon@emchat.social">
    <span class="setrow__ico"><?= icon('mail', '', 20) ?></span>
    <span class="setrow__text"><strong>egzon@emchat.social</strong></span>
    <?= icon('chevron-right', 'setrow__go', 18) ?>
  </a>
</div>
</section></div>
