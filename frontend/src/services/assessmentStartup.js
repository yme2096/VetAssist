import {useEffect,useRef,useState} from 'react';
import {waitForService} from './backendReadiness';
export {waitForService} from './backendReadiness';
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
