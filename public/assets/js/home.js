/* Used by the homepage and by sign-in (which only has the sky). Homepage demo: encrypts what the visitor types with AES-256-GCM, shows the
   encrypted text, then decrypts it on the other side. Runs entirely in this
   page: nothing typed here is sent or stored anywhere. */
(function () {
  'use strict';
  var demo = document.querySelector('[data-demo]');
  if (!demo || !window.crypto || !crypto.subtle) return;

  var input = demo.querySelector('[data-demo-input]');
  var button = demo.querySelector('[data-demo-send]');
  var mine = demo.querySelector('[data-demo-mine]');
  var theirs = demo.querySelector('[data-demo-theirs]');
  var stored = demo.querySelector('[data-demo-stored]');
  var calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var CHARS = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/';
  var touched = false, busy = false;

  function wait(ms) { return new Promise(function (r) { setTimeout(r, calm ? 0 : ms); }); }

  function add(list, tag, cls, text, keep) {
    var el = document.createElement(tag);
    el.className = cls;
    el.textContent = text;
    list.appendChild(el);
    while (list.children.length > keep) list.removeChild(list.firstElementChild);
    return el;
  }

  function toBase64(bytes) {
    var s = '';
    bytes.forEach(function (b) { s += String.fromCharCode(b); });
    return btoa(s);
  }

  /* Settle from random characters into the real encrypted text. */
  function settle(el, text) {
    if (calm) { el.textContent = text; return Promise.resolve(); }
    return new Promise(function (done) {
      var step = 0, steps = 14;
      var timer = setInterval(function () {
        step++;
        var fixed = Math.floor(text.length * step / steps), out = text.slice(0, fixed);
        for (var i = fixed; i < text.length; i++) out += CHARS[Math.floor(Math.random() * CHARS.length)];
        el.textContent = out;
        if (step >= steps) { clearInterval(timer); el.textContent = text; done(); }
      }, 40);
    });
  }

  async function send(text) {
    if (busy || !text) return false;
    busy = true;
    button.disabled = true;
    try {
      var key = await crypto.subtle.generateKey({ name: 'AES-GCM', length: 256 }, false, ['encrypt', 'decrypt']);
      var iv = crypto.getRandomValues(new Uint8Array(12));
      var sealed = new Uint8Array(await crypto.subtle.encrypt({ name: 'AES-GCM', iv: iv }, key, new TextEncoder().encode(text)));

      add(mine, 'p', 'px-msg px-msg--out is-new', text, 4);
      demo.dataset.leg = 'up';
      await wait(420);
      var row = add(stored, 'li', 'is-new', '', 3);
      await settle(row, toBase64(iv) + toBase64(sealed));
      demo.dataset.leg = 'down';
      await wait(420);
      var opened = await crypto.subtle.decrypt({ name: 'AES-GCM', iv: iv }, key, sealed);
      add(theirs, 'p', 'px-msg px-msg--in is-new', new TextDecoder().decode(opened), 4);
    } finally {
      delete demo.dataset.leg;
      busy = false;
      button.disabled = false;
    }
    return true;
  }

  function submit() {
    touched = true;
    var text = input.value.trim();
    if (busy || !text) { input.focus(); return; }
    input.value = '';
    send(text);
  }

  demo.classList.add('is-live');
  input.addEventListener('focus', function () { touched = true; });
  input.addEventListener('keydown', function (e) {
    if (e.key === 'Enter' && !e.isComposing) { e.preventDefault(); submit(); }
  });
  button.addEventListener('click', submit);

  /* Show it once, unless the visitor gets there first. */
  if (!calm) setTimeout(function () { if (!touched) send(T('I\'ll bring the cake')); }, 1400);
})();

/* The header is see-through over the sky at the top of the page, and solid after that. */
(function () {
  'use strict';
  var head = document.querySelector('.site-header');
  if (!head || !document.querySelector('.px-hero')) return;
  function set() { head.classList.toggle('is-over-sky', scrollY < 12); }
  set();
  addEventListener('scroll', set, { passive: true });
})();

/* Movement: the moon and stars lean towards the pointer, drift with the scroll, and
   panels slide in. Off for people who prefer less movement. */
