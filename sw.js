const CACHE_PREFIX = 'clock-';
const CACHE_VERSION = 'v2026_12_20_alarm_thin_timer_round';
const SHELL_CACHE = `${CACHE_PREFIX}shell-${CACHE_VERSION}`;
const RUNTIME_CACHE = `${CACHE_PREFIX}runtime`;
const RUNTIME_OLD_PREFIX = `${CACHE_PREFIX}runtime-`;

const APP_SHELL = [
  './',
  './index.html',
  './css/app.css',
  './css/fonts/gsf-latin.woff2',
  './css/fonts/gsf-latin-ext.woff2',
  './css/fonts/gsf-vietnamese.woff2',
  './js/00-splash.js',
  './js/24-m3e-loader.js',
  './js/01-i18n.js',
  './js/02-alarm.js',
  './js/06-android-bridge.js'
];

const CDN_HOSTS = new Set([
  'fonts.googleapis.com',
  'fonts.gstatic.com',
  'esm.run',
  'cdn.jsdelivr.net',
  'unpkg.com',
  'tuanphong3108.github.io'
]);

const FONT_CSS_PRECACHE = [
  'https://fonts.googleapis.com/css2?family=Google+Sans+Flex:wght@100..1000&display=swap',
  'https://fonts.googleapis.com/css2?family=Google+Sans+Flex:wght,ROND@100..1000,0..100&display=swap',
  'https://fonts.googleapis.com/css2?family=Material+Symbols+Rounded:opsz,wght,FILL,GRAD@20..48,100..700,0..1,-50..200'
];

const CACHEABLE_DESTINATIONS = new Set(['script', 'style', 'font', 'image', 'worker']);

