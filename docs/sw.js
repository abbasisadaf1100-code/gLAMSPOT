const CACHE="glamspot-shell-v5";
const ASSETS=["./","./index.html","./style.css","./app.js","./model.js","./config.js","./auth.js","./live.js","./marketplace.js","./media.js","./manifest.webmanifest","./assets/icon-180.png","./assets/icon-192.png","./assets/icon-512.png","./assets/salon.jpg","./assets/bridal.jpg","./assets/spa.jpg","./assets/nails.jpg"];
self.addEventListener("install",event=>event.waitUntil(caches.open(CACHE).then(cache=>cache.addAll(ASSETS))));
self.addEventListener("activate",event=>event.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k.startsWith("glamspot-shell-")&&k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
self.addEventListener("fetch",event=>{
  const url=new URL(event.request.url);
  if(event.request.method!=="GET"||url.origin!==self.location.origin||url.pathname.startsWith("/__/"))return;
  const inScope=url.href.startsWith(self.registration.scope);
  if(!inScope)return;
  if(event.request.mode==="navigate"){event.respondWith(fetch(event.request).catch(()=>caches.match("./index.html")));return;}
  if(url.href===new URL("./config.js",self.registration.scope).href){event.respondWith(fetch(event.request,{cache:"no-store"}).catch(()=>caches.match(event.request)));return;}
  if(!ASSETS.some(asset=>new URL(asset,self.registration.scope).href===url.href))return;
  event.respondWith(caches.match(event.request).then(cached=>cached||fetch(event.request)));
});
