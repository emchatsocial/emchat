<?php /** @var array $profile */ ?>
<section class="wrap errorpage">
  <p class="errorpage__code"><?= icon('ban', '', 48) ?></p>
  <h1><?= t('You can\'t view @{0}\'s profile', [e($profile['username'])]) ?></h1>
  <p><?= t('@{0} has blocked you, so you can\'t see their posts, follow them or send them messages.', [e($profile['username'])]) ?></p>
  <p><a class="btn btn--primary" href="<?= e(url('/feed')) ?>"><?= t('Back to your feed') ?></a></p>
</section>
