<?php /* Homepage. Styles: the "px-" block near the end of assets/css/app.css. Movement and the live demo: assets/js/home.js.
   Every claim here has to be true of the app itself: check /transparency before changing one. */
$gh = 'https://github.com/emchatsocial/emchat';
$acts = static fn (int $likes, int $replies): string => '<span class="px-post__acts"><span class="is-liked">' . icon('heart-fill', '', 18) . $likes . '</span><span>' . icon('comment', '', 18) . $replies . '</span></span>';
$draw = static fn (string $d): string => '<svg class="ic" width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' . $d . '</svg>';
$noId = $draw('<path d="M8.5 5H19a2.5 2.5 0 0 1 2.5 2.5V17M17 19H5a2.5 2.5 0 0 1-2.5-2.5v-9A2.5 2.5 0 0 1 4.2 5.1M15 10.5h2.5M3.5 3.5l17 17M6.5 15.5h5"/><circle cx="8.6" cy="11" r="1.7"/>');
$noPhone = $draw('<path d="M8 2.8h7.5A2.5 2.5 0 0 1 18 5.3v9.2M18 18.6v.1a2.5 2.5 0 0 1-2.5 2.5h-7A2.5 2.5 0 0 1 6 18.7V7M11 18h2M3.5 3.5l17 17"/>');
$noAi = $draw('<path d="M9 4.5h8A2.5 2.5 0 0 1 19.5 7v8M17 19.5H7A2.5 2.5 0 0 1 4.5 17V7c0-.4.1-.8.3-1.1M3.5 3.5l17 17M9.5 1.8v2.7M14.5 1.8v2.7M9.5 19.5v2.7M14.5 19.5v2.7M1.8 9.5h2.7M1.8 14.5h2.7M19.5 9.5h2.7M19.5 14.5h2.7"/>');
$window = $draw('<rect x="3" y="4.5" width="18" height="15" rx="2.5"/><path d="M3 9h18M6.5 6.8h.01M9.5 6.8h.01"/>');
$proof = static fn (string $path): string => e(url($path));
/* a few brighter stars: [across %, down %, size px, seconds, where] */
$skyStars = [[29, 45, 13, 9, 'wide'], [71, 36, 15, 11, 'wide'], [91, 63, 12, 8, 'wide'], [15, 40, 13, 9, 'phone'], [84, 34, 11, 11, 'phone']];
$spaceStars = [[83, 14, 13, 9, 'wide'], [13, 15, 10, 11, 'wide'], [86, 6, 10, 9, 'phone']];
$endStars = [[13, 34, 15, 10, 'wide'], [88, 46, 18, 11, 'wide'], [84, 19, 12, 9, 'phone']];
$wave = static fn (string $class): string => '<div class="px-wave ' . $class . '" aria-hidden="true">'
    . '<svg viewBox="0 0 2880 90" preserveAspectRatio="none"><path d="M0 46C240 6 480 6 720 46s480 40 720 0 480-40 720 0 480 40 720 0V91H0Z"/></svg>'
    . '<svg viewBox="0 0 2880 90" preserveAspectRatio="none"><path d="M0 52C200 88 420 88 720 56s520-46 720-4 420 36 720 4 520-46 720-4V91H0Z"/></svg></div>';
