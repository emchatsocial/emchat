/* Install buttons. Chrome and Edge can install the site as an app: they tell the page, and the
   button then opens their own install window. In other browsers the button leads to the steps
   on /download. */
(function () {
  'use strict';
  var offer = null;

  /* An iPad says it is a Mac, but a Mac has no touch screen. */
  if (/Macintosh/.test(navigator.userAgent) && navigator.maxTouchPoints > 1) {
    var button = document.querySelector('[data-ipad]'), list = document.querySelector('.dl__list');
    if (button) { button.querySelector('span').textContent = button.dataset.ipad; button.pathname = '/download/iphone'; }
    button = document.querySelector('.px-get [data-install]');
    if (button) button.pathname = '/download/iphone';
    if (list) {
      list.querySelector('.is-this').classList.remove('is-this');
      list.prepend(list.querySelector('#iphone'));
      list.firstElementChild.classList.add('is-this');
    }
  }

  function can(yes) { document.documentElement.classList.toggle('can-install', yes); }
  addEventListener('beforeinstallprompt', function (e) {
    if (!document.querySelector('[data-install]')) return;
    e.preventDefault();
    offer = e;
    can(true);
  });
  document.addEventListener('click', function (e) {
    if (!offer || !e.target.closest('[data-install]')) return;
    e.preventDefault();
    offer.prompt();
    offer = null;   /* works once; the browser offers it again if it can */
    can(false);
  });
})();