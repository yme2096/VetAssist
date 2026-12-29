import {useEffect,useRef} from 'react';
import Icon from './Icon';

export default function HealthChatThread({messages=[],language='en',initialReply='',educationSources=[]}){
  const te=language==='te', thread=useRef(null);
  const entries=[...messages];
  if(initialReply&&!entries.some(m=>m.sender==='ASSISTANT')){
    entries.push({sender:'ASSISTANT',body:initialReply});
  }
  const lastAssistant=entries.findLastIndex(m=>m.sender==='ASSISTANT');
  useEffect(()=>{const el=thread.current;if(el)el.scrollTop=el.scrollHeight},[messages.length,initialReply]);
  return <div ref={thread} className="health-chat-thread" aria-label={te?'సంభాషణ':'Health conversation'} aria-live="polite" role="log">
    {entries.map((m,i)=>{
      const assistant=m.sender==='ASSISTANT';
      return <div className={'health-chat-message '+(assistant?'assistant':'farmer')} key={(m.createdAt||'message')+'-'+i}>
        <span className="chat-avatar"><Icon name={assistant?'heartPulse':'user'} size={18}/></span>
        <div><strong>{assistant?'VetAssist':te?'మీరు':'You'}</strong><p>{m.body}</p>{assistant&&i===lastAssistant&&educationSources?.length>0&&<div className="chat-education-sources"><small>{te?'సాధారణ సమాచార వనరులు (వైద్య చికిత్స సూచనలు కాదు)':'Educational references (not approved treatment protocols)'}</small><ul>{educationSources.map(s=><li key={s.sourceUrl}>{/^https:\/\//.test(s.sourceUrl)?<a href={s.sourceUrl} target="_blank" rel="noreferrer">{s.title}</a>:s.title}</li>)}</ul></div>}</div>
      </div>
    })}
  </div>;
}