?>
<div class="px" data-home>
<section class="px-hero">
  <canvas class="px-sky" data-sky aria-hidden="true"></canvas>
  <div class="px-sparks" aria-hidden="true"><?= $view->renderPartial('partials/sparks', ['stars' => $skyStars]) ?></div>
  <div class="wrap px-hero__text">
    <h1><?= t('The social media network built for&nbsp;privacy.') ?></h1>
    <div class="px-moon" aria-hidden="true"><img src="/assets/img/home-moon.webp" alt="" width="480" height="480"></div>
    <?= $view->renderPartial('partials/get_app') ?>
    <ul class="px-os">
      <?php foreach (['android' => ['os-android', 'Android'], 'windows' => ['os-windows', 'Windows'], 'mac' => ['os-apple', t('Mac and iPhone')], 'linux' => ['os-linux', 'Linux']] as $row => [$ic, $name]): ?><li><a href="<?= e(url('/download')) ?>#<?= $row ?>" aria-label="<?= t('EMChat for {0}', [$name]) ?>" title="<?= $name ?>"><?= icon($ic, '', 25) ?></a></li><?php endforeach; ?>
    </ul>
    <ul class="px-facts">
      <li><?= icon('globe', '', 21) ?> <a href="<?= $proof('/about') ?>#based"><?= t('Built in North Macedonia') ?></a></li>
      <li><?= icon('lock', '', 21) ?> <?= t('End-to-end encrypted messages and groups') ?></li>
      <li><?= icon('code', '', 21) ?> <a href="<?= e($gh) ?>" rel="noopener" target="_blank"><?= t('Publicly available source code') ?></a></li>
    </ul>
  </div>
  <?= $view->renderPartial('partials/strip') ?>
  <?= $wave('px-wave--end') ?>
</section>

<div class="px-page">
<section class="px-section wrap">
  <header class="px-head">
    <h2><?= t('Our commitments') ?></h2>
    <p><?= t('The links below lead to the {0}source code</a> and policies that support each statement.', ['<a href="' . e($gh) . '" rel="noopener" target="_blank">']) ?></p>
  </header>
  <div class="px-specs">
    <div data-rise><?= $noId ?><h3><?= t('No identity documents') ?></h3><p><?= t('{0}We never ask for an ID, a selfie or a date of birth</a>, whether at registration, at any later time or for any feature.', ['<a href="' . $proof('/transparency') . '#signing-up">']) ?></p></div>
    <div data-rise><?= $noPhone ?><h3><?= t('No phone number required') ?></h3><p><?= t('Our {0}database has no field for one</a>, so members cannot be found by phone number.', ['<a href="' . e($gh) . '/blob/HEAD/database/schema.sql" rel="noopener" target="_blank">']) ?></p></div>
    <div data-rise><?= icon('mail', '', 22) ?><h3><?= t('Passwordless sign-in') ?></h3><p><?= t('Members sign in with a single-use link sent by email, which {0}expires after 15 minutes</a>.', ['<a href="' . $proof('/privacy') . '#retention">']) ?></p></div>
    <div data-rise><?= $noAi ?><h3><?= t('No AI processing of messages') ?></h3><p><?= t('Messages are {0}not scanned</a> and are never used to train AI models.', ['<a href="' . $proof('/transparency') . '#data">']) ?></p></div>
    <div data-rise><?= icon('ban', '', 22) ?><h3><?= t('No advertising or data sales') ?></h3><p><?= t('We {0}do not display ads or sell personal data</a>. The only product we advertise is EMChat itself, on Google.', ['<a href="' . $proof('/privacy') . '#not-do">']) ?></p></div>
    <div data-rise><?= icon('user', '', 22) ?><h3><?= t('Independently operated') ?></h3><p><?= t('{0}Egzon Mehmedi</a>, who founded EMChat in 2026, develops and operates the service from North Macedonia.', ['<a href="' . $proof('/about') . '#based">']) ?></p></div>
    <div data-rise><span class="px-pill"><?= t('On by default') ?></span><?= icon('users', '', 22) ?><h3><?= t('Encrypted group chats') ?></h3><p><?= t('Group messages, photos, videos and files are {0}encrypted on your device</a> before they are sent.', ['<a href="' . $proof('/transparency') . '#encryption">']) ?></p></div>
    <div data-rise><?= icon('camera', '', 22) ?><h3><?= t('Photo metadata removed') ?></h3><p><?= t('In chats, {0}location and camera details are removed</a> in your browser before a photo is encrypted.', ['<a href="' . $proof('/privacy') . '#photos">']) ?></p></div>
    <div data-rise><?= icon('code', '', 22) ?><h3><?= t('Public source code') ?></h3><p><?= t('The code is {0}published on GitHub</a> and may be {1}self-hosted</a> for personal use.', ['<a href="' . e($gh) . '" rel="noopener" target="_blank">', '<a href="' . $proof('/transparency') . '#source">']) ?></p></div>
    <div data-rise><?= $window ?><h3><?= t('No installation required') ?></h3><p><?= t('EMChat runs in the browser and does not require an app store, Google or Apple account.') ?></p></div>
    <div data-rise><?= icon('file', '', 22) ?><h3><?= t('Concise terms of service') ?></h3><p><?= t('Our {0}terms consist of eight sections</a>. {1}You retain ownership of your content</a>, and there is no arbitration clause.', ['<a href="' . $proof('/terms') . '">', '<a href="' . $proof('/terms') . '#content">']) ?></p></div>
    <div data-rise><?= icon('pencil', '', 22) ?><h3><?= t('Lightweight application') ?></h3><p><?= t('EMChat uses about 30 KB of {0}its own JavaScript</a> and no third-party framework.', ['<a href="' . e($gh) . '/tree/HEAD/public/assets/js" rel="noopener" target="_blank">']) ?></p></div>
  </div>

  <div class="px-keycard" data-rise>
    <div>
      <h2><?= t('Your encryption key stays with you') ?></h2>
      <p><?= t('Keys are generated in your browser. Your backup is protected by a PIN that is never sent to&nbsp;us.') ?></p>
    </div>
    <a class="btn btn--primary btn--lg" href="<?= e(url('/transparency')) ?>"><?= t('How it works') ?> <?= icon('arrow-right', '', 16) ?></a>
  </div>
