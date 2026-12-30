<section class="wrap prose">
  <h1><?= t('About EMChat Media') ?></h1>
  <p class="prose__lede"><?= t('EMChat Media is a social network built on a simple trade: you get a place to share and connect, and we don\'t get to turn your life into an advertising profile.') ?></p>

  <h2><?= t('Why we built it') ?></h2>
  <p><?= t('Mainstream social platforms make money by keeping you scrolling and selling predictions about your behaviour. That business model shapes every product decision, from the ranking to the notifications to the endless feed. We wanted the opposite: software that respects your attention and your data.') ?></p>

  <h2><?= t('How EMChat Media is different') ?></h2>
  <ul>
    <li><?= t('<strong>No ads on EMChat.</strong> No Meta Pixel, no advertising SDKs, no selling or sharing your data with advertisers. We use basic visit analytics to see how the site is doing. We advertise EMChat itself on Google, and Google Ads cookies are used on our public pages only if you accept them, never inside your account.') ?></li>
    <li><?= t('<strong>No engagement ranking.</strong> Your timeline is the people you follow, newest first.') ?></li>
    <li><?= t('<strong>No passwords.</strong> You sign in with a link sent to your email that works once, so there\'s no password to breach.') ?></li>
    <li><?= t('<strong>Photo privacy by default.</strong> Every uploaded image is rebuilt on our server, which strips EXIF and GPS metadata.') ?></li>
    <li><?= t('<strong>Real controls.</strong> Private accounts, visibility for each post, block, mute, full data export, and account deletion in one click.') ?></li>
  </ul>

  <h2><?= t('What you can do on EMChat Media') ?></h2>
  <ul>
    <li><?= t('<strong>Message privately, or in a group.</strong> Send photos, video, audio, and files, with message requests so people you don\'t follow can\'t land straight in your inbox.') ?></li>
    <li><?= t('<strong>Reply and follow the thread.</strong> Every reply to a post shows up underneath it, so conversations stay readable instead of scattered.') ?></li>
    <li><?= t('<strong>Mentions and hashtags.</strong> Tag people and topics directly in your posts.') ?></li>
    <li><?= t('<strong>Notifications that matter.</strong> Likes, follows, replies, and messages, without a feed engineered to keep pulling you back.') ?></li>
    <li><?= t('<strong>Up to four photos per post.</strong> Every one stripped of EXIF and GPS data automatically before it\'s stored.') ?></li>
    <li><?= t('<strong>Moderation you can actually trust.</strong> Report a post or message and a real person reviews that one item, nothing else in your account.') ?></li>
  </ul>

  <h2><?= t('Profile cards') ?></h2>
  <p><?= t('Every member gets a rich profile card with a profile photo, a bio with working links and mentions, follower and following counts, and a follow button. You can share it as its own page at <code>emchat.social/@yourname/card</code>.') ?></p>

  <h2 id="based"><?= t('Where we\'re based') ?></h2>
  <p><?= t('EMChat Media is built and run independently from North Macedonia by founder <strong>Egzon Mehmedi</strong>. There\'s no outside ad network or data broker behind it. It\'s an independent product, built from the start to treat your data as yours.') ?></p>

  <h2><?= t('Contact') ?></h2>
  <p><?= t('Questions, feedback, or press: {0}egzon@emchat.social</a>.', ['<a href="mailto:egzon@emchat.social">']) ?></p>

  <h2><?= t('Frequently asked questions') ?></h2>
  <div class="faq">
    <?php foreach ($faqs as [$q, $a]): ?>
      <details class="faq__item">
        <summary><?= e($q) ?></summary>
        <p><?= e($a) ?></p>
      </details>
    <?php endforeach; ?>
  </div>

  <p><a class="btn btn--primary btn--lg" href="<?= e(url('/login')) ?>"><?= t('Join EMChat Media') ?></a></p>
</section>
