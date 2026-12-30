/* EMChat — app feel: photo viewer, double-tap like, sharing, appearance. Loads after app.js. No dependencies. */
(function () {
  'use strict';
  var root = document.documentElement;
  var $ = function (s, c) { return (c || document).querySelector(s); };
  var $$ = function (s, c) { return Array.prototype.slice.call((c || document).querySelectorAll(s)); };
  function el(tag, cls, label) {
    var n = document.createElement(tag); if (cls) n.className = cls;
    if (tag === 'button') { n.type = 'button'; if (label) n.setAttribute('aria-label', label); }
    return n;
  }
  function svg(path, fill) {
    return '<svg class="ic" viewBox="0 0 24 24" width="24" height="24" aria-hidden="true" stroke-linecap="round" stroke-linejoin="round" ' +
      (fill ? 'fill="currentColor"' : 'fill="none" stroke="currentColor" stroke-width="2.2"') + '><path d="' + path + '"/></svg>';
  }
  var ICON = {
    prev: 'm15 6-6 6 6 6', next: 'm9 6 6 6-6 6', close: 'M6 6 18 18M18 6 6 18',
    heart: 'M12 20.3 4.5 12.9a5 5 0 0 1 7.1-7.1l.4.4.4-.4a5 5 0 0 1 7.1 7.1L12 20.3Z'
  };

  /* ---------- Home: your first post hides the welcome and ticks off that step ---------- */
  var start = $('[data-start]'), feed = $('[data-home-hero]') || start ? $('[data-stream]') : null;
  if (feed) new MutationObserver(function () {
    var hero = $('[data-home-hero]'), row = start && $('[data-step="post"]', start);
    if (hero && $('.post', feed)) hero.remove();
    if (!row || !$('.post[data-owner="1"]', feed)) return;
    row.remove();
    var count = $('[data-start-count]', start), all = +count.getAttribute('data-start-count'), left = $$('[data-step]', start).length;
    if (!left) { start.remove(); start = null; return; }
    count.textContent = all - left + '/' + all; $('[data-start-bar]', start).style.width = (all - left) / all * 100 + '%';
  }).observe(feed, { childList: true });

  /* ---------- Menus: tapping the dimmed area behind a sheet closes it ---------- */
  document.addEventListener('click', function (e) {
    if (e.target.matches && e.target.matches('details[open].post__menu, details[open].profile-more, details[open].messenger__menu')) e.target.open = false;
    $$('details.acct[open]').forEach(function (d) { if (!d.contains(e.target) || e.target.closest('.menu__item')) d.open = false; });
  });
  document.addEventListener('keydown', function (e) {
    if (e.key !== 'Escape') return;
    $$('details[open].post__menu, details[open].profile-more, details[open].messenger__menu, details[open].acct').forEach(function (d) { d.open = false; });
  });

  /* ---------- Share: the phone's own share sheet; elsewhere app.js copies the link ---------- */
  document.addEventListener('click', function (e) {
    var b = e.target.closest && e.target.closest('[data-share]');
    if (!b || !navigator.share || !matchMedia('(hover: none)').matches) return;
    e.preventDefault(); e.stopPropagation();
    navigator.share({ url: b.getAttribute('data-copy') }).catch(function () {});
  }, true);

  /* ---------- Photo galleries: dots and arrows when a post has several ---------- */
  function setupGallery(g) {
    if (g.dataset.ready) return; g.dataset.ready = '1';
    var track = $('[data-gallery-track]', g), n = track ? track.children.length : 0;
    if (n < 2) return;
    var dots = el('div', 'gal__dots'), prev = el('button', 'gal__btn gal__btn--prev', T('Previous photo')), next = el('button', 'gal__btn gal__btn--next', T('Next photo'));
    prev.innerHTML = svg(ICON.prev); next.innerHTML = svg(ICON.next);
    for (var i = 0; i < n; i++) dots.appendChild(document.createElement('i'));
    function at() { return Math.max(0, Math.min(n - 1, Math.round(track.scrollLeft / (track.clientWidth || 1)))); }
    function paint() {
      var k = at();
      for (var j = 0; j < n; j++) dots.children[j].className = j === k ? 'on' : '';
      prev.hidden = k === 0; next.hidden = k === n - 1;
    }
    function go(d) { track.scrollTo({ left: (at() + d) * track.clientWidth, behavior: 'smooth' }); }
    prev.addEventListener('click', function () { go(-1); });
    next.addEventListener('click', function () { go(1); });
    track.addEventListener('scroll', function () { requestAnimationFrame(paint); }, { passive: true });
    g.appendChild(prev); g.appendChild(next); g.appendChild(dots); paint();
  }
  function setupGalleries() { $$('[data-gallery]').forEach(setupGallery); }
  setupGalleries();
  $$('[data-stream],[data-talk]').forEach(function (s) { new MutationObserver(setupGalleries).observe(s, { childList: true, subtree: s.hasAttribute('data-talk') }); });

  /* ---------- One tap opens the photo, two taps like the post ---------- */
  var tapTimer = null, tapped = null;
  document.addEventListener('click', function (e) {
    var a = e.target.closest && e.target.closest('[data-photo]');
    if (!a || e.ctrlKey || e.metaKey || e.shiftKey || e.button) return;
    e.preventDefault();
    if (e.detail === 0) { openViewer(a); return; }        // keyboard
    if (tapTimer && tapped === a) { clearTimeout(tapTimer); tapTimer = null; likeFrom(a); return; }
    clearTimeout(tapTimer); tapped = a;
    tapTimer = setTimeout(function () { tapTimer = null; openViewer(a); }, 260);
  });
  function likeFrom(a) {
    var form = $('.post__like', a.closest('.post')), box = a.closest('[data-gallery]');
    if (!form) return;
    if (!form.classList.contains('is-liked')) form.requestSubmit();
    var h = el('span', 'post__burst'); h.innerHTML = svg(ICON.heart, true); box.appendChild(h);
    setTimeout(function () { h.remove(); }, 900);
  }

  /* ---------- Full-screen photo viewer ---------- */
  var viewer = null;
  function openViewer(a, set) {
    var photos = set || $$('[data-photo]', a.closest('[data-gallery]') || a.parentNode), k = photos.indexOf(a), back = document.activeElement;
    var many = photos.length > 1;
    viewer = el('div', 'viewer'); viewer.setAttribute('role', 'dialog'); viewer.setAttribute('aria-modal', 'true'); viewer.setAttribute('aria-label', T('Photo'));
    var close = el('button', 'viewer__close', T('Close')), prev = el('button', 'viewer__prev', T('Previous photo')), next = el('button', 'viewer__next', T('Next photo')), count = el('span', 'viewer__count');
    close.innerHTML = svg(ICON.close); prev.innerHTML = svg(ICON.prev); next.innerHTML = svg(ICON.next);
    function show(i) {
      k = i;
      var old = $('img', viewer); if (old) old.remove();
      var im = document.createElement('img'); im.src = photos[k].href; im.alt = ($('img', photos[k]) || {}).alt || ''; im.draggable = false;
      viewer.insertBefore(im, viewer.firstChild);
      prev.hidden = k === 0; next.hidden = k === photos.length - 1; count.textContent = many ? (k + 1) + ' of ' + photos.length : '';
    }
    function step(d) { if (photos[k + d]) show(k + d); }
    function shut() {
      if (!viewer) return;
      viewer.remove(); viewer = null; document.body.style.overflow = '';
      document.removeEventListener('keydown', keys, true); if (back && back.focus) back.focus({ preventScroll: true });
    }
    function keys(e) {
      if (e.key === 'Escape') { e.stopPropagation(); shut(); }
      else if (e.key === 'ArrowLeft') step(-1);
      else if (e.key === 'ArrowRight') step(1);
      else if (e.key === 'Tab') { e.preventDefault(); var f = [close, prev, next].filter(function (b) { return !b.hidden; }); f[(f.indexOf(document.activeElement) + (e.shiftKey ? f.length - 1 : 1)) % f.length].focus(); }
    }
    var x0 = null, y0 = null, swiped = false;
    viewer.addEventListener('pointerdown', function (e) { x0 = e.clientX; y0 = e.clientY; swiped = false; });
    viewer.addEventListener('pointerup', function (e) {
      if (x0 === null) return;
      var dx = e.clientX - x0, dy = e.clientY - y0; x0 = null;
      if (Math.abs(dy) > 90 && Math.abs(dy) > Math.abs(dx)) { swiped = true; shut(); }
      else if (Math.abs(dx) > 50) { swiped = true; step(dx < 0 ? 1 : -1); }
    });
    viewer.addEventListener('click', function (e) { if (e.target === viewer && !swiped) shut(); });
    close.addEventListener('click', shut); prev.addEventListener('click', function () { step(-1); }); next.addEventListener('click', function () { step(1); });
    [prev, next, close, count].forEach(function (n) { viewer.appendChild(n); });
    show(k); document.body.appendChild(viewer); document.body.style.overflow = 'hidden';
    document.addEventListener('keydown', keys, true); close.focus({ preventScroll: true });
  }

  document.addEventListener('click', function (e) {
    var a = e.target.closest && e.target.closest('a.msg__img, a.msg__e2e-img');
    if (!a || !a.href || e.ctrlKey || e.metaKey || e.shiftKey) return;
    e.preventDefault();
    openViewer(a, $$('a.msg__img, a.msg__e2e-img', a.closest('.msg')));
  });

  /* ---------- Chats open at the newest message, also when photos load late ---------- */
  var chat = $('[data-messages]');
  if (chat) {
    var follow = true, down = function () { if (follow) chat.scrollTop = chat.scrollHeight; };
    ['wheel', 'touchmove', 'mousedown', 'keydown'].forEach(function (t) { chat.addEventListener(t, function () { follow = false; }, { passive: true }); });
    chat.addEventListener('load', down, true); window.addEventListener('load', down); down();
    // the reply bar or the keyboard makes the chat shorter: stay at the newest message
    var low = true;
    chat.addEventListener('scroll', function () { low = chat.scrollHeight - chat.scrollTop - chat.clientHeight < 80; }, { passive: true });
    if ('ResizeObserver' in window) new ResizeObserver(function () { if (low) chat.scrollTop = chat.scrollHeight; }).observe(chat);
  }

  /* ---------- Phones: hold a message for its menu, swipe right to reply ---------- */
  if (chat && matchMedia('(hover: none)').matches) {
    root.classList.add('touch');
    var held = null, hold = 0, sx = 0, sy = 0, moved = 0, mark = null, eatClick = 0;
    var letGo = function () {
      clearTimeout(hold);
      if (!held) return;
      held.classList.remove('is-held', 'is-dragging'); $('.msg__stack', held).style.transform = '';
      if (mark) { mark.remove(); mark = null; }
      held = null; moved = 0;
    };
    chat.addEventListener('touchstart', function (e) {
      letGo();
      var m = e.target.closest('.msg');
      if (!m || e.touches.length > 1 || e.target.closest('.msg__menu, .msg__edit, video, audio, button') || !$('.msg__menu', m)) return;
      held = m; sx = e.touches[0].clientX; sy = e.touches[0].clientY;
      hold = setTimeout(function () {
        m.classList.add('is-held'); if (navigator.vibrate) navigator.vibrate(12);
        eatClick = Date.now(); $('.msg__menu', m).open = true;
      }, 420);
    }, { passive: true });
    chat.addEventListener('touchmove', function (e) {
      if (!held) return;
      var dx = e.touches[0].clientX - sx, dy = e.touches[0].clientY - sy;
      if (Math.abs(dx) > 9 || Math.abs(dy) > 9) clearTimeout(hold);
      if (held.classList.contains('is-held')) return;
      if (!moved && (sx < 28 || dx < 12 || Math.abs(dy) > dx)) { if (Math.abs(dy) > 12) letGo(); return; }
      moved = Math.max(0, Math.min(72, (dx - 12) * 0.7));
      if (!mark) { mark = el('span', 'msg__swipe'); mark.innerHTML = svg('M9 15 4 10l5-5M4 10h9a7 7 0 0 1 7 7v2'); held.appendChild(mark); held.classList.add('is-dragging'); }
      $('.msg__stack', held).style.transform = 'translateX(' + moved + 'px)'; mark.style.opacity = moved / 56;
    }, { passive: true });
    chat.addEventListener('touchend', function () {
      if (held && held.classList.contains('is-held')) eatClick = Date.now();
      var reply = held && moved > 52 ? $('[data-msg-reply]', held) : null;
      letGo(); if (reply) reply.click();
    });
    chat.addEventListener('touchcancel', letGo);
    chat.addEventListener('contextmenu', function (e) { if (e.target.closest('.msg')) e.preventDefault(); });
    // lifting the finger must not close the menu that has just opened, or follow a link under it
    document.addEventListener('click', function (e) {
      if (Date.now() - eatClick < 350 && !e.target.closest('.msg__menu')) { e.preventDefault(); e.stopPropagation(); }
    }, true);
  }

  /* ---------- Older posts load as you reach the end ---------- */
  var more = $('[data-autoload]');
  if (more && 'IntersectionObserver' in window) {
    var io = new IntersectionObserver(function (en) {
      if (!document.contains(more)) { io.disconnect(); return; }
      if (en[0].isIntersecting && !more.disabled) more.click();
    }, { rootMargin: '700px 0px' });
    io.observe(more);
  }

  /* ---------- Tapping Home while on Home goes back to the top ---------- */
  if (location.pathname === '/feed') $$('.tabbar a[href$="/feed"], .nav__link[href$="/feed"]').forEach(function (a) {
    a.addEventListener('click', function (e) { if (scrollY > 400) { e.preventDefault(); scrollTo({ top: 0, behavior: 'smooth' }); } });
  });

  /* ---------- The phone's own bar above the page takes the page's colour ---------- */
  function paintBar() {
    var c = getComputedStyle(document.body).getPropertyValue('--bar').trim();
    if (c) $$('meta[name="theme-color"]').forEach(function (m) { m.content = c; });
  }
  paintBar();

  /* ---------- Settings → Appearance ---------- */
  function read(k, d) { try { return localStorage.getItem(k) || d; } catch (e) { return d; } }
  var light = matchMedia('(prefers-color-scheme: light)');
  function applyLook() {
    var t = read('emc-theme', 'dark'), z = read('emc-size', 'm');
    root.dataset.theme = t === 'system' ? (light.matches ? 'light' : 'dark') : (t === 'light' ? 'light' : 'dark');
    if (z === 's' || z === 'l') root.dataset.size = z; else delete root.dataset.size;
    paintBar();
  }
  $$('[data-pref]').forEach(function (r) {
    var key = r.getAttribute('data-pref');
    r.checked = r.value === read(key, key === 'emc-theme' ? 'dark' : 'm');
    r.addEventListener('change', function () { try { localStorage.setItem(key, r.value); } catch (e) {} applyLook(); });
  });
  if (light.addEventListener) light.addEventListener('change', function () { if (read('emc-theme') === 'system') applyLook(); });

  /* ---------- Small jobs the page's own security policy won't allow inline ---------- */
  document.addEventListener('submit', function (e) {
    var q = e.target.getAttribute && e.target.getAttribute('data-confirm-submit');
    if (q && !confirm(q)) e.preventDefault();
  });
  document.addEventListener('change', function (e) {
    if (e.target.matches && e.target.matches('[data-submit-on-pick]') && e.target.files.length) e.target.form.requestSubmit();
  });

  /* ---------- Search inside your list of chats ---------- */
  var filter = $('[data-thread-filter]');
  if (filter) filter.addEventListener('input', function () {
    var q = filter.value.trim().toLowerCase();
    $$('.threads .threadrow:not(.threadrow--requests)').forEach(function (row) {
      row.hidden = q !== '' && ($('strong', row).textContent || '').toLowerCase().indexOf(q) < 0;
    });
  });
})();