</section>

<section class="px-section wrap px-feature px-feature--flip">
  <div class="px-feature__text">
    <h2><?= t('Group conversations') ?></h2>
    <p><?= t('Share messages, photos, videos and documents with a group in a single encrypted conversation.') ?></p>
  </div>
  <div class="px-ui px-group" aria-hidden="true" data-rise>
    <div class="px-chat__head"><span class="px-stack"><span class="px-ava px-ava--a">M</span><span class="px-ava px-ava--d">L</span><span class="px-ava px-ava--b">A</span></span><span><b><?= t('Lake house') ?></b><small><?= t('12 members') ?></small></span></div>
    <div class="px-group__body">
      <p class="px-msg px-msg--in"><span class="px-msg__who">Mira</span><?= t('Same lake house as last year?') ?></p>
      <p class="px-msg px-msg--out"><?= t('Yes, but we leave before nine this time') ?></p>
      <p class="px-file"><?= icon('file', '', 18) ?> <span><b>route-plan.pdf</b><small>312 KB</small></span></p>
      <p class="px-msg px-msg--in"><span class="px-msg__who">Luka</span><?= t('I can take four people and the dog') ?></p>
      <p class="px-msg px-msg--in"><span class="px-msg__who">Ana</span><?= t('Booked, Friday to Sunday') ?></p>
    </div>
  </div>
</section>

<section class="px-section wrap px-feature">
  <div class="px-feature__text">
    <h2><?= t('A chronological feed') ?></h2>
    <p><?= t('Posts from the accounts you follow are shown in order of publication, newest first, without engagement-based ranking.') ?></p>
  </div>
  <div class="px-ui px-minifeed" aria-hidden="true" data-rise>
    <article class="px-post">
      <p class="px-post__who"><span class="px-ava px-ava--c">D</span><span><b>Daniel Ristov</b><small>@daniel · 4m</small></span></p>
      <p><?= t('Opening night on Friday. The kitchen is louder than the band.') ?></p>
      <?= $acts(58, 17) ?>
    </article>
    <article class="px-post">
      <p class="px-post__who"><span class="px-ava px-ava--a">M</span><span><b>Mira Koleva</b><small>@mira · 18m</small></span></p>
      <p><?= t('Repotted everything. The balcony is now a jungle.') ?></p>
      <?= $acts(24, 6) ?>
    </article>
    <article class="px-post">
      <p class="px-post__who"><span class="px-ava px-ava--b">S</span><span><b>Stefan Iliev</b><small>@stefan · 5h</small></span></p>
      <p><?= t('Took the 6:40 train just to see the sunrise from it. Worth it.') ?></p>
      <?= $acts(31, 8) ?>
    </article>
  </div>
