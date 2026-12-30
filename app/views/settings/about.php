<?php /** @var array $user  @var string $section */
$rows = [
    ['/updates', 'sparkle', t('What\'s new')],
    ['/about', 'info', t('About EMChat')],
    ['/blog', 'file', t('Blog')],
    ['/transparency', 'shield', t('Transparency report')],
    ['/privacy', 'lock', t('Privacy policy')],
    ['/terms', 'file', t('Terms')],
];
?>
<?= $view->partial('settings_open', ['section' => $section, 'title' => t('About EMChat')]) ?>

<div class="aboutlogo"><?= $view->partial('logo', ['class' => 'elogo--about']) ?></div>

<div class="setlist">
  <?php foreach ($rows as [$href, $ic, $label]): ?>
    <a class="setrow" href="<?= e(url($href)) ?>">
      <span class="setrow__ico"><?= icon($ic, '', 20) ?></span>
      <span class="setrow__text"><strong><?= e($label) ?></strong></span>
      <?= icon('chevron-right', 'setrow__go', 18) ?>
    </a>
  <?php endforeach; ?>
  <a class="setrow" href="https://github.com/emchatsocial/emchat" rel="noopener" target="_blank">
    <span class="setrow__ico"><?= icon('code', '', 20) ?></span>
    <span class="setrow__text"><strong><?= t('Source code') ?></strong></span>
    <?= icon('chevron-right', 'setrow__go', 18) ?>
  </a>
</div>
<p class="setnote"><?= t('{0} &middot; Made independently in North Macedonia', [e(config('app_name'))]) ?></p>
</section></div>
