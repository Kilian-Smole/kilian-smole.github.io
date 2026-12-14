// Daumen-Chaos: speichert alle Dateien, damit das Spiel offline läuft
const CACHE = 'daumen-chaos-v11';
const FILES = [
  "./",
  "index.html",
  "peerjs.min.js",
  "manifest.webmanifest",
  "icons/icon-192.png",
  "icons/icon-512.png",
  "icons/icon-maskable-512.png",
  "fonts/LilitaOne-400-latin-ext.woff2",
  "fonts/LilitaOne-400-latin.woff2",
  "fonts/Nunito-600-latin-ext.woff2",
  "fonts/Nunito-600-latin.woff2",
  "fonts/Nunito-800-latin-ext.woff2",
  "fonts/Nunito-800-latin.woff2"
];
self.addEventListener('install', (e) => {
  e.waitUntil(caches.open(CACHE).then((c) => c.addAll(FILES)).then(() => self.skipWaiting()));
});
self.addEventListener('activate', (e) => {
  e.waitUntil(caches.keys().then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener('fetch', (e) => {
  if (e.request.method !== 'GET') return;
  // Die anderen Spiele hier laden immer frisch aus dem Netz
  if (/^\/(erntefeld|laternenflug)\//.test(new URL(e.request.url).pathname)) return;
  e.respondWith(caches.match(e.request, { ignoreSearch: true }).then((hit) => hit || fetch(e.request).then((res) => {
    const copy = res.clone();
    caches.open(CACHE).then((c) => c.put(e.request, copy));
    return res;
  }).catch(() => caches.match('index.html'))));
});
