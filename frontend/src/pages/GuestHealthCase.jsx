import {CaseHeader,CaseDetails,CaseQuestions} from '../components/CaseWorkspace';
import HealthChatThread from '../components/HealthChatThread';
import RequestProgress from '../components/RequestProgress';
import ReviewedPrecautions from '../components/ReviewedPrecautions';
import EmergencySupport from '../components/EmergencySupport';
import EmergencyClarifications from '../components/EmergencyClarifications';
import VoiceControls from '../components/VoiceControls';
import ObservationStatus from '../components/ObservationStatus';
import PrivateDraft,{clearDraft} from '../components/PrivateDraft';
import {useReadySubmission} from '../services/useReadySubmission';
import OfflinePrecautions from '../components/OfflinePrecautions';
import {emergencyObservations} from '../services/emergencyScreen';
import {careLabel,observationLabel} from '../i18n/careLabels';
import {useEffect,useState} from 'react';
import {Link,useNavigate,useParams} from 'react-router-dom';
import {animalApi,guestApi} from '../services/api';
import {useAuth} from '../context/AuthContext';
import {useLanguage} from '../context/LanguageContext';
import {Disclaimer} from '../components/Disclaimer';
import Icon from '../components/Icon';

const displaySections=[['immediateActions','Immediate steps'],['thingsToAvoid','What to avoid'],['untilVetArrives','While contacting a veterinarian'],['warningSigns','Warning signs']];
export default function GuestHealthCase(){
  const {id}=useParams(),nav=useNavigate(),{user}=useAuth()||{}, {language}=useLanguage(),te=language==='te';
  const [data,setData]=useState(null),[animals,setAnimals]=useState([]),[selected,setSelected]=useState(''),[newName,setNewName]=useState(''),[confirmed,setConfirmed]=useState(false),[message,setMessage]=useState(''),[error,setError]=useState(''),[loading,setLoading]=useState(true),[busy,setBusy]=useState(false),[loadAttempt,setLoadAttempt]=useState(0);
  useEffect(()=>{
    let active=true;setLoading(true);setError('');
    guestApi.get(id).then(r=>{if(active){setData(r.data);setNewName(r.data.assessment?.animalName||'')}})
      .catch(e=>{if(active)setError([403,404,410].includes(e.response?.status)?
        (te?'ఈ అతిథి సంభాషణ గడువు ముగిసింది లేదా అందుబాటులో లేదు.':'This guest conversation has expired or is unavailable.'):
        (te?'సంభాషణకు కనెక్ట్ కాలేకపోయాం. మళ్లీ ప్రయత్నించండి.':'Could not connect to your conversation. Please retry.'))})
      .finally(()=>{if(active)setLoading(false)});
    return()=>{active=false};
  },[id,loadAttempt]);
  useEffect(()=>{
    let active=true;
    if(user?.role==='FARMER'&&data?.assessment?.animalType){
      animalApi.list().then(r=>{
        if(!active)return;
        const same=(r.data||[]).filter(a=>a.animalType?.trim().toLowerCase()===data.assessment.animalType.trim().toLowerCase());
        setAnimals(same);setSelected(same.length?'':'new');setConfirmed(false);
      }).catch(()=>{if(active)setError(te?'జంతు రికార్డులు లోడ్ కాలేదు.':'Could not load your animal records.')});
    }
    return()=>{active=false}
  },[user?.id,user?.role,data?.assessment?.animalType]);
  const updates=emergencyObservations({description:message},language);
  const [needsClaim,setNeedsClaim]=useState(false);

  const [reviewed,setReviewed]=useState(null);
  useEffect(()=>{
    let active=true;
    setReviewed(null);
    if(data?.emergency)guestApi.reviewedPrecautions(id)
      .then(r=>{if(active)setReviewed(r.data)})
      .catch(()=>{if(active)setReviewed({unavailable:true})});
    return()=>{active=false}
  },[id,data]);
  const queued=useReadySubmission({scope:'guest-message.'+id,enabled:!!data,send:(payload,key)=>guestApi.message(id,payload.message,key),
    onSuccess:(r)=>{
      clearDraft('followup.'+id,user?.id?'farmer.'+user.id:'guest');
      if(r.data.registrationRequired&&!Array.isArray(r.data.messages))setNeedsClaim(true);
      else {setNeedsClaim(false);setReviewed(null);setData(r.data);setMessage('');if(!data.emergency&&r.data.emergency)window.scrollTo(0,0)}
    },
    onError:()=>setError(te?'వివరాలు సేవ్ కాలేదు. అత్యవసరమైతే వెంటనే పశువైద్యుడికి కాల్ చేయండి.':'Could not save this update. For urgent signs, call a veterinarian now.')
  });
  const send=e=>{e.preventDefault();if(busy||queued.busy)return;
    if(!message.trim()){setError(te?'మీ వివరాలను నమోదు చేయండి.':'Enter an observation before sending.');return}
    if(user?.role==='FARMER'&&!data.emergency&&!updates.length){setNeedsClaim(true);rememberPending();return}
    setError('');queued.run({message:message.trim()});
  };
  const save=async()=>{if(busy||!selected)return;if(!confirmed){setError(te?'సంభాషణను జంతు రికార్డుకు జోడించడానికి నిర్ధారించండి.':'Confirm that you want to save this conversation to an animal record.');return}setBusy(true);setError('');try{let animalId=selected&&selected!=='new'?Number(selected):null;if(selected==='new'){if(!newName.trim())throw new Error(te?'జంతువు పేరు నమోదు చేయండి.':'Enter an animal name or ID.');const a=await animalApi.create({name:newName.trim(),animalType:data.assessment.animalType||'Cow',breed:data.assessment.breed||'',age:data.assessment.age??null,sex:data.assessment.sex||'UNKNOWN',weight:null,pregnancyStatus:'',notes:''});animalId=a.data.id;setAnimals(list=>[...list,a.data]);setSelected(String(animalId))}const r=await guestApi.claim(id,animalId);sessionStorage.removeItem('vetassist.guest.'+id);let pending='';try{const key='vetassist.case-pending.'+id;const saved=JSON.parse(sessionStorage.getItem(key)||'null');sessionStorage.removeItem(key);if(saved?.until>Date.now())pending=saved.message}catch{}nav('/results/'+r.data.assessmentId,{replace:true,state:{pendingMessage:pending}})}catch(x){const status=x.response?.status;setError(status===403?(te?'ఈ కేసు ఇప్పటికే జోడించబడింది లేదా మీకు అనుమతి లేదు. జంతు చరిత్రను చూడండి.':'This case was already saved or you do not have access. Check your animal history.'):status===404?(te?'కేసు లేదా జంతు రికార్డు అందుబాటులో లేదు.':'The case or selected animal is unavailable. Check your animal history or start a new check.'):status===401?(te?'మళ్లీ ప్రవేశించి ప్రయత్నించండి.':'Your session expired. Sign in again to continue.'):(te?'కేసు సేవ్ కాలేదు. మళ్లీ ప్రయత్నించండి.':'Could not save this case. Please try again.'))}finally{setBusy(false)}};
  function rememberPending(){try{if(message.trim())sessionStorage.setItem('vetassist.case-pending.'+id,JSON.stringify({message:message.trim(),until:Date.now()+15*60*1000}))}catch{}}
  if(loading)return <section className="result-state" role="status"><p>{te?'మీ సంభాషణను లోడ్ చేస్తున్నాం…':'Loading your conversation…'}</p><div className="result-skeleton" aria-hidden="true"><i/><i/><div/></div><p>{te?'అత్యవసరమైతే వెంటనే పశువైద్యుడిని సంప్రదించండి.':'For urgent signs, contact a veterinarian now.'} <Link to="/vets">{te?'పరిచయాలు':'Find contacts'}</Link></p></section>;
  if(!data)return <section className="result-state"><div className="error" role="alert">{error}</div><button className="button secondary" onClick={()=>setLoadAttempt(n=>n+1)}>{te?'మళ్లీ ప్రయత్నించండి':'Retry loading'}</button><Link className="button primary" to="/assessment">{te?'కొత్త ఆరోగ్య తనిఖీ':'Start a new health check'}</Link></section>;
  const result=data.result||{},reportedDeath=Boolean(result.reportedDeath);const sections=(data.emergency?[]:displaySections).filter(([key])=>Array.isArray(result[key])&&result[key].some(v=>String(v).trim()));
  return <section className="result result-page guest-case-page case-workspace">
    <CaseHeader language={language} animal={careLabel(data.assessment?.animalType||'',language)} risk={result.riskLevel} emergency={data.emergency}/>
    {data.emergency&&<div className="emergency big case-emergency" role="alert">
      <h2 className="guest-emergency-title"><Icon name="warning" size={24}/>{reportedDeath?(te?'మరణం తెలిపిన కేసు — నిర్ధారణ కాలేదు':'Death reported — not confirmed'):(te?'అత్యవసర సూచన':'Emergency warning')}</h2>
      <span>{result.summary||(te?'వెంటనే పశువైద్యుడిని సంప్రదించండి.':'Contact a veterinarian now. Do not wait for this chat.')}</span>
      {!!result.triggeredObservations?.length&&<ul className="emergency-triggers">{result.triggeredObservations.map((x,i)=><li key={i}>{x}</li>)}</ul>}
      <div className="emergency-actions"><a className="button emergency-call" href="tel:1962">{te?'ఆంధ్రప్రదేశ్‌లో 1962కు కాల్ చేయండి':'Call 1962 in Andhra Pradesh'}</a><Link className="button secondary" to="/vets">{te?'ధృవీకరించిన పశువైద్యులను కనుగొనండి':'Find verified veterinarians'}</Link></div>
    </div>}
    {data.emergency&&!reportedDeath&&<div className="urgent-guidance">
    {data.emergency&&reviewed?.unavailable&&<OfflinePrecautions observations={emergencyObservations(data.assessment||{},language)} species={data.assessment?.animalType} language={language}/>}
    {data.emergency&&reviewed?.unavailable&&<p role="status" className="notice">{te?'ఆమోదించిన సూచనలను ఇప్పుడు తనిఖీ చేయలేకపోయాం. వెంటనే పశువైద్యుడిని సంప్రదించండి.':'Could not check approved precautions. Call a veterinarian immediately.'}</p>}
    {data.emergency&&reviewed&&!reviewed.unavailable&&!reviewed.recommendations?.length&&<p className="notice">{te?'ఈ పరిస్థితికి నిర్దిష్ట ప్రథమ చికిత్స సూచనలు ఇంకా పశువైద్యుల ఆమోదం పొందలేదు. వెంటనే పశువైద్యుడిని సంప్రదించండి.':'Specific first-aid instructions have not yet been clinically approved for these signs. Contact a veterinarian immediately.'}</p>}
    {data.emergency&&<EmergencySupport language={language} observations={result.additionalObservations||[]} triggerKeys={result.triggerKeys||[]} showContactLinks={false}/>}
    {data.emergency&&<ReviewedPrecautions items={reviewed?.recommendations} language={language} focus={result.guidanceFocus||[]}/>}
    </div>}
    <div className="case-columns">
      <div className="case-main">
    <article className="guest-conversation"><h2>{te?'సంభాషణ':'Conversation'}</h2><HealthChatThread messages={data.messages||[]} language={language} initialReply={!data.emergency?result.summary:''} educationSources={!data.emergency?result.educationSources:[]}/>
      {!data.emergency&&<ObservationStatus result={result} language={language}/>}
      {!data.emergency&&<Link className="button secondary" to="/vets">{te?'పశువైద్యుడిని సంప్రదించండి':'Contact a veterinarian'}</Link>}{!reportedDeath&&<CaseQuestions questions={result.followUpQuestions} language={language}/>}

      {<form className="guest-followup" onSubmit={send}><label htmlFor="guest-followup-input">{data.emergency?(te?'కొత్తగా గమనించినది జోడించండి':'Add a new observation'):(te?'కొత్త వివరాలు':'Add an observation')}</label><textarea id="guest-followup-input" value={message} readOnly={busy||queued.busy} maxLength={1000} onChange={e=>{setMessage(e.target.value);setNeedsClaim(false)}} placeholder={te?'ఇప్పుడు ఏమి మారింది?':'What has changed now?'}/>
      {updates.length>0&&<div role="alert" className="care-inline-urgent"><strong>{te?'వెంటనే పశువైద్యుడిని సంప్రదించండి.':'Contact a veterinarian now.'}</strong><ul>{updates.map(x=><li key={x.key}>{x.label}</li>)}</ul><a href="tel:1962">{te?'ఆంధ్రప్రదేశ్‌లో 1962కు కాల్ చేయండి':'Call 1962 in Andhra Pradesh'}</a></div>}
      <div className="composer-options"><VoiceControls language={language} onText={text=>setMessage(old=>(old+' '+text).trim().slice(0,1000))}/>
      <PrivateDraft scope={'followup.'+id} owner={user?.id?'farmer.'+user.id:'guest'} language={language} value={{message}} onRestore={v=>setMessage(v.message||'')}/></div>
      <RequestProgress busy={busy||queued.busy} language={language}/>
      {needsClaim&&<p role="status" className="notice">{user?.role==='FARMER'?(te?'కొనసాగించడానికి ఈ కేసును జంతువు రికార్డుకు జోడించండి.':'Save this case to an animal to continue your routine conversation.'):(te?'సాధారణ వివరాలను కొనసాగించడానికి ప్రవేశించండి.':'Sign in below to continue routine assistance. Your emergency updates remain available without login.')}</p>}
      <button className="button primary chat-submit" disabled={busy||queued.busy}>{busy||queued.busy?(te?'సేవ్ చేస్తోంది…':'Saving…'):(te?'వివరాలు జోడించండి':'Add observation')}</button><small>{data.emergency?(te?'అత్యవసర పరిచయాన్ని ఆలస్యం చేయవద్దు.':'Do not delay urgent veterinary contact.'):(te?'అత్యవసర వివరాలకు ఖాతా అవసరం లేదు.':'Urgent updates do not require sign-in.')}</small></form>}
      {error&&<div className="error" role="alert">{error}</div>}
    </article>
      </div>
      <aside className="case-sidebar">
    {!user&&!data.emergency&&<div className="notice guest-gate"><strong>{te?'కేసును సేవ్ చేయండి':'Save & continue'}</strong><p>{te?'సాధారణ సహాయాన్ని కొనసాగించడానికి లేదా ఈ కేసును జంతు చరిత్రకు జోడించడానికి రైతు ఖాతాలో ప్రవేశించండి.':'Sign in or create a farmer account to continue a non-emergency case or save this conversation to an animal history.'}</p><div className="actions"><Link className="button primary" onClick={()=>rememberPending()} to={`/register?returnTo=${encodeURIComponent(`/guest-cases/${id}`)}`}>{te?'ఖాతా సృష్టించండి':'Create farmer account'}</Link><Link className="button secondary" onClick={()=>rememberPending()} to={`/login?returnTo=${encodeURIComponent(`/guest-cases/${id}`)}`}>{te?'ప్రవేశించండి':'Sign in'}</Link></div><small>{te?`ఈ అతిథి కేసు ${data.emergency?'7 రోజుల':'24 గంటల'} తర్వాత తొలగించబడుతుంది.`:`Guest case data expires and is deleted after ${data.emergency?'7 days':'24 hours'}.`}</small></div>}
    {!user&&data.emergency&&<p className="case-save-link"><Link onClick={rememberPending} to={'/login?returnTo='+encodeURIComponent('/guest-cases/'+id)}>{te?'రికార్డు కోసం ఐచ్ఛికంగా ప్రవేశించండి':'Sign in to save to an animal history (optional)'}</Link></p>}
    {user?.role==='FARMER'&&<article className="guest-save"><h2>{te?'ఈ ఆరోగ్య కేసును కొనసాగించండి':'Continue this health case'}</h2><p>{te?'మీ నిర్ధారణ తర్వాత ఈ సంభాషణ మీ ఖాతాలోని వైద్య చరిత్రకు జోడించబడుతుంది.':'After you confirm, this conversation becomes part of your account’s medical history.'}</p>{animals.length>0&&<label>{te?'జంతువును ఎంచుకోండి':'Choose an animal'}<select value={selected} onChange={e=>{setSelected(e.target.value);setConfirmed(false)}}><option value="">{te?'జంతువును ఎంచుకోండి':'Choose an animal'}</option>{animals.map(a=><option key={a.id} value={a.id}>{a.name||a.animalType}</option>)}<option value="new">{te?'కొత్త జంతు ప్రొఫైల్ సృష్టించండి':'Create a new animal profile'}</option></select></label>}{(!animals.length||selected==='new')&&<label>{te?'జంతువు పేరు / గుర్తింపు':'Animal name or ID'}<input value={newName} maxLength="120" onChange={e=>setNewName(e.target.value)}/></label>}<label className="checkbox"><input type="checkbox" disabled={!selected} checked={confirmed} onChange={e=>setConfirmed(e.target.checked)}/><span>{te?'ఈ సంభాషణను ఈ జంతువు వైద్య చరిత్రకు జోడించడానికి నేను అంగీకరిస్తున్నాను.':'I confirm that this conversation should be added to this animal’s medical history.'}</span></label><button className="button primary" onClick={save} disabled={busy||!confirmed||!selected||(selected==='new'&&!newName.trim())}>{busy?(te?'సేవ్ చేస్తోంది…':'Saving…'):(te?'చరిత్రకు సేవ్ చేయండి':'Continue this health case')}</button></article>}
        <CaseDetails title={te?'కేసు వివరాలు':'Case details'}>
    {['OPENAI_RAG','GROQ_RAG','OLLAMA_RAG'].includes(result.serviceMode)&&<div className="notice"><strong>{te?'సమీక్షించిన వనరుల ఆధారంగా AI వివరణ':'AI response grounded in reviewed veterinary sources'}</strong><p>{te?'ఇది నిర్ధారణ లేదా చికిత్స కాదు.':'This is not a diagnosis or treatment.'}</p></div>}
    {['DEMO_RULE_BASED',].includes(result.serviceMode)&&<div className="notice">{result.serviceMode==='DEMO_RULE_BASED'?(te?'పరిమిత డెమో: ఇది ప్రత్యక్ష AI లేదా పశువైద్య సమీక్షించిన సలహా కాదు.':'Restricted demo: this is not live AI or veterinarian-reviewed advice.'):(te?'ప్రత్యక్ష AI సహాయం అందుబాటులో లేదు. ఈ స్పందన కారణాన్ని గుర్తించదు.':'Live AI guidance is unavailable. This response does not identify a cause.')}</div>}
    {sections.length>0&&<div className="result-grid">{sections.map(([key,title])=><article key={key}><h2>{te?({immediateActions:'తక్షణ చర్యలు',thingsToAvoid:'నివారించాల్సినవి',untilVetArrives:'పశువైద్యుడిని సంప్రదించే వరకు',warningSigns:'హెచ్చరిక సూచనలు'}[key]):title}</h2><ul>{result[key].filter(Boolean).map((v,i)=><li key={i}>{v}</li>)}</ul></article>)}</div>}
    {result.observationsToTellVeterinarian?.length>0&&<article><h2>{te?'పశువైద్యుడికి చెప్పాల్సిన వివరాలు':'What to tell the veterinarian'}</h2><ul>{result.observationsToTellVeterinarian.map((v,i)=><li key={i}>{observationLabel(v,language)}</li>)}</ul></article>}
    {result.dataSources?.length>0&&<article><h2>{te?'సమీక్షించిన మూలాలు':'Reviewed sources'}</h2><ul>{result.dataSources.map((s,i)=><li key={i}>{s.sourceUrl?<a href={s.sourceUrl} target="_blank" rel="noreferrer">{s.title}</a>:s.title}</li>)}</ul></article>}
          <VoiceControls language={language} text={result.summary||''}/>
        </CaseDetails>
        {data.emergency&&!reportedDeath&&<CaseDetails title={te?'ఐచ్ఛిక AI ప్రశ్నలు':'Optional AI questions'}><EmergencyClarifications key={id+':'+(data.messages||[]).length} language={language} request={()=>guestApi.emergencyQuestions(id,true)}/></CaseDetails>}
      </aside>
    </div>
    <Disclaimer/>
  </section>;
}
