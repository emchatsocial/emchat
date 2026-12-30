# EMChat Media

EMChat is a social network built around one idea: your feed shouldn't be spying on you. No trackers, no ad network, no algorithm quietly deciding what you see. Just profiles, posts, follows, direct messages, and notifications, the normal stuff, without the surveillance that usually comes bundled with it.

You sign in with a one-time link sent to your email. No password to pick, remember, or have leaked in the next breach.

|  |  |
|---|---|
| **Live at** | [emchat.social](https://emchat.social) |
| **Website** | PHP 8.1+, MySQL/MariaDB, no Composer, no build step |
| **App** | Native, in Kotlin and Compose. Android is in testing and not in any store yet |
| **Languages** | English, German, Italian, Macedonian, Albanian |
| **License** | Source-available, not open source ([details](#license)) |

---

## Contents

- [What's actually in here](#whats-actually-in-here)
- [License](#license)
- [How it's laid out](#how-its-laid-out)
- [Running your own copy](#if-you-want-to-run-your-own-copy)
- [Customising](#if-you-want-to-tweak-it)

---

## What's actually in here

### Accounts and sign-in
- A one-time email link instead of a password
- Rate limiting and a honeypot field against bots
- A quick setup after your first sign-in: handle, display name, optional photo, and a PIN that locks the backup of your encryption key
- No phone number, no date of birth and no ID, at sign-up or later

### Profiles
- A proper profile card with photo, bio, follower stats
- Links and @mentions in bios are clickable
- A shareable `/@user/card` page
- Follower and following lists

### Posts
- Text plus up to four images, per-post visibility (public, followers, private)
- Threaded comments, edit and delete
- One post can be pinned to the top of your profile
- Every uploaded image is re-encoded on the server, which strips EXIF and GPS data automatically, so nobody's accidentally sharing their location in a photo

### Following people
- Follow / unfollow, with follow requests for private accounts
- Likes, threaded replies, mentions, hashtags

### End-to-end encryption
- Direct messages, group chats and the files in them are encrypted on your device before they're sent. The server only stores the encrypted version
- Elliptic-curve Diffie-Hellman (P-256) with AES-256-GCM, a new random key for every message
- A backup of your key, locked with a PIN that never leaves your device, so you can read your chats on a new phone or in another browser
- The website's part is `public/assets/js/e2e.js`, the app's part is `mobile/shared/kotlin/social/emchat/Crypto.kt`
- A conversation is encrypted once everyone in it has a key. Older messages stay the way they were sent

### Messaging
- One-to-one conversations and group chats, with a people picker for starting new ones
- Attachments: photos, video, audio, PDFs, docs (photos lose their metadata on your device, before encryption)
- Reply to a specific message, edit within 90 minutes
- Delete for everyone, or just for yourself
- Unread counts, and live delivery through short polling rather than a persistent connection

### Notifications
- Likes, follows, follow requests, replies, mentions, messages
- Repeated activity from the same person collapses into one entry instead of flooding your list
- The nav badge stays current without a page reload

### Moderation and privacy
- Private accounts, per-post visibility, block and mute
- A discoverability toggle
- Exporting your own data as JSON
- A real account delete that actually deletes

### Languages and looks
- Follows the language of your device, or the one you pick in Settings
- Dark and light theme, adjustable text size

### Under the hood
- CSRF checks on every form, prepared statements everywhere (no raw SQL string-building)
- A strict content-security policy, HSTS, secure cookies

---

## License

The code is public so anyone can check what it actually does, not because it's open source. Read it, learn from it, run it yourself for personal use, that's all fine. What's not fine is taking it (or a modified version) and running it as a competing product. The full terms are in [LICENSE](LICENSE).

---

## How it's laid out

```
emchat/
├── public/            ← point your webserver here
│   ├── index.php       front controller
│   ├── .htaccess       rewrites + security headers
│   ├── install.php     one-time browser installer (delete once you've run it)
│   ├── assets/         css / js / images, no external dependencies
│   └── media/          uploaded images (needs to be writable)
├── app/               application code and views, not reachable from the browser
│   ├── lang/           translations
│   ├── routes.php      the website
│   └── api-routes.php  what the app talks to
├── mobile/            the native app
│   ├── shared/         all screens and logic
│   ├── app/            the Android part: storage, photos, notifications
│   └── desktop/        runs the app in a window, for development and automatic checks
├── config/            config.php lives here, generated by the installer
├── database/          schema.sql, then the numbered files in migrations/
└── storage/           logs, sessions, cache, dev mail (needs to be writable)
```

`app/`, `config/`, `storage/` and `database/` all sit outside the web root on purpose. Each one also ships its own deny-all `.htaccess`, in case your host insists on putting everything under `public_html` anyway.

---

## If you want to run your own copy

This repo is here so people can see how it works, not as a ready-to-go product you deploy in five minutes (see [License](#license) above). It's a plain PHP 8.1+ and MySQL app with no build step: point a webserver at `public/`, bring your own database and mail setup, and load `database/schema.sql` followed by the files in `database/migrations/`.

**On the "live" updates:** there's no WebSocket server running in the background. Open conversations just poll every 3.5 seconds, and the nav badges poll every 12, both pausing when the tab isn't visible. Simple, and it's enough for what this is.

---

## If you want to tweak it

- **Colours:** the CSS variables near the top of `public/assets/css/app.css` (`--brand` and friends).
- **Page copy:** `app/views/home.php`, `about.php`, `privacy-policy.php`, `terms.php`.
- **Reserved usernames:** `App\Models\User::RESERVED` in `app/src/Models/User.php`.
- **Rate limits, token lifetime, upload size caps:** `config/config.php`.
