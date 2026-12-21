import {useEffect,useRef,useState} from 'react';

let pending, readyUntil=0, retryDelay=4500;
export function checkReady(){
  if(!import.meta.env.PROD || readyUntil>Date.now())return Promise.resolve(true);
  if(!pending)pending=fetch((import.meta.env.VITE_API_URL||'/api')+'/health',{
    cache:'no-store',signal:AbortSignal.timeout?.(20000)
  }).then(async r=>{
    const after=Number(r.headers.get('Retry-After'));
    retryDelay=Number.isFinite(after)&&after>0?Math.min(60000,after*1000):Math.min(30000,Math.max(4500,retryDelay*1.5));
    const ok=r.ok&&(await r.json()).status==='UP';
    if(ok){readyUntil=Date.now()+60000;retryDelay=4500}
    return ok;
  }).catch(()=>{retryDelay=Math.min(30000,retryDelay*1.5);return false}).finally(()=>{pending=null});
  return pending;
}
export async function waitForService(signal){
  const start=Date.now();
  while(!signal.aborted&&Date.now()-start<180000){
    if(await checkReady())return !signal.aborted;
    if(signal.aborted||navigator.onLine===false)return false;
    await new Promise(resolve=>{
      const finish=()=>{clearTimeout(timer);signal.removeEventListener('abort',finish);resolve()};
      const timer=setTimeout(finish,retryDelay+Math.random()*1000);
      signal.addEventListener('abort',finish,{once:true});
    });
  }
  return false;
}
export function useAssessmentStartup(){
  const request=useRef(null);
  const [waiting,setWaiting]=useState(false);
  useEffect(()=>()=>request.current?.abort(),[]);
  const cancel=()=>request.current?.abort();
  async function prepare(){
    const controller=new AbortController();request.current=controller;
    const notice=setTimeout(()=>setWaiting(true),1500);
    try{
      const ready=await waitForService(controller.signal);
      if(controller.signal.aborted)return false;
      if(!ready)throw new Error('Service unavailable');
      return true;
    }finally{clearTimeout(notice);setWaiting(false);request.current=null}
  }
  return {prepare,cancel,waiting};
}
