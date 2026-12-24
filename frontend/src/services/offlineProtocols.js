const KEY='vetassist.public-protocols.v2';
const MAX_AGE=6*60*60*1000;
let pending, lastAttempt=0, unavailable=false;
const listeners=new Set();
const notify=()=>listeners.forEach(fn=>fn());
export const subscribeProtocols=fn=>{listeners.add(fn);return()=>listeners.delete(fn)};
export const protocolServiceUnavailable=()=>unavailable||globalThis.navigator?.onLine===false;
export function markProtocolUnavailable(){unavailable=true;notify()}
const storage=()=>{try{return globalThis.localStorage}catch{return null}};
export function validCatalog(value, now=Date.now()){
  const issued=Date.parse(value?.issuedAt), expires=Date.parse(value?.expiresAt);
  return Number.isFinite(issued)&&Number.isFinite(expires)&&issued<=now&&expires>now
    &&expires-issued<=MAX_AGE+1000&&now-issued<MAX_AGE&&Array.isArray(value.entries);
}
export function readProtocols(now=Date.now()){
  try{const value=JSON.parse(storage()?.getItem(KEY)||'null');
    if(validCatalog(value,now))return value.entries;
    storage()?.removeItem(KEY);
  }catch{} return [];
}
export function matchingProtocols(entries,keys,species,language){
  return entries.filter(p=>keys.includes(p.topic)&&p.species?.toLowerCase()===species?.toLowerCase()
    &&p.language===language&&p.id&&p.version&&p.reviewedAt&&p.instructions&&p.contraindications&&p.restrictions
    &&Array.isArray(p.sources)&&p.sources.length&&p.sources.every(s=>{try{return new URL(s).protocol==='https:'}catch{return false}}));
}
export function refreshProtocols(force=false){
  if(pending)return pending;
  if(!force&&Date.now()-lastAttempt<10*60*1000)return Promise.resolve();
  lastAttempt=Date.now();
  pending=fetch((import.meta.env.VITE_API_URL||'/api')+'/emergency-protocols/catalog',{
    cache:'no-store',credentials:'omit',signal:AbortSignal.timeout?.(20000)
  }).then(async response=>{
    if(!response.ok)throw new Error('Unavailable');
    const value=await response.json();
    if(!validCatalog(value))throw new Error('Invalid catalog');
    // An empty successful response also removes previously published versions.
    try{storage()?.setItem(KEY,JSON.stringify(value))}catch{}
    unavailable=false;
  }).catch(()=>{unavailable=true}).finally(()=>{pending=null;notify()});
  return pending;
}
export function startOfflineSupport(){
  if(!import.meta.env.PROD)return;
  refreshProtocols();
  const online=()=>refreshProtocols(true);
  const offline=()=>{unavailable=true;notify()};
  const visible=()=>{if(document.visibilityState==='visible')refreshProtocols()};
  document.addEventListener('visibilitychange',visible);
  window.addEventListener('online',online);
  window.addEventListener('offline',offline);
  if('serviceWorker' in navigator)navigator.serviceWorker.register('/sw.js').catch(()=>{});
  return()=>{document.removeEventListener('visibilitychange',visible);window.removeEventListener('online',online);window.removeEventListener('offline',offline)};
}
