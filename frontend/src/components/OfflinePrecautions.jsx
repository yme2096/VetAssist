import {useEffect,useState} from 'react';
import {matchingProtocols,protocolServiceUnavailable,readProtocols,subscribeProtocols} from '../services/offlineProtocols';
import ReviewedPrecautions from './ReviewedPrecautions';

export default function OfflinePrecautions({observations,species,language}){
  const [,update]=useState(0);
  useEffect(()=>{
    const redraw=()=>update(n=>n+1);
    const unsubscribe=subscribeProtocols(redraw);
    const timer=setInterval(redraw,60000);
    return()=>{unsubscribe();clearInterval(timer)};
  },[]);
  if(!protocolServiceUnavailable())return null;
  const matches=matchingProtocols(readProtocols(),observations.map(x=>x.key),species,language);
  const te=language==='te';
  if(!matches.length)return <p className="notice" role="status">{te
    ?'ఆఫ్‌లైన్‌లో చెల్లుబాటు అయ్యే ఆమోదిత సూచనలు లేవు. వెంటనే పశువైద్యుడిని సంప్రదించండి.'
    :'No current approved offline instructions are available. Contact a veterinarian immediately.'}</p>;
  return <section className="notice" aria-label={te?'ఆఫ్‌లైన్ సూచనలు':'Offline precautions'}>
    <p>{te?'ఇవి ఆఫ్‌లైన్ ప్రతులు. ఉపసంహరణలను ప్రస్తుతం తనిఖీ చేయలేము. వెంటనే పశువైద్యుడిని సంప్రదించండి.'
      :'These are offline copies. Withdrawals cannot be checked while offline. Contact a veterinarian now.'}</p>
    <ReviewedPrecautions items={matches} language={language}/>
  </section>;
}