self.addEventListener('install', event => {
  event.waitUntil((async () => {
    const cache = await caches.open(SHELL_CACHE);
    await cache.addAll(APP_SHELL.map(u => new Request(u, { cache: 'reload' })));
    const rt = await caches.open(RUNTIME_CACHE);
    await Promise.all(FONT_CSS_PRECACHE.map(async (url) => {
      try {
        const res = await fetch(url, { mode: 'cors' });
        if (res && res.ok) {
          const txt = await res.clone().text();
          await rt.put(url, res);
          const urls = Array.from(new Set((txt.match(/https:\/\/fonts\.gstatic\.com\/[^)'"\s]+/g) || [])));
          await Promise.all(urls.map(u =>
            rt.match(u).then(h => h || fetch(u, { mode: 'cors' }).then(r => r.ok && rt.put(u, r))).catch(() => {})
          ));
          return;
        }
      } catch (e) {}
      try {
        const res = await fetch(new Request(url, { mode: 'no-cors' }));
        await rt.put(url, res);
      } catch (e) {}
    }));
    await self.skipWaiting();
  })());
});

self.addEventListener('activate', event => {
  event.waitUntil((async () => {
    const cacheNames = await caches.keys();
    try {
      const rt = await caches.open(RUNTIME_CACHE);
      for (const name of cacheNames.filter(n => n.startsWith(RUNTIME_OLD_PREFIX))) {
        const oc = await caches.open(name);
        for (const req of await oc.keys()) {
          if (!(await rt.match(req))) {
            const r = await oc.match(req);
            if (r) await rt.put(req, r);
          }
        }
      }
    } catch (e) {}
    await Promise.all(cacheNames
      .filter(name => name.startsWith(CACHE_PREFIX) && name !== SHELL_CACHE && name !== RUNTIME_CACHE)
      .map(name => caches.delete(name)));
    try {
      const rt = await caches.open(RUNTIME_CACHE);
      const scopeOrigin = new URL(self.registration.scope).origin;
      for (const req of await rt.keys()) {
        if (new URL(req.url).origin === scopeOrigin) await rt.delete(req);
      }
    } catch (e) {}
    await self.clients.claim();
    const clients = await self.clients.matchAll({ type: 'window', includeUncontrolled: true });
    for (const c of clients) {
      try { c.postMessage({ type: 'SW_UPDATED', version: CACHE_VERSION }); } catch (e) {}
    }
  })());
});

self.addEventListener('fetch', event => {
  const request = event.request;
  if (request.method !== 'GET' || request.headers.has('range')) return;
  const requestUrl = new URL(request.url);
  const scopeUrl = new URL(self.registration.scope);
  const isSameOrigin = requestUrl.origin === scopeUrl.origin;

  if (request.mode === 'navigate' && isSameOrigin) {
    event.respondWith(staleWhileRevalidateNavigation(request));
    return;
  }

  const isAllowedCdn = !isSameOrigin && CDN_HOSTS.has(requestUrl.hostname);
  const isModuleCdn = isAllowedCdn && (requestUrl.hostname === 'esm.run' || requestUrl.hostname === 'cdn.jsdelivr.net');
  if ((!CACHEABLE_DESTINATIONS.has(request.destination) && !isModuleCdn) || (!isSameOrigin && !isAllowedCdn)) return;

  if (isSameOrigin) event.respondWith(staleWhileRevalidateAsset(request));
  else event.respondWith(cacheFirstAsset(request));
});

async function staleWhileRevalidateNavigation(request) {
  const shellCache = await caches.open(SHELL_CACHE);
  const cachedPage = (await shellCache.match(request)) || (await shellCache.match(request, { ignoreSearch: true }))
    || (await caches.match(request)) || (await caches.match(request, { ignoreSearch: true }));
  const networkPromise = fetch(request, { cache: 'no-cache' }).then(async (response) => {
    if (response && response.ok) await shellCache.put(request, response.clone());
    return response;
  }).catch(() => null);

  if (cachedPage) { eventOrBackground(networkPromise); return cachedPage; }
  const indexUrl = new URL('./index.html', self.registration.scope);
  const cachedIndex = await caches.match(indexUrl.href, { ignoreSearch: true });
  const networkResponse = cachedIndex
    ? await Promise.race([networkPromise, new Promise(r => setTimeout(() => r(null), 4000))])
    : await networkPromise;
  if (networkResponse) return networkResponse;
  if (cachedIndex) { eventOrBackground(networkPromise); return cachedIndex; }
  return new Response('Bạn đang offline và trang này chưa được lưu trên thiết bị.', {
    status: 503, statusText: 'Offline', headers: { 'Content-Type': 'text/plain; charset=utf-8' }
  });
}

async function staleWhileRevalidateAsset(request) {
  const shellCache = await caches.open(SHELL_CACHE);
  const cachedResponse = (await shellCache.match(request)) || (await caches.match(request));
  const fetchPromise = fetch(request, isSameOrigin_(request) ? { cache: 'no-cache' } : undefined).then(async (response) => {
    if (response && response.ok && (response.type === 'basic' || response.type === 'cors')) {
      const targetCache = isSameOrigin_(request) ? shellCache : await caches.open(RUNTIME_CACHE);
      await targetCache.put(request, response.clone());
    }
    return response;
  }).catch(() => null);
  if (cachedResponse) { eventOrBackground(fetchPromise); return cachedResponse; }
  const networkResponse = await fetchPromise;
  return networkResponse || Response.error();
}

async function cacheFirstAsset(request) {
  const cachedResponse = await caches.match(request);
  if (cachedResponse) return cachedResponse;
  try {
    const response = await fetch(request);
    const isCdn = CDN_HOSTS.has(new URL(request.url).hostname);
    const cacheable = (response.ok && (response.type === 'basic' || response.type === 'cors')) || (isCdn && response.type === 'opaque');
    if (cacheable) {
      const runtimeCache = await caches.open(RUNTIME_CACHE);
      await runtimeCache.put(request, response.clone());
    }
    return response;
  } catch (e) { return Response.error(); }
}

function eventOrBackground(promise) { try { promise.catch(() => {}); } catch (e) {} }
function isSameOrigin_(req) { try { return new URL(req.url).origin === new URL(self.registration.scope).origin; } catch (e) { return false; } }
