const CACHE = 'jarvis-offline-v1';
const PAGE = './';

self.addEventListener('install', event => {
  event.waitUntil(
    caches.open(CACHE)
      .then(cache => cache.add(new Request(PAGE, {cache: 'reload'})))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', event => {
  event.waitUntil(self.clients.claim());
});

/* Network first (gets updates), saved copy when offline or very slow */
self.addEventListener('fetch', event => {
  const request = event.request;
  if (request.method !== 'GET' || request.mode !== 'navigate') return;

  event.respondWith((async () => {
    const cache = await caches.open(CACHE);
    const network = fetch(request).then(response => {
      if (response.ok) cache.put(PAGE, response.clone());
      return response;
    });
    const timeout = new Promise((resolve, reject) => setTimeout(reject, 4000));

    try {
      return await Promise.race([network, timeout]);
    } catch (error) {
      return (await cache.match(PAGE)) || network;
    }
  })());
});
