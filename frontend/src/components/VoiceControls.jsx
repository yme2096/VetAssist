import {useEffect,useRef,useState} from 'react';

// Speech recognition may use a browser vendor service. Start only after explicit consent.
export default function VoiceControls({language,onText,text=''}){
  const [consent,setConsent]=useState(false),[active,setActive]=useState(false),[notice,setNotice]=useState('');
  const recognition=useRef(null);
  const te=language==='te', Speech=globalThis.SpeechRecognition||globalThis.webkitSpeechRecognition;
  const canRead=!!globalThis.speechSynthesis&&!!globalThis.SpeechSynthesisUtterance;
  useEffect(()=>()=>{recognition.current?.abort();globalThis.speechSynthesis?.cancel()},[]);
  function listen(){
    if(active){recognition.current?.stop();return}
    if(!Speech||!consent)return;
    const r=new Speech();recognition.current=r;r.lang=te?'te-IN':'en-IN';r.continuous=false;
    r.onresult=e=>onText(e.results[0][0].transcript);
    r.onend=()=>setActive(false);
    r.onerror=()=>{setActive(false);setNotice(te?'వాయిస్ అందుబాటులో లేదు. టైప్ చేయవచ్చు.':'Voice input is unavailable. You can type instead.')};
    try{r.start();setActive(true);setNotice('')}catch{setNotice(te?'వాయిస్ ప్రారంభించలేకపోయాం.':'Could not start voice input.')}
  }
  function read(){
    if(!canRead||!text)return;
    speechSynthesis.cancel();
    const utterance=new SpeechSynthesisUtterance(text);utterance.lang=te?'te-IN':'en-IN';
    speechSynthesis.speak(utterance);
  }
  return <div className="voice-controls">
    {Speech&&onText?<details className="care-disclosure"><summary>{te?'వాయిస్ ద్వారా నమోదు':'Use voice input'}</summary><label className="checkbox"><input type="checkbox" checked={consent} onChange={e=>setConsent(e.target.checked)}/>
      {te?'వాయిస్ సేవకు ఆడియో పంపబడవచ్చు. నేను అంగీకరిస్తున్నాను.':'I agree that my browser’s speech service may process audio.'}</label>
      <button type="button" className="button secondary" disabled={!consent} onClick={listen}>{active?(te?'ఆపండి':'Stop listening'):(te?'మాట్లాడండి':'Speak')}</button></details>
      :onText&&<small>{te?'వాయిస్ అందుబాటులో లేదు. టైప్ చేయండి.':'Voice input is unavailable. Type your observations instead.'}</small>}
    {canRead&&text&&<><small>{te?'చదివి వినిపించడానికి బ్రౌజర్ ఈ పాఠ్యాన్ని ప్రాసెస్ చేయవచ్చు.':'Your browser may process this text to read it aloud.'}</small><button type="button" className="button secondary" onClick={read}>{te?'చదివి వినిపించండి':'Read aloud'}</button>
      <button type="button" className="link-button" onClick={()=>speechSynthesis.cancel()}>{te?'ఆపు':'Stop reading'}</button></>}
    {notice&&<p role="status">{notice}</p>}
  </div>;
}
