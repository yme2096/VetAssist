import {useEffect,useState} from 'react';

const prefix='vetassist.private-draft.';
const ttl=30*60*1000;
function read(key){try{const v=JSON.parse(sessionStorage.getItem(key)||'null');if(v?.until>Date.now())return v;sessionStorage.removeItem(key)}catch{}return null}
export function clearDraft(scope,owner){try{sessionStorage.removeItem(prefix+owner+'.'+scope)}catch{}}
export function prunePrivateDrafts(){
  try{for(let i=sessionStorage.length-1;i>=0;i--){const k=sessionStorage.key(i);
    if(k?.startsWith(prefix)&&!read(k))sessionStorage.removeItem(k)}}catch{}
}
export function clearPrivateDrafts(){try{for(let i=sessionStorage.length-1;i>=0;i--){const k=sessionStorage.key(i);if(k?.startsWith(prefix))sessionStorage.removeItem(k)}}catch{}}
// Opt in per tab. Never store credentials, consent, files or authentication tokens here.
export default function PrivateDraft({scope,owner='guest',value,onRestore,language}){
  const key=prefix+owner+'.'+scope, te=language==='te';
  const [enabled,setEnabled]=useState(false),[available,setAvailable]=useState(false);
  useEffect(()=>{setEnabled(false);setAvailable(!!read(key))},[key]);
  useEffect(()=>{
    if(!enabled)return;
    try{sessionStorage.setItem(key,JSON.stringify({value,until:Date.now()+ttl}))}catch{}
  },[key,enabled,JSON.stringify(value)]);
  function restore(){const draft=read(key);if(draft){onRestore(draft.value);setEnabled(true)}setAvailable(false)}
  function discard(){try{sessionStorage.removeItem(key)}catch{}setEnabled(false);setAvailable(false)}
  return <details className="care-disclosure private-draft" open={available||undefined}><summary>{te?'ముసాయిదా సేవ్ చేయండి':'Save a temporary draft'}</summary>
    {available&&<div className="notice"><p>{te?'ఈ ట్యాబ్‌లో సేవ్ చేసిన ముసాయిదా ఉంది.':'A draft was saved in this tab.'}</p>
      <button type="button" className="button secondary" onClick={restore}>{te?'తిరిగి పొందండి':'Restore draft'}</button> {' '}
      <button type="button" className="link-button" onClick={discard}>{te?'తొలగించండి':'Discard'}</button></div>}
    <label className="checkbox"><input type="checkbox" disabled={available} checked={enabled} onChange={e=>{if(e.target.checked){setAvailable(false);setEnabled(true)}else discard()}}/>
      {te?'నెట్‌వర్క్ సమస్యల కోసం ఈ ట్యాబ్‌లో 30 నిమిషాలు ముసాయిదాను ఉంచండి.':'Keep this draft in this tab for up to 30 minutes if the connection fails.'}</label>
    {enabled&&<button type="button" className="link-button" onClick={discard}>{te?'ముసాయిదా తొలగించండి':'Remove saved draft'}</button>}
  </details>;
}
