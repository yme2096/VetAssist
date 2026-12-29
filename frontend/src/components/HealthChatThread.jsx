import {useEffect,useRef} from 'react';
import Icon from './Icon';

export default function HealthChatThread({messages=[],language='en',initialReply=''}){
  const te=language==='te', thread=useRef(null);
  const entries=[...messages];
  if(initialReply&&!entries.some(m=>m.sender==='ASSISTANT')){
    entries.push({sender:'ASSISTANT',body:initialReply});
  }
  useEffect(()=>{const el=thread.current;if(el)el.scrollTop=el.scrollHeight},[messages.length,initialReply]);
  return <div ref={thread} className="health-chat-thread" aria-label={te?'సంభాషణ':'Health conversation'} aria-live="polite" role="log">
    {entries.map((m,i)=>{
      const assistant=m.sender==='ASSISTANT';
      return <div className={'health-chat-message '+(assistant?'assistant':'farmer')} key={(m.createdAt||'message')+'-'+i}>
        <span className="chat-avatar"><Icon name={assistant?'heartPulse':'user'} size={18}/></span>
        <div><strong>{assistant?'VetAssist':te?'మీరు':'You'}</strong><p>{m.body}</p></div>
      </div>
    })}
  </div>;
}
