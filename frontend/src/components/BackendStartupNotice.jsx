import {useEffect,useState} from 'react';
import {useLanguage} from '../context/LanguageContext';
import {waitForService} from '../services/backendReadiness';
export default function BackendStartupNotice(){
  const {language}=useLanguage(),te=language==='te';
  const [state,setState]=useState('checking'),[attempt,setAttempt]=useState(0);
  useEffect(()=>{
    const controller=new AbortController();
    setState('checking');
    const timer=setTimeout(()=>setState('starting'),1800);
    waitForService(controller.signal).then(ok=>{
      if(!controller.signal.aborted)setState(ok?'ready':'unavailable');
    }).finally(()=>clearTimeout(timer));
    return()=>{controller.abort();clearTimeout(timer)};
  },[attempt]);
  if(state==='ready'||state==='checking')return null;
  return <div className="notice" role="status" aria-live="polite">
    {state==='starting'?(te?'సేవ ప్రారంభమవుతోంది. దీనికి కొన్ని నిమిషాలు పట్టవచ్చు. అత్యవసర హెచ్చరికలు వెంటనే అందుబాటులో ఉన్నాయి.':'The service is starting. This can take a few minutes. Emergency warnings are available immediately.'):
      <>{te?'సేవకు కనెక్ట్ కాలేకపోయాం.':'The service could not be reached.'} <button className="button secondary" onClick={()=>setAttempt(n=>n+1)}>{te?'మళ్లీ ప్రయత్నించండి':'Retry connection'}</button></>}
  </div>;
}
