<?php /** @var array $user  @var array $blocked  @var array $muted  @var string $section */ ?>
<?= $view->partial('settings_open', ['section' => $section, 'title' => t('Privacy')]) ?>

<form class="setlist setlist--form" method="post" action="<?= e(url('/settings/privacy')) ?>" data-ajax="settings" data-autosave>
  <?= csrf_field() ?>
  <label class="switch">
    <span class="switch__label"><strong><?= t('Private account') ?></strong><small><?= t('Only followers you approve can see your followers-only posts, followers and following. Posts you mark Public stay visible to everyone.') ?></small></span>
    <input type="checkbox" name="is_private" value="1" <?= $user['is_private'] ? 'checked' : '' ?>>
    <span class="switch__track"></span>
  </label>
  <label class="switch">
    <span class="switch__label"><strong><?= t('Show me in search') ?></strong><small><?= t('Let people find you on EMChat, and let search engines like Google show your profile and Public posts.') ?></small></span>
    <input type="checkbox" name="discoverable" value="1" <?= $user['discoverable'] ? 'checked' : '' ?>>
    <span class="switch__track"></span>
  </label>
  <button class="btn btn--primary" type="submit" data-autosave-hide><?= t('Save') ?></button>
</form>

<h2 class="setnav__title" id="blocked"><?= t('Blocked accounts') ?></h2>
<div class="setlist">
  <?php if (!$blocked): ?><p class="setlist__none"><?= t('You haven\'t blocked anyone.') ?></p><?php endif; ?>
  <?php foreach ($blocked as $b): ?>
    <div class="setrow setrow--person">
      <?= $view->partial('avatar', ['u' => $b, 'size' => 'sm']) ?>
      <span class="setrow__text"><strong><?= e($b['display_name']) ?></strong><small>@<?= e($b['username']) ?></small></span>
      <form method="post" action="<?= e(url('/x/unblock/' . $b['username'])) ?>"><?= csrf_field() ?><button class="btn btn--ghost btn--sm" type="submit"><?= t('Unblock') ?></button></form>
    </div>
  <?php endforeach; ?>
</div>

<h2 class="setnav__title" id="muted"><?= t('Muted accounts') ?></h2>
<div class="setlist">
  <?php if (!$muted): ?><p class="setlist__none"><?= t('You haven\'t muted anyone.') ?></p><?php endif; ?>
  <?php foreach ($muted as $m): ?>
    <div class="setrow setrow--person">
      <?= $view->partial('avatar', ['u' => $m, 'size' => 'sm']) ?>
      <span class="setrow__text"><strong><?= e($m['display_name']) ?></strong><small>@<?= e($m['username']) ?></small></span>
      <form method="post" action="<?= e(url('/x/unmute/' . $m['username'])) ?>"><?= csrf_field() ?><button class="btn btn--ghost btn--sm" type="submit"><?= t('Unmute') ?></button></form>
    </div>
  <?php endforeach; ?>
</div>

<h2 class="setnav__title"><?= t('What we collect') ?></h2>
<p class="setnote"><?= t('EMChat stores only what you give us: your email (to sign in), your posts, and who you follow. We use basic Google Analytics to see visit counts, and no advertising SDKs run on this site. {0}Read the full policy</a>', ['<a href="' . e(url('/privacy')) . '">']) ?></p>
</section></div>
