import {useEffect,useState} from 'react';
import {matchingProtocols,protocolServiceUnavailable,readProtocols,subscribeProtocols} from '../services/offlineProtocols';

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
    <h2>{te?'ముందుగా పొందిన ఆమోదిత సూచనలు':'Previously downloaded approved precautions'}</h2>
    <p>{te?'ఇవి ఆఫ్‌లైన్ ప్రతులు. ఉపసంహరణలను ప్రస్తుతం తనిఖీ చేయలేము. వెంటనే పశువైద్యుడిని సంప్రదించండి.'
      :'These are offline copies. Withdrawals cannot be checked while offline. Contact a veterinarian now.'}</p>
    {matches.map(p=><article key={p.id}><h3>{p.title}</h3>
      <p>{p.instructions}</p><p>{p.contraindications}</p><p>{p.restrictions}</p>
      <small>{te?'వెర్షన్':'Version'} {p.version} · {te?'సమీక్ష తేదీ':'Reviewed'} {new Date(p.reviewedAt).toLocaleDateString(language==='te'?'te-IN':'en-IN')}</small>
      <ul>{p.sources.map(s=><li key={s}><a href={s} rel="noreferrer" target="_blank">{s}</a></li>)}</ul>
    </article>)}
  </section>;
}