(function () {
  'use strict';
  var root = document.querySelector('[data-home]');
  if (!root || window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
  root.classList.add('px-live');

  /* panels slide in once, and anything off screen stops moving */
  if ('IntersectionObserver' in window) {
    var seen = new IntersectionObserver(function (list) {
      var n = 0;
      list.forEach(function (e) {
        if (!e.isIntersecting) return;
        e.target.style.setProperty('--wait', (n++ * 0.07) + 's');
        e.target.classList.add('is-in');
        seen.unobserve(e.target);
      });
    }, { rootMargin: '0px 0px -3% 0px' });
    root.querySelectorAll('[data-rise]').forEach(function (el) { seen.observe(el); });
    var near = new IntersectionObserver(function (list) {
      list.forEach(function (e) { e.target.classList.toggle('px-away', !e.isIntersecting); });
    }, { rootMargin: '120px' });
    root.querySelectorAll('.px-hero,.px-try,.px-final,.px-keycard').forEach(function (el) { near.observe(el); });
  } else {
    root.querySelectorAll('[data-rise]').forEach(function (el) { el.classList.add('is-in'); });
  }

  /* the moon and the stars around it */
  var hero = root.querySelector('.px-hero') || root;
  var waiting = false, x = 0, y = 0;
  function paint() {
    waiting = false;
    hero.style.setProperty('--mx', x.toFixed(3));
    hero.style.setProperty('--my', y.toFixed(3));
    if (scrollY < innerHeight * 1.5) hero.style.setProperty('--drift', Math.round(scrollY * -0.12));
  }
  function ask() { if (!waiting) { waiting = true; requestAnimationFrame(paint); } }
  if (window.matchMedia('(hover: hover)').matches) {
    setTimeout(function () { hero.classList.add('is-tilting'); }, 2300);
    hero.addEventListener('pointermove', function (e) { x = e.clientX / innerWidth * 2 - 1; y = 1 - e.clientY / innerHeight * 2; ask(); });
    hero.addEventListener('pointerleave', function () { x = 0; y = 0; ask(); });
  }
  addEventListener('scroll', ask, { passive: true });
})();

/* The night sky: small stars that twinkle slowly, and a falling star now and
   then. On the sign-in page the stars drift down. People who prefer less movement get a still sky. */
(function () {
  'use strict';
  var canvases = [].slice.call(document.querySelectorAll('[data-sky]'));
  if (!canvases.length) return;
  var calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var TAU = Math.PI * 2, COLOURS = ['#ffffff', '#ffffff', '#dfe9ff', '#ffeedd'];

  function random(seed) {
    return function () { seed = (seed * 16807) % 2147483647; return (seed - 1) / 2147483646; };
  }

  var pointerX = 0, pointerY = 0, leanX = 0, leanY = 0;

  function Sky(canvas, index) {
    var ctx = canvas.getContext('2d'), w = 0, h = 0, stars = [], quiet = [], moon = null, meteors = [], shown = 0, alive = canvas.dataset.sky === 'alive', nextMeteor = alive ? 1500 : 6000 + index * 5000;
    this.size = function () {
      var nw = canvas.clientWidth, nh = canvas.clientHeight, dpr = Math.min(2, window.devicePixelRatio || 1);
      if (!nw || !nh || (nw === w && nh === h)) return;
      w = nw; h = nh;
      canvas.width = Math.round(w * dpr); canvas.height = Math.round(h * dpr);
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      var r = random(4711 + index * 97), count = Math.min(340, Math.round(w * h / 3800));
      stars = [];
      for (var i = 0; i < count; i++) {
        var depth = Math.pow(r(), alive ? 5 : 3);   /* mostly faint ones, a few bright */
        stars.push({ x: r() * w, y: r() * h, depth: .3 + depth * .7, r: alive ? .4 + depth * .95 : .42 + depth * .82, a: alive ? .24 + depth * .76 : .3 + depth * .7,
          speed: .0004 + r() * .0009, phase: r() * TAU, colour: COLOURS[Math.floor(r() * COLOURS.length)] });
      }
      /* stars dim behind text, so it stays easy to read */
      var box = canvas.getBoundingClientRect();
      quiet = [].map.call(canvas.parentNode.querySelectorAll('.px-hero__text > :not(.px-moon), .auth__side > :not(.px-moon), .auth__card, .auth__legal, .auth__logo, .langs--auth, .px-head > *, .px-strip, .px-demo__note, .px-final h2, .px-final p'), function (el) {
        var q = el.getBoundingClientRect();
        return [q.left - box.left - 14, q.top - box.top - 8, q.right - box.left + 14, q.bottom - box.top + 8];
      });
      /* no stars in front of the moon's dark side */
      var disc = canvas.parentNode.querySelector('.px-moon');
      moon = disc && disc.offsetWidth ? { x: disc.offsetWidth / 2, y: disc.offsetHeight / 2, r: disc.offsetWidth * .56 } : null;
      for (var at = disc; moon && at && at !== canvas.parentNode; at = at.offsetParent) { moon.x += at.offsetLeft; moon.y += at.offsetTop; }
      this.draw(shown);   /* the same moment again, so nothing jumps when the window changes size */
    };

    /* how much of a light may show here: little behind text, nothing on the moon, with soft edges */
    function openSky(x, y) {
      var much = 1;
      quiet.forEach(function (q) {
        var d = Math.max(q[0] - x, x - q[2], q[1] - y, y - q[3]);
        if (d < 24) much = Math.min(much, d <= 0 ? .25 : .25 + .75 * d / 24);
      });
      return moon ? much * Math.max(0, Math.min(1, (Math.hypot(x - moon.x, y - moon.y) - moon.r) / 16)) : much;
    }

    function drawStar(s, t) {
      var x = (s.x - (alive ? 0 : t * .0016 * s.depth) + leanX * 10 * s.depth) % w, y = s.y + leanY * 7 * s.depth;
      if (x < 0) x += w;
      if (alive) y = ((y + t * .013 * s.depth) % h + h) % h;
      /* on the sign-in page they flicker unevenly, as real stars do */
      var beat = calm ? .85 : alive ? .78 + .22 * Math.sin(t * s.speed * 4 + s.phase) * Math.sin(t * s.speed * 1.3 + s.phase * 2.1) : .72 + .28 * Math.sin(t * s.speed + s.phase);
      ctx.globalAlpha = s.a * beat * openSky(x, y); ctx.fillStyle = s.colour;
      ctx.beginPath(); ctx.arc(x, y, s.r, 0, TAU); ctx.fill();
      ctx.globalAlpha = 1;
    }

    /* a falling star: near ones are longer and brighter, and none crosses the moon */
    function newMeteor(t) {
      for (var i = 0; i < 12; i++) {
        var near = .6 + Math.random() * .4, steep = 1 + Math.random() * .28, tall = Math.max(.8, Math.min(1.6, h / 800)), way = h * (.3 + Math.random() * .25);
        var m = { start: t, time: 750 + Math.random() * 500, near: near, len: (120 + Math.random() * 120) * near * tall, dx: -Math.cos(steep), dy: Math.sin(steep), way: way,
          x: w * (.06 + Math.random() * .98), y: h * (-.04 + Math.random() * .3) };
        if (!moon) return m;
        var along = Math.max(-m.len, Math.min(way, (moon.x - m.x) * m.dx + (moon.y - m.y) * m.dy));
        if (Math.hypot(m.x + m.dx * along - moon.x, m.y + m.dy * along - moon.y) > moon.r * 1.35) return m;
      }
      return null;
    }

    /* a thin streak that narrows to nothing, brightest shortly before the middle of its way */
    function drawMeteor(m, t) {
      var p = (t - m.start) / m.time, x = m.x + m.dx * m.way * p, y = m.y + m.dy * m.way * p, tail = m.len * Math.min(1, p * 2.2), half = .85 * m.near;
      var bx = x - m.dx * tail, by = y - m.dy * tail, fade = Math.sin(Math.PI * Math.pow(p, .75)) * m.near * (.3 + .7 * openSky(x, y)), g = ctx.createLinearGradient(x, y, bx, by);
      g.addColorStop(0, 'rgba(255,255,255,' + fade * .95 + ')'); g.addColorStop(.18, 'rgba(232,240,255,' + fade * .6 + ')'); g.addColorStop(.55, 'rgba(206,222,255,' + fade * .2 + ')'); g.addColorStop(1, 'rgba(190,212,255,0)');
      ctx.fillStyle = g; ctx.beginPath();
      ctx.moveTo(x - m.dy * half, y + m.dx * half); ctx.lineTo(x + m.dy * half, y - m.dx * half); ctx.lineTo(bx, by);
      ctx.fill();
    }
    this.draw = function (t) {
      shown = t;
      ctx.clearRect(0, 0, w, h);
      stars.forEach(function (s) { drawStar(s, t); });
      if (calm) return;
      if (t > nextMeteor && meteors.length < 3) {
        var fresh = newMeteor(t);
        if (fresh) meteors.push(fresh);
        nextMeteor = t + (alive ? 2600 + Math.random() * 3800 : 14000 + Math.random() * 14000);
      }
      meteors = meteors.filter(function (m) { return t - m.start < m.time; });
      meteors.forEach(function (m) { drawMeteor(m, t); });
    };
    this.near = !('IntersectionObserver' in window);
    this.canvas = canvas;
    this.size();
  }

  var skies = canvases.map(function (c, i) { return new Sky(c, i); });
  addEventListener('resize', function () { skies.forEach(function (s) { s.size(); }); });
  if ('ResizeObserver' in window) {
    var grown = new ResizeObserver(function () { skies.forEach(function (s) { s.size(); }); });
    canvases.forEach(function (c) { grown.observe(c); });
  }
  if (calm) return;

  var running = false, before = 0, light = window.matchMedia('(pointer: coarse)').matches;
  function tick(t) {
    var near = skies.filter(function (s) { return s.near; });
    if (!near.length || document.hidden) { running = false; return; }
    requestAnimationFrame(tick);
    if (light && t - before < 30) return;   /* half the frames on phones, to spare the battery */
    before = t;
    leanX += (pointerX - leanX) * .06; leanY += (pointerY - leanY) * .06;
    near.forEach(function (s) { s.draw(t); });
  }
  function start() { if (!running) { running = true; requestAnimationFrame(tick); } }
  if ('IntersectionObserver' in window) {
    var watch = new IntersectionObserver(function (list) {
      list.forEach(function (e) { skies.forEach(function (s) { if (s.canvas === e.target) s.near = e.isIntersecting; }); });
      start();
    }, { rootMargin: '80px' });
    canvases.forEach(function (c) { watch.observe(c); });
  }
  document.addEventListener('visibilitychange', start);
  addEventListener('pointermove', function (e) {
    if (e.pointerType === 'touch') return;
    pointerX = e.clientX / innerWidth * -2 + 1; pointerY = e.clientY / innerHeight * -2 + 1;
  }, { passive: true });
  start();
})();