</section>

<section class="px-section wrap px-feature px-feature--flip">
  <div class="px-feature__text">
    <h2><?= t('Minimal registration') ?></h2>
    <p><?= t('An account requires only an email address and a username. A display name and profile picture are optional.') ?></p>
  </div>
  <div class="px-ui px-join" aria-hidden="true" data-rise>
    <div class="px-chat__head"><span class="px-ava px-ava--c">E</span><span><b><?= t('New account') ?></b><small><?= t('Two required fields') ?></small></span></div>
    <div class="px-join__body">
      <p class="px-join__field"><span><small><?= t('Email') ?></small>elira@example.com</span><?= icon('check', '', 20) ?></p>
      <p class="px-join__field"><span><small><?= t('Username') ?></small>@elira</span><?= icon('check', '', 20) ?></p>
      <p class="px-join__title"><?= t('Not requested') ?></p>
      <ul><li><?= t('Phone number') ?></li><li><?= t('Date of birth') ?></li><li><?= t('ID or passport') ?></li><li><?= t('Selfie or face scan') ?></li><li><?= t('Your contacts') ?></li><li><?= t('A password') ?></li></ul>
    </div>
  </div>
</section>
</div>

<section class="px-try" id="try">
  <canvas class="px-sky" data-sky aria-hidden="true"></canvas>
  <div class="px-sparks" aria-hidden="true"><?= $view->renderPartial('partials/sparks', ['stars' => $spaceStars]) ?></div>
  <?= $wave('px-wave--top') ?>
  <?= $wave('px-wave--end') ?>
  <div class="wrap">
    <header class="px-head">
      <h2><?= t('Encryption in practice') ?></h2>
      <p><?= t('Enter a message to see how it is encrypted, stored and delivered. Our servers receive only the encrypted version.') ?></p>
    </header>
    <div class="px-demo" data-demo>
      <div class="px-pane">
        <div class="px-chat">
          <div class="px-chat__head"><span class="px-ava px-ava--b">A</span><span><b>Ana</b><small><?= t('On your device') ?></small></span></div>
          <div class="px-chat__body" data-demo-mine>
            <p class="px-msg px-msg--in"><?= t('We\'re at the lake house again') ?></p>
            <p class="px-msg px-msg--in"><?= t('Are you coming on Saturday?') ?></p>
            <p class="px-msg px-msg--out"><?= t('Yes, see you at 9') ?></p>
          </div>
          <div class="px-chat__input">
            <input type="text" maxlength="80" autocomplete="off" placeholder="<?= t('Type a message') ?>" aria-label="<?= t('Try it: type a message to encrypt') ?>" data-demo-input>
            <button type="button" aria-label="<?= t('Send demo message') ?>" data-demo-send><?= icon('send', '', 17) ?></button>
          </div>
        </div>
      </div>
      <div class="px-server">
        <p class="px-server__head"><?= icon('lock', '', 16) ?> <?= t('What our servers store') ?></p>
        <ol data-demo-stored><li>q0Zt8Vb2LrX1mWcNf5uKJ7aYgT4sEoPdHi9RxB3vQkCzM6wUeA+lDy0GnS==</li></ol>
        <p class="px-server__foot"><?= t('Readable only by you and Ana.') ?></p>
      </div>
      <div class="px-pane px-pane--them">
        <div class="px-chat">
          <div class="px-chat__head"><span class="px-ava px-ava--c">Y</span><span><b><?= t('You') ?></b><small><?= t('On Ana\'s device') ?></small></span></div>
          <div class="px-chat__body" data-demo-theirs aria-live="polite">
            <p class="px-msg px-msg--out"><?= t('We\'re at the lake house again') ?></p>
            <p class="px-msg px-msg--out"><?= t('Are you coming on Saturday?') ?></p>
            <p class="px-msg px-msg--in"><?= t('Yes, see you at 9') ?></p>
          </div>
        </div>
      </div>
    </div>
    <p class="px-demo__note"><?= t('This demonstration runs entirely in your browser. Nothing you enter is sent to us.') ?></p>
  </div>
