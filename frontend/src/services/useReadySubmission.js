import {useCallback,useEffect,useRef,useState} from 'react';
import {waitForService,invalidateReadiness} from './backendReadiness';
import {submissionKey,finishSubmission} from './submissionKeys';

const prefix='vetassist.pending-submit.',ttl=15*60*1000;
function read(scope){
  try{const value=JSON.parse(sessionStorage.getItem(prefix+scope)||'null');
    if(value?.until>Date.now())return value;
    sessionStorage.removeItem(prefix+scope);
  }catch{}return null;
}
function save(scope,value){try{sessionStorage.setItem(prefix+scope,JSON.stringify(value))}catch{}}
function remove(scope){try{sessionStorage.removeItem(prefix+scope)}catch{}}
export function clearPendingSubmissions(){
  try{for(let i=sessionStorage.length-1;i>=0;i--){const k=sessionStorage.key(i);if(k?.startsWith(prefix))sessionStorage.removeItem(k)}}catch{}
}
// Only explicitly submitted messages are retained, in this tab, for at most 15 minutes.
export function useReadySubmission({scope,enabled=true,guestKey=false,send,onSuccess,onError}){
  const callbacks=useRef(null),active=useRef(null);
  callbacks.current={send,onSuccess,onError};
  const [busy,setBusy]=useState(false);
  const run=useCallback(async (payload,resume=null)=>{
    if(active.current)return;
    const controller=new AbortController();active.current=controller;setBusy(true);
    try{
      const key=resume?.key||await submissionKey(scope,payload,guestKey);
      if(controller.signal.aborted)return;
      save(scope,{payload,key,until:resume?.until||Date.now()+ttl});
      const deadline=Date.now()+300000;let retryDelay=2000;
      while(!controller.signal.aborted&&Date.now()<deadline){
        const ready=await waitForService(controller.signal,{timeoutMs:deadline-Date.now()});
        if(!ready){if(controller.signal.aborted)return;throw new Error('SERVICE_START_TIMEOUT')}
        try{
          const result=await callbacks.current.send(payload,key);
          remove(scope);finishSubmission(scope);
          if(!controller.signal.aborted)callbacks.current.onSuccess?.(result,payload);
          return;
        }catch(error){
          if(controller.signal.aborted)return;
          if(error.response ? ![502,503,504].includes(error.response.status) : !error.isAxiosError)throw error;
          invalidateReadiness();
          await new Promise(resolve=>{
            const done=()=>{clearTimeout(timer);controller.signal.removeEventListener('abort',done);resolve()};
            const timer=setTimeout(done,Math.min(retryDelay,Math.max(0,deadline-Date.now())));
            controller.signal.addEventListener('abort',done,{once:true});
          });
          retryDelay=Math.min(15000,Math.round(retryDelay*1.6));
        }
      }
      if(!controller.signal.aborted)throw new Error('SERVICE_START_TIMEOUT');
    }catch(error){
      if(!controller.signal.aborted){
        if(error.response||error.message!=='SERVICE_START_TIMEOUT'){remove(scope);finishSubmission(scope)}
        callbacks.current.onError?.(error);
      }
    }finally{if(active.current===controller){active.current=null;setBusy(false)}}
  },[scope,guestKey]);
  useEffect(()=>{
    if(!enabled)return;
    const timer=setTimeout(()=>{const saved=read(scope);if(saved)run(saved.payload,saved)},0);
    return()=>{clearTimeout(timer);active.current?.abort();active.current=null};
  },[scope,enabled,run]);
  const cancel=()=>{active.current?.abort();active.current=null;remove(scope);finishSubmission(scope);setBusy(false)};
  return {run,busy,cancel};
}
