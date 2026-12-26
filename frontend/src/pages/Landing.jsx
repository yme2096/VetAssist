import {useEffect,useState} from 'react';
import {Link,useNavigate} from 'react-router-dom';
import {useLanguage} from '../context/LanguageContext';
import {useAuth} from '../context/AuthContext';
import {animalApi,assessmentApi,guestApi} from '../services/api';
import {emergencyObservations} from '../services/emergencyScreen';
import {useReadySubmission} from '../services/useReadySubmission';
import {careLabel} from '../i18n/careLabels';
import GuestGate,{takePending} from '../components/GuestGate';
import VoiceControls from '../components/VoiceControls';
import PrivateDraft,{clearDraft} from '../components/PrivateDraft';
import OfflinePrecautions from '../components/OfflinePrecautions';
import RequestProgress from '../components/RequestProgress';
import HealthChatThread from '../components/HealthChatThread';
import Icon from '../components/Icon';

const species=['Cow','Buffalo','Calf','Goat','Sheep','Poultry','Dog','Other livestock','Other'];
export default function Landing(){
  const {language}=useLanguage(),te=language==='te', {user,loading,sessionUnavailable,retrySession}=useAuth()||{},nav=useNavigate();
  const [animalType,setAnimalType]=useState('Cow'),[description,setDescription]=useState(''),[animalId,setAnimalId]=useState('');
  const [animals,setAnimals]=useState([]),[consent,setConsent]=useState(false);
  const [error,setError]=useState(''),[gated,setGated]=useState(false),[failed,setFailed]=useState(false);
  const guest=user?.role!=='FARMER',scope=guest?'guest':'farmer.'+user.id;
  const queued=useReadySubmission({scope,enabled:!loading&&!sessionUnavailable,guestKey:guest,
    send:(assessment,key)=>guest?guestApi.create({assessment,allowAiProcessing:assessment.allowAiProcessing},key):assessmentApi.create(assessment,key),
    onSuccess:({data})=>{
      clearDraft('home',scope);
      if(guest){sessionStorage.setItem('vetassist.guest.'+data.id,data.sessionToken);nav('/guest-cases/'+data.id)}
      else nav('/results/'+data.id);
    },
    onError:e=>{
      if(e.response?.status===428){setGated(true);return}
      setFailed(true);setError(te?'స్పందన అందలేదు. మీ వివరాలు ఇక్కడే ఉన్నాయి. మళ్లీ ప్రయత్నించండి. అత్యవసరమైతే వెంటనే పశువైద్యుడిని సంప్రదించండి.':'We could not complete the request. Your message is still here. Try again; for urgent signs contact a veterinarian now.');
    }
  });
  const busy=queued.busy;
  useEffect(()=>{
    let active=true;
    if(user?.role==='FARMER')animalApi.list().then(r=>{if(active)setAnimals(r.data||[])}).catch(()=>{if(active)setError(te?'జంతు రికార్డులు లోడ్ కాలేదు.':'Animal records could not be loaded. You can still start a check.')});
    else {setAnimals([]);setAnimalId('')}
    return()=>{active=false};
  },[user?.id,user?.role]);
  useEffect(()=>{
    if(user?.role==='FARMER'){const pending=takePending('/');if(pending){setDescription(pending.description||'');setAnimalType(pending.animalType||'Cow')}}
  },[user?.id,user?.role]);
  const urgent=emergencyObservations({description},language);
  async function submit(e){
    e.preventDefault();
    if(busy)return;
    if(!description.trim()){setError(te?'మీరు గమనించిన లక్షణాలను నమోదు చేయండి.':'Describe what you have noticed about the animal.');return}
    if(sessionUnavailable&&!urgent.length){setError(te?'ఖాతా స్థితిని తనిఖీ చేయలేకపోయాం. మళ్లీ ప్రయత్నించండి.':'Your session could not be checked. Retry your session before continuing.');return}
    if(loading&&!urgent.length){setError(te?'ఖాతా స్థితిని తనిఖీ చేస్తున్నాం. మళ్లీ ప్రయత్నించండి.':'Your session is being checked. Please try again in a moment.');return}
    setError('');setGated(false);setFailed(false);
    const animal=animals.find(a=>String(a.id)===animalId);
    const assessment={animalType:animal?.animalType||animalType,animalName:animal?.name||'',breed:animal?.breed||'',age:animal?.age??null,sex:animal?.sex||'UNKNOWN',symptoms:[],description:description.trim(),duration:'UNKNOWN',eatingStatus:'UNKNOWN',drinkingStatus:'UNKNOWN',standingNormally:null,breathingNormal:null,temperature:null,gettingWorse:null,otherAnimalsAffected:null,language,allowAiProcessing:consent,animalId:animal?.id||null};
    await queued.run(assessment);
  }
  return <section className="health-chat-shell" lang={language}>
    <header className="health-chat-header">
      <div className="chat-heading"><span className="chat-heading-icon"><Icon name="heartPulse" size={24}/></span><div><p className="eyebrow">{te?'పశువుల ఆరోగ్య సహాయం':'LIVESTOCK HEALTH ASSISTANCE'}</p><h1>{te?'ఆరోగ్య సంభాషణ':'Health conversation'}</h1></div></div>
      <Link className="chat-contact" to="/vets"><Icon name="pin" size={19}/>{te?'పశువైద్యుడిని కనుగొనండి':'Find a veterinarian'}</Link>
    </header>
    <div className="chat-workspace">
      <div className="chat-context">
        {user?.role==='FARMER'&&animals.length>0&&<label>{te?'జంతు రికార్డు':'Animal record'}<select value={animalId} onChange={e=>{setAnimalId(e.target.value);const a=animals.find(x=>String(x.id)===e.target.value);if(a)setAnimalType(a.animalType)}}><option value="">{te?'రికార్డు ఎంచుకోలేదు':'No linked record'}</option>{animals.map(a=><option key={a.id} value={a.id}>{a.name} · {careLabel(a.animalType,language)}</option>)}</select></label>}
        <label>{te?'జంతువు రకం':'Animal species'}<select value={animalType} disabled={!!animalId} onChange={e=>setAnimalType(e.target.value)}>{species.map(s=><option key={s} value={s}>{careLabel(s,language)}</option>)}</select></label>
      </div>
      <div className="chat-welcome">
        <HealthChatThread language={language} messages={[{sender:'ASSISTANT',body:te?'మీ జంతువులో మీరు గమనించిన మార్పులు చెప్పండి. ఎప్పుడు మొదలయ్యాయి, ఇప్పుడు ఎలా ఉంది అనే వివరాలు ఉపయోగపడతాయి.':'Tell me what you have noticed about your animal. When did it start, and how is the animal doing now?'}]}/>
        <p className="chat-safety-note"><Icon name="shield" size={17}/>{te?'ఇది నిర్ధారణ కాదు. అత్యవసరమైతే వెంటనే పశువైద్యుడిని సంప్రదించండి.':'This is not a diagnosis. For urgent signs, contact a veterinarian immediately.'}</p>
      </div>
      <form className="chat-composer" onSubmit={submit}>
        <label htmlFor="home-description">{te?'మీరు గమనించిన లక్షణాలు':'Describe the symptoms'}</label>
        <textarea id="home-description" value={description} maxLength={2000} readOnly={busy} onKeyDown={e=>{if(e.key==='Enter'&&!e.shiftKey&&!e.nativeEvent.isComposing){e.preventDefault();e.currentTarget.form.requestSubmit()}}} onChange={e=>{setDescription(e.target.value);setError('');setGated(false);setFailed(false)}} placeholder={te?'మీరు గమనించినది వివరించండి…':'Describe what you see, in your own words…'}/>
        {urgent.length>0&&<div className="care-inline-urgent" role="alert"><strong><Icon name="warning" size={18}/> {te?'అత్యవసర హెచ్చరిక':'Emergency warning'}</strong><p>{te?'వెంటనే పశువైద్యుడిని సంప్రదించండి. ఆన్‌లైన్ సమాధానం కోసం వేచి ఉండవద్దు.':'Contact a veterinarian now. Do not wait for an online response.'}</p><ul>{urgent.map(x=><li key={x.key}>{x.label}</li>)}</ul><OfflinePrecautions observations={urgent} species={animalType} language={language}/><a href="tel:1962">{te?'ఆంధ్రప్రదేశ్‌లో 1962కు కాల్ చేయండి':'Call 1962 in Andhra Pradesh'}</a> · <Link to="/vets">{te?'పశువైద్యులను కనుగొనండి':'Find veterinary contacts'}</Link></div>}
        <div className="composer-options">
          <VoiceControls language={language} onText={text=>setDescription(old=>(old+' '+text).trim().slice(0,2000))}/>
          <PrivateDraft scope="home" owner={user?.role==='FARMER'?'farmer.'+user.id:'guest'} language={language} value={{description,animalType}} onRestore={v=>{setDescription(v.description||'');setAnimalType(v.animalType||'Cow')}}/>
        </div>
        {!urgent.length&&<label className="checkbox"><input type="checkbox" checked={consent} onChange={e=>setConsent(e.target.checked)}/><span>{te?'ప్రశ్నలను ఎంచుకోవడానికి వివరాలను Groqకు పంపేందుకు అంగీకరిస్తున్నాను.':'Allow Groq to use these details and linked animal history to select clarification questions.'}</span></label>}
        {busy&&<button type="button" className="link-button" onClick={queued.cancel}>{te?'రద్దు చేయండి':'Cancel waiting'}</button>}
        <RequestProgress busy={busy} language={language} consent={consent&&!urgent.length}/>
        {gated&&!urgent.length&&<GuestGate te={te} path="/" draft={{animalType,description}}/>}
        {sessionUnavailable&&<button type="button" className="button secondary" onClick={retrySession}>{te?'ఖాతాను మళ్లీ తనిఖీ చేయండి':'Retry session'}</button>}
        {error&&<p className="error" role="alert">{error}</p>}
        <div className="composer-send"><small>{te?'తెలుగు లేదా ఇంగ్లీషులో నమోదు చేయవచ్చు.':'Write in English or Telugu.'}</small><button className="button primary" type="submit" disabled={busy}>{busy?(te?'పంపుతోంది…':'Sending…'):failed?(te?'మళ్లీ ప్రయత్నించండి':'Retry request'):(te?'ఆరోగ్య సహాయం పొందండి':'Get Health Assistance')} <Icon name="arrow" size={18}/></button></div>
      </form>
    </div>
    <p className="chat-footnote">{te?'అత్యవసర సహాయానికి ఖాతా లేదా AI అవసరం లేదు.':'Emergency warnings do not require an account or AI.'}</p>
  </section>;
}