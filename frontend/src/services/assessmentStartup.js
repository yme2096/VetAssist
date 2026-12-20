import {useEffect,useRef,useState} from 'react';
// A cold, sleeping API can fail the first POST. Retry only public readiness GETs.
// A failed or ambiguous write is never replayed. No background keep-alive.
let pending,readyUntil=0;
export function checkReady(){
  if(!import.meta.env.PROD || readyUntil>Date.now())return Promise.resolve(true);
  if(!pending)pending=fetch((import.meta.env.VITE_API_URL||'http://localhost:8080/api')+'/health',
    {cache:'no-store',signal:AbortSignal.timeout?.(14000)})
    .then(async r=>r.ok && (await r.json()).status==='UP')
    .then(ok=>{if(ok)readyUntil=Date.now()+60000;return ok})
    .catch(()=>false).finally(()=>{pending=null});
  return pending;
}
export async function waitForService(signal){
  const start=Date.now();
  while(!signal.aborted && Date.now()-start<180000){
    if(await checkReady())return !signal.aborted;
    if(signal.aborted)return false;
    await new Promise(resolve=>setTimeout(resolve,4500));
  }
  return false;
}

export function useAssessmentStartup(){
  const request=useRef(null);
  const [waiting,setWaiting]=useState(false);
  useEffect(()=>{checkReady();return()=>request.current?.abort()},[]);
  const cancel=()=>request.current?.abort();
  async function prepare(){
    const controller=new AbortController();
    request.current=controller;
    const notice=setTimeout(()=>setWaiting(true),1500);
    try{
      const ready=await Promise.race([waitForService(controller.signal),new Promise(resolve=>
        controller.signal.addEventListener('abort',()=>resolve(false),{once:true}))]);
      if(controller.signal.aborted)return false;
      if(!ready)throw new Error('Service unavailable');
      return true;
    }finally{clearTimeout(notice);setWaiting(false);request.current=null}
  }
  return {prepare,cancel,waiting};
}
