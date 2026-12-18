// Màn hình chờ: chữ "Đồng hồ" ở giữa, đợi phông chữ + icon (và trang) tải xong rồi trượt lên và mờ dần (giống Media Player).
// Có trần thời gian để không bao giờ kẹt vì mạng chậm/lỗi tải phông.
(() => {
  const loader = document.getElementById('loading-overlay');
  if (!loader) return;
  const MIN_SHOW = 700, MAX_WAIT = 6000, t0 = performance.now();
  const fonts = document.fonts;
  const safe = p => Promise.resolve(p).catch(() => {});
  const loadFont = (spec, txt) => (fonts && fonts.load) ? safe(fonts.load(spec, txt)) : Promise.resolve();
  Promise.race([loadFont('700 48px "Google Sans Flex"', 'Đồng hồ'), new Promise(r => setTimeout(r, 600))])
    .then(() => loader.classList.add('ready'));
  const pageLoaded = new Promise(r => document.readyState === 'complete' ? r() : window.addEventListener('load', r, { once: true }));
  const allReady = Promise.all([
    pageLoaded,
    loadFont('400 24px "Google Sans Flex"', 'Aa'),
    loadFont('700 24px "Google Sans Flex"', 'Aa'),
    loadFont('24px "Material Symbols Rounded"', 'alarm timer schedule settings'),
    fonts && fonts.ready ? safe(fonts.ready) : Promise.resolve()
  ]);
  let hidden = false;
  const hideLoading = () => {
    if (hidden) return; hidden = true;
    loader.classList.add('ready');
    setTimeout(() => {
      loader.classList.add('fin');
      loader.classList.add('done');
      setTimeout(() => {
        loader.style.visibility = 'hidden';
        try { loader.hidePopover(); } catch (e) {}
        document.documentElement.classList.remove('lo-active');
      }, 1300);
    }, Math.max(0, MIN_SHOW - (performance.now() - t0)));
  };
  Promise.race([allReady, new Promise(r => setTimeout(r, MAX_WAIT))]).then(hideLoading);
})();
