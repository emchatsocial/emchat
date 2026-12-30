<?php
/** @var array $user */
use App\Models\Notification;
use App\Models\Messaging;

$uid = (int) $user['id'];
$notif = Notification::unreadCount($uid);
$msgs = Messaging::totalUnread($uid);
$path = \App\Request::path();
$on = fn (string $p): bool => str_starts_with($path, $p);
$self = '/@' . $user['username'];
$items = [
    ['/feed', t('Home'), 'home', 0, null],
    ['/explore', t('Search'), 'search', 0, null],
    ['/notifications', t('Notifications'), 'bell', $notif, 'notifications'],
    ['/messages', t('Messages'), 'chat', $msgs, 'messages'],
    [$self, t('Profile'), 'user', 0, null],
    ['/settings', t('Settings'), 'settings', 0, null],
];
?>
<nav class="nav" aria-label="<?= t('Main menu') ?>">
  <a class="nav__brand" href="<?= e(url('/feed')) ?>" aria-label="<?= t('EMChat home') ?>">
    <span class="nav__mark brand-wordmark" aria-hidden="true">EM</span>
    <span class="nav__word brand-wordmark">EMChat</span>
  </a>
  <ul class="nav__list">
    <?php foreach ($items as [$href, $label, $ic, $count, $badge]): ?>
      <li>
        <a class="nav__link<?= $on($href) ? ' is-active' : '' ?>" href="<?= e(url($href)) ?>" title="<?= e($label) ?>"<?= $on($href) ? ' aria-current="page"' : '' ?><?= $badge ? ' data-badge="' . $badge . '"' : '' ?>>
          <span class="nav__ico"><?= icon($on($href) ? $ic . '-fill' : $ic, '', 26) ?></span>
          <span class="nav__label"><?= e($label) ?></span>
          <?php if ($count > 0): ?><span class="nav__badge"><?= $count > 99 ? '99+' : $count ?></span><?php endif; ?>
        </a>
      </li>
    <?php endforeach; ?>
  </ul>
  <button class="nav__cta btn btn--primary" type="button" data-open-composer title="<?= t('New post') ?>"><?= icon('plus', '', 20) ?><span class="nav__label"><?= t('New post') ?></span></button>

  <details class="acct">
    <summary class="acct__chip" aria-label="<?= t('Your account') ?>">
      <?= $view->partial('avatar', ['u' => $user, 'size' => 'sm']) ?>
      <span class="acct__id">
        <strong><?= e($user['display_name']) ?></strong>
        <small>@<?= e($user['username']) ?></small>
      </span>
      <?= icon('more', 'acct__more', 18) ?>
    </summary>
    <div class="menu">
      <button class="menu__item" type="button" data-theme-toggle><?= icon('theme') ?> <?= t('Switch theme') ?></button>
      <a class="menu__item" href="<?= e(url('/settings/contact')) ?>"><?= icon('help-circle') ?> <?= t('Contact us') ?></a>
      <?php if (($user['role'] ?? 'user') === 'admin'): ?>
        <a class="menu__item" href="<?= e(url('/admin')) ?>"><?= icon('shield') ?> <?= t('Admin') ?></a>
      <?php endif; ?>
      <form method="post" action="<?= e(url('/logout')) ?>">
        <?= csrf_field() ?>
        <button class="menu__item" type="submit"><?= icon('logout') ?> <?= t('Log out') ?></button>
      </form>
    </div>
  </details>
</nav>
