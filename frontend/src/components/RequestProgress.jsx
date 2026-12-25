import {useEffect,useState} from 'react';

export default function RequestProgress({busy,language,consent=false}){
  const [elapsed,setElapsed]=useState(0),te=language==='te';
  useEffect(()=>{
    if(!busy){setElapsed(0);return}
    const start=Date.now(),timer=setInterval(()=>setElapsed(Date.now()-start),1000);
    return()=>clearInterval(timer);
  },[busy]);
  if(!busy)return null;
  const message=elapsed<3000?(te?'సర్వర్‌కు కనెక్ట్ అవుతోంది…':'Connecting to the server…'):
    elapsed<12000?(te?'మీ స్పందన సిద్ధమవుతోంది…':'Preparing your response…'):
    consent?(te?'AI సహాయం కోసం వేచి ఉన్నాం. సేవ ప్రారంభం కావడానికి సమయం పట్టవచ్చు.':'Waiting for assistance, including AI if available. The service may be starting.') :
    (te?'సేవ ప్రారంభం కావడానికి సమయం పట్టవచ్చు.':'The service may be starting. You can keep this page open.');
  return <div className="request-progress" role="status" aria-live="polite"><span className="progress-spinner" aria-hidden="true"/><span><small>{te?'అత్యవసర లక్షణాలను తనిఖీ చేశాం':'Emergency signs checked'}</small><br/>{message}</span></div>;
}