</section>

<div class="px-page">
<section class="px-section wrap px-feature px-feature--flip">
  <div class="px-feature__text">
    <h2><?= t('The code behind the encryption') ?></h2>
    <p><?= t('This excerpt is taken from the application. Each message is encrypted with its own random key, so access to one message does not expose the others.') ?></p>
    <a class="px-link" href="<?= e($gh) ?>" rel="noopener" target="_blank"><?= t('View on GitHub') ?> <?= icon('arrow-right', '', 15) ?></a>
  </div>
  <div class="px-code" aria-hidden="true" data-rise>
    <p class="px-code__file">public/assets/js/e2e.js</p>
<pre><code><span class="c">// encryptV2(): a new random key for every message</span>
<span class="k">var</span> raw = crypto.getRandomValues(<span class="k">new</span> Uint8Array(<span class="n">32</span>));
<span class="k">var</span> msgKey = <span class="k">await</span> subtle.importKey(<span class="s">'raw'</span>, raw, <span class="s">'AES-GCM'</span>, <span class="k">false</span>, [<span class="s">'encrypt'</span>]);
<span class="k">var</span> iv = crypto.getRandomValues(<span class="k">new</span> Uint8Array(<span class="n">12</span>));
<span class="k">var</span> ct = <span class="k">await</span> subtle.encrypt({ name: <span class="s">'AES-GCM'</span>, iv: iv,
  additionalData: aad2(cid, UID, s) }, msgKey,
  enc.encode(JSON.stringify(payload)));</code></pre>
  </div>
</section>

<section class="px-faq wrap">
  <h2><?= t('Frequently asked questions') ?></h2>
  <div class="px-faq__list">
    <details><summary><?= t('Is EMChat free to use?') ?></summary><p><?= t('Yes. There is currently no paid plan, and the service is not funded by advertising. If paid features are introduced, they will be optional and clearly labelled, and will not involve selling data or displaying ads.') ?></p></details>
    <details><summary><?= t('What information can EMChat access?') ?></summary><p><?= t('Posts, profiles and follow relationships are visible to us because the service has to display them. Encrypted conversations are not. A conversation is encrypted once every participant has opened EMChat since November 15, 2026, and the chat indicates when this is the case. If you report a message, your browser shares that message with us for review.') ?></p></details>
    <details><summary><?= t('What happens if I change browsers or clear my browser data?') ?></summary><p><?= t('Your encryption key is stored in your browser. With the PIN you choose when you sign up, you can access your conversations from another browser. We cannot reset this PIN. Without it you can continue with a new key, but earlier encrypted messages will not be available in that browser.') ?></p></details>
    <details><summary><?= t('Does EMChat use analytics or tracking?') ?></summary><p><?= t('There are no ads, advertising pixels or ad trackers inside member accounts. We use Google Analytics to measure visits and page usage, including while members are signed in. Google Ads cookies measure our own advertising on Google. They run only on our public pages, and only if you accept them.') ?></p></details>
  </div>
</section>
</div>

<section class="px-final">
  <canvas class="px-sky" data-sky aria-hidden="true"></canvas>
  <div class="px-sparks" aria-hidden="true"><?= $view->renderPartial('partials/sparks', ['stars' => $endStars]) ?></div>
  <?= $wave('px-wave--top') ?>
  <div class="wrap">
    <h2><?= t('Get started with EMChat') ?></h2>
    <p><?= t('Create a free account, or browse member profiles first.') ?></p>
    <div class="px-cta">
      <a class="btn btn--primary btn--lg" href="<?= e(url('/login')) ?>"><?= t('Create an account') ?> <?= icon('arrow-right', '', 18) ?></a>
      <a class="btn btn--ghost btn--lg" href="<?= e(url('/explore')) ?>"><?= t('Explore EMChat') ?></a>
    </div>
  </div>
</section>
</div>
<script defer src="/assets/js/home.js?v=12"></script>
<script defer src="/assets/js/install.js?v=1"></script>
