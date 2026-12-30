<?php /** @var array $user  @var string $section */ ?>
<?= $view->partial('settings_open', ['section' => $section, 'title' => t('Encryption')]) ?>

<p class="setnote setnote--lead"><?= t('Your messages are encrypted in your browser before they\'re sent. Only you and the people in the chat can read them. EMChat can\'t.') ?></p>

<div class="setpanels" data-e2e-settings>
  <section class="panel"><p class="muted"><?= t('Loading your encryption settings…') ?></p></section>
</div>

<noscript><section class="panel"><p class="muted"><?= t('Encryption settings need JavaScript.') ?></p></section></noscript>
</section></div>
