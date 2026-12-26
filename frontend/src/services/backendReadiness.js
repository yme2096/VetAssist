const base=import.meta.env.VITE_API_URL||'http://localhost:8080/api';
let readyUntil=0, probe;
export function invalidateReadiness(){readyUntil=0}
export function checkReady(){
  if(readyUntil>Date.now())return Promise.resolve(true);
  if(!probe){
    const controller=new AbortController(), timer=setTimeout(()=>controller.abort(),12000);
    probe=fetch(base+'/health/ready',{cache:'no-store',signal:controller.signal})
      .then(async r=>{const ok=r.ok&&(await r.json()).status==='UP';if(ok)readyUntil=Date.now()+15000;return ok})
      .catch(()=>false).finally(()=>{clearTimeout(timer);probe=null});
  }
  return probe;
}
function pause(ms,signal){
  return new Promise(resolve=>{
    if(signal?.aborted)return resolve();
    const done=()=>{clearTimeout(timer);signal?.removeEventListener('abort',done);resolve()};
    const timer=setTimeout(done,ms);signal?.addEventListener('abort',done,{once:true});
  });
}
// One bounded wake-up sequence per caller. No polling continues once ready.
export async function waitForService(signal,{timeoutMs=300000,onWaiting}={}){
  const deadline=Date.now()+timeoutMs;let delay=2000;
  while(!signal?.aborted&&Date.now()<deadline){
    if(await checkReady())return !signal?.aborted;
    if(signal?.aborted||navigator.onLine===false)return false;
    onWaiting?.();
    await pause(Math.min(delay,Math.max(0,deadline-Date.now())),signal);
    delay=Math.min(15000,Math.round(delay*1.6));
  }
  return false;
}
