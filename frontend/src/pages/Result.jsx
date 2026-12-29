import HealthChatThread from '../components/HealthChatThread';
import RequestProgress from '../components/RequestProgress';
import {useLocation} from 'react-router-dom';
import ReviewedPrecautions from '../components/ReviewedPrecautions';
import EmergencySupport from '../components/EmergencySupport';
import EmergencyClarifications from '../components/EmergencyClarifications';
import OfflinePrecautions from '../components/OfflinePrecautions';
import VoiceControls from '../components/VoiceControls';
import ObservationStatus from '../components/ObservationStatus';
import PrivateDraft,{clearDraft} from '../components/PrivateDraft';
import {useReadySubmission} from '../services/useReadySubmission';
import {useAuth} from '../context/AuthContext';
import {useEffect,useState,useRef} from 'react';
import {careLabel,observationLabel} from '../i18n/careLabels';
import {emergencyObservations} from '../services/emergencyScreen';
import {Link,useParams} from 'react-router-dom';
import {assessmentApi,emergencyApi,vetApi} from '../services/api';
import {Disclaimer} from '../components/Disclaimer';
import {useLanguage} from '../context/LanguageContext';
import Icon from '../components/Icon';

const sections=[
 ['possibleConcerns','possibleConcerns'],
 ['immediateActions','immediateActions'],
 ['thingsToAvoid','thingsToAvoid'],
 ['warningSigns','warningSigns'],
 ['untilVetArrives','untilVetArrives'],
 ['preventivePrecautions','preventivePrecautions']
];

export default function Result(){
 const {id}=useParams();
 return <AssessmentResult key={id} id={id}/>;
}

function AssessmentResult({id}){
 const {language,t}=useLanguage(),te=language==='te';
 const {user}=useAuth()||{};
 const requestVersion=useRef(0);
 const [data,setData]=useState(); const [loadAttempt,setLoadAttempt]=useState(0); const [event,setEvent]=useState(null); const [error,setError]=useState('');
 const [busy,setBusy]=useState(false); const [additional,setAdditional]=useState(null); const [loadingMore,setLoadingMore]=useState(false);
 const [vets,setVets]=useState([]); const [vetStatus,setVetStatus]=useState(''); const [findingVets,setFindingVets]=useState(false);
 const location=useLocation();
 const [followup,setFollowup]=useState(location.state?.pendingMessage||''); const [aiConsent,setAiConsent]=useState(false); const [sendingFollowup,setSendingFollowup]=useState(false);
 const [statusBusy,setStatusBusy]=useState(false); const [reviewed,setReviewed]=useState(null);
 useEffect(()=>{let active=true;setError('');assessmentApi.get(id).then(async response=>{if(!active)return;setData(response.data);if(response.data.emergencyEventId){try{const events=await emergencyApi.list();if(active)setEvent(events.data.find(x=>x.id===response.data.emergencyEventId)||null)}catch{}}}).catch(()=>{if(active)setError('This assessment could not be loaded.')});return()=>{active=false}},[id,loadAttempt]);
 // Only the local protocol lookup runs on display. Refresh after every attempted
 // update, even if it was already an emergency, and discard earlier responses.
 useEffect(()=>{
  setReviewed(null);
  if(!data?.emergency||sendingFollowup)return;
  let active=true;
  assessmentApi.reviewedPrecautions(id).then(({data:current})=>{
   if(active)setReviewed(current);
  }).catch(()=>{if(active)setReviewed({unavailable:true})});
  return()=>{active=false};
 },[id,data?.emergency,sendingFollowup]);
 useEffect(()=>()=>{requestVersion.current++},[]);
 const requestExplanation=async()=>{
  if(!data?.emergency||loadingMore||sendingFollowup)return;
  const version=++requestVersion.current;
  setAdditional(null);setLoadingMore(true);
  try{
   const response=await assessmentApi.emergencyExplanation(id,true);
   if(requestVersion.current===version)setAdditional(response.data);
  }catch{
   if(requestVersion.current===version)setAdditional({serviceMode:'OPTIONAL_GUIDANCE_UNAVAILABLE'});
  }finally{
   if(requestVersion.current===version)setLoadingMore(false);
  }
 };
 const escalate=async()=>{if(!data?.emergencyEventId)return;setBusy(true);setError('');try{const r=await emergencyApi.escalate(data.emergencyEventId);setEvent(r.data)}catch(e){setError(te?'అత్యవసర అభ్యర్థన పంపలేకపోయాం. వెంటనే పశువైద్యుడికి కాల్ చేయండి.':'Emergency request could not be sent. Contact a veterinarian directly now.')}finally{setBusy(false)}};
 const findNearby=()=>{setVets([]);if(!navigator.geolocation){setVetStatus(te?'మీ స్థానం తెలియలేదు. జాబితాలో పశువైద్యుల సంప్రదింపు వివరాలు చూడండి.':'Location is unavailable here. Open the veterinarian directory to search manually.');return}setFindingVets(true);setVetStatus(te?'మీ స్థానం తెలుసుకుంటున్నాం. వేచి ఉండకుండా పశువైద్యుడికి కాల్ చేయండి.':'Getting your location. You can call a veterinarian without waiting for this search.');navigator.geolocation.getCurrentPosition(async p=>{try{const r=await vetApi.nearby(p.coords.latitude,p.coords.longitude,50);setVets(r.data);setVetStatus(te?(r.data.length?'సంప్రదింపు వివరాలు పంచుకునేందుకు అంగీకరించిన ధృవీకృత క్లినిక్‌లు మాత్రమే చూపిస్తున్నాం.':'50 కి.మీ. పరిధిలో వివరాలు పంచుకున్న క్లినిక్‌లు లేవు. వెంటనే స్థానిక పశువైద్యుడికి కాల్ చేయండి.'):r.data.length?'Only active, verified clinics that opted into contact sharing are shown.':'No opted-in verified clinics were found within 50 km. Call a local veterinarian or animal-health service now.')}catch{setVetStatus(te?'పశువైద్యుల వివరాలు ఇప్పుడు అందుబాటులో లేవు. వెంటనే స్థానిక పశువైద్యుడికి కాల్ చేయండి.':'Verified veterinarian search is unavailable. Call a local veterinarian now.')}finally{setFindingVets(false)}},()=>{setVetStatus(te?'మీ స్థానం తెలియలేదు. పశువైద్యుల జాబితా చూడండి లేదా వెంటనే స్థానిక పశువైద్యుడికి కాల్ చేయండి.':'Could not get your location. Open the directory to search manually, or call a local veterinarian now.');setFindingVets(false)},{enableHighAccuracy:false,timeout:10000,maximumAge:60000})};
 const queued=useReadySubmission({scope:'case-message.'+id+'.'+user?.id,enabled:!!user?.id&&!!data,
  send:(payload,key)=>assessmentApi.followup(id,payload.message,payload.consent,key),
  onSuccess:async response=>{
   clearDraft('followup.'+id,'farmer.'+user?.id);
   const update=response.data;
   setData(current=>({...current,emergency:update.emergency,result:{...update.result,conversationMessages:update.messages},emergencyEventId:update.emergencyEventId}));
   if(update.emergencyEventId){try{const events=await emergencyApi.list();setEvent(events.data.find(x=>x.id===update.emergencyEventId)||null)}catch{}}
   setFollowup('');setAiConsent(false);
  },
  onError:()=>setError(te?'కొత్త వివరాలు నమోదు కాలేదు. మళ్లీ ప్రయత్నించండి.':'Your update could not be saved. Please try again.')
 });
 const sending=queued.busy||sendingFollowup;
 const sendFollowup=e=>{
  e.preventDefault();if(sending)return;
  if(!followup.trim()){setError(te?'మీ వివరాలను నమోదు చేయండి.':'Enter an observation before sending.');return}
  requestVersion.current++;setAdditional(null);setLoadingMore(false);setReviewed(null);setError('');
  setSendingFollowup(true);
  queued.run({message:followup.trim(),consent:aiConsent&&!data.emergency&&!emergencyObservations({description:followup},language).length}).finally(()=>setSendingFollowup(false));
 };
 const setCaseStatus=async status=>{setStatusBusy(true);setError('');try{const r=await assessmentApi.status(id,status);setData(current=>({...current,result:{...current.result,caseStatus:r.data.caseStatus}}))}catch(e){setError(te?'కేసు స్థితి మార్చలేకపోయాం. మళ్లీ ప్రయత్నించండి.':'Case status could not be updated.')}finally{setStatusBusy(false)}};
 if(error&&!data)return <section className="result-state"><div className="error" role="alert"><Icon name="warning"/>{t.loadResultError}</div><p>{language==='te'?'మీ రికార్డు భద్రంగా ఉంచబడింది. తర్వాత మళ్లీ ప్రయత్నించండి.':'Your saved record is unchanged. Please try again later.'}</p><button className="button secondary" onClick={()=>setLoadAttempt(n=>n+1)}>{te?'మళ్లీ ప్రయత్నించండి':'Retry loading'}</button><Link className="button secondary" to="/history">{t.healthRecords}</Link></section>;
 if(!data)return <section className="result-state" role="status"><p>{te?'ఆరోగ్య సంభాషణను లోడ్ చేస్తున్నాం…':'Loading your health conversation…'}</p><div className="result-skeleton" aria-hidden="true"><i/><i/><div/></div><p>{te?'అత్యవసరమైతే వెంటనే పశువైద్యుడిని సంప్రదించండి.':'For urgent signs, contact a veterinarian now.'} <Link to="/vets">{te?'పరిచయాలు':'Find contacts'}</Link></p></section>;
 const r=data.result||{},emergency=Boolean(data.emergency),extra=additional||{};
 const warning=emergencyObservations({description:followup},language);
 const mode=extra.serviceMode;
 const sectionsToShow=sections.filter(([key])=>!(emergency&&['preventivePrecautions','immediateActions','thingsToAvoid','untilVetArrives','warningSigns'].includes(key))&&Array.isArray(r[key])&&r[key].some(x=>String(x).trim()));
 return <section className={'result result-page'+(!emergency?' routine-chat':'')}>
  {emergency&&<div className="emergency big" role="alert">
   <strong><Icon name="warning" size={22}/>{t.emergencyDetected}</strong>
   <span>{t.contactImmediately}</span>
   {Array.isArray(r.triggeredObservations)&&r.triggeredObservations.length>0&&<div><b>{t.whatTriggered}</b><ul>{r.triggeredObservations.map((x,i)=><li key={i}>{x}</li>)}</ul></div>}
   {data.emergencyEventId&&<button className="button primary" disabled={busy||Boolean(event&&event.status!=='DETECTED')} onClick={escalate}>{busy?(language==='te'?'అభ్యర్థన పంపుతోంది…':'Sending request…'):!event||event.status==='DETECTED'?t.requestUrgentContact:event?.status==='REQUESTED'?t.urgentRequestSent:`${language==='te'?'అత్యవసర స్థితి':'Emergency status'}: ${careLabel(event.status,language)}`}</button>}
   {event?.veterinarianName&&<p>{te?'స్వీకరించిన పశువైద్యులు':'Accepted by'} {event.veterinarianName}</p>}
   <button className="button secondary" onClick={findNearby} disabled={findingVets}>{findingVets?(language==='te'?'సమీప క్లినిక్‌లను వెతుకుతున్నాం…':'Finding nearby clinics…'):t.findVerifiedVets}</button>

   <Link to="/vets">{t.openVetDirectory}</Link>
   {event?.consultationId&&<Link to="/consultations">{te?'అత్యవసర సంప్రదింపులు తెరవండి':'Open emergency consultation'}</Link>}
   <p>{te?'స్థానం కోసం ఎదురు చూడకుండా వెంటనే స్థానిక పశువైద్యుడికి కాల్ చేయండి.':'For immediate care, call your local veterinarian or animal-health service. Do not delay for the location search.'}</p>
  </div>}
  {emergency&&reviewed?.unavailable&&<OfflinePrecautions observations={emergencyObservations({symptoms:data.symptoms,description:r.summary},language)} species={data.animalType} language={language}/>}
  {emergency&&reviewed?.unavailable&&<p className="notice" role="status">{te?'ఆమోదించిన సూచనలు ఉన్నాయో లేదో తనిఖీ చేయలేకపోయాం. వెంటనే పశువైద్యుడిని సంప్రదించండి.':'Unable to check approved instructions. Contact a veterinarian immediately.'}</p>}
  {emergency&&reviewed&&!reviewed.unavailable&&!reviewed.recommendations?.length&&<p className="notice">{language==='te'?'ఈ పరిస్థితికి నిర్దిష్ట ప్రథమ చికిత్స సూచనలు ఇంకా పశువైద్యుల ఆమోదం పొందలేదు. వెంటనే పశువైద్యుడిని సంప్రదించండి.':'Specific first-aid instructions have not yet been clinically approved for these signs. Contact a veterinarian immediately.'}</p>}
  {emergency&&<EmergencySupport language={language} observations={r.additionalObservations||[]} triggerKeys={r.triggerKeys||[]}/>}
  {emergency&&!r.conversationIntent&&<ReviewedPrecautions items={reviewed?.recommendations} language={language} focus={r.guidanceFocus||[]}/>}
  {r.serviceMode==='DEMO_RULE_BASED'&&<div className="notice"><strong>{te?'పరిమిత ప్రదర్శన కోసం మాత్రమే.':'Restricted demonstration guidance.'}</strong> {te?'మీరు ఇచ్చిన వివరాలనే తిరిగి చూపిస్తున్నాం. ఇది AI సమాధానం లేదా పశువైద్య సలహా కాదు.':'This restates reported observations. It is not live AI, a veterinary diagnosis or treatment advice.'}</div>}
  {r.serviceMode==='AI_CONSENT_REQUIRED'&&<div className="notice">{te?'AI సహాయం కోసం మీ అనుమతి అవసరం. అత్యవసర లక్షణాలకు వెంటనే పశువైద్యుడిని సంప్రదించండి.':'AI assistance requires your consent. You can add an observation with consent below.'}</div>}
  {r.serviceMode==='AI_NOT_CONFIGURED'&&<div className="notice">{te?'AI సేవ అందుబాటులో లేదు. అత్యవసర లక్షణాలను స్వతంత్రంగా తనిఖీ చేశాం.':'AI is unavailable. Emergency screening ran independently.'}</div>}
  {r.serviceMode==='RAG_SOURCES_UNAVAILABLE'&&<div className="notice">{t.noKnowledgeMatch}</div>}
  {r.serviceMode==='AI_PROVIDER_UNAVAILABLE'&&<div className="notice">{te?'ప్రస్తుతం AI వివరణ ఇవ్వలేకపోయాం. పశువైద్యుడిని సంప్రదించండి.':'An AI explanation is unavailable. Contact a veterinarian for advice.'}</div>}
  {r.serviceMode==='IMAGE_ANALYSIS_UNAVAILABLE'&&<div className="notice">{te?'ఫోటోను విశ్లేషించలేకపోయాం. లక్షణాలను వివరించి పశువైద్యుడిని సంప్రదించండి.':'The photo was not analyzed. Describe symptoms and consult a veterinarian.'}</div>}
  {r.imageAnalysisStatus==='NOT_ANALYZED_EMERGENCY_BYPASS'&&<div className="notice">{te?'ఫోటోను విశ్లేషించలేదు. అత్యవసర హెచ్చరికను వెంటనే చూపించాం.':'The photo was not analyzed. Emergency screening ran immediately.'}</div>}
  <ObservationStatus result={r} language={language}/>
  {r.latestFollowUp&&<ObservationStatus result={r.latestFollowUp} language={language}/>}
  {r.latestFollowUp?.followUpQuestions?.length>0&&<article><h2>{te?'తదుపరి ప్రశ్నలు':'Questions for this update'}</h2><ul>{r.latestFollowUp.followUpQuestions.map((q,i)=><li key={i}>{q}</li>)}</ul></article>}
  <VoiceControls language={language} text={r.summary||''}/>
  {['OPENAI_RAG','OLLAMA_RAG','GROQ_RAG'].includes(r.serviceMode)&&<div className="notice">{te?'పశువైద్యులు సమీక్షించిన వనరుల ఆధారంగా AI సారాంశం. ఇది నిర్ధారణ లేదా చికిత్స కాదు.':'AI summary grounded in veterinarian-reviewed sources. This is not a diagnosis or treatment plan.'}</div>}
  {error&&<div className="error" role="alert">{error}</div>}
  <p className="eyebrow">{te?'ఆరోగ్య సమాచారం':'HEALTH GUIDANCE'}</p>
  <div className={`risk ${r.riskLevel||data.riskLevel||'MODERATE'}`}><span>{t.riskLevel}</span><b>{careLabel(r.riskLevel||data.riskLevel||(emergency?'EMERGENCY':'REVIEW'),language)}</b></div>
  {emergency&&<h1>{r.summary||(te?'ఈ లక్షణాలను పశువైద్యుడికి వివరించండి.':'A veterinarian should evaluate these observations.')}</h1>}
  <p className="vet-call">{t.veterinaryAttention}: <strong>{careLabel(r.vetRecommendation||data.vetRecommendation||(emergency?'EMERGENCY':'RECOMMENDED'),language)}</strong></p>
  <article className="case-status"><h2>{language==='te'?'కేసు పురోగతి':'Case progress'}</h2><p>{careLabel(r.caseStatus||'ONGOING',language)}</p><div className="actions"><button className="button secondary" disabled={statusBusy||r.caseStatus==='ONGOING'} onClick={()=>setCaseStatus('ONGOING')}>{language==='te'?'కొనసాగుతోంది':'Ongoing'}</button><button className="button secondary" disabled={statusBusy||r.caseStatus==='RECOVERING'} onClick={()=>setCaseStatus('RECOVERING')}>{language==='te'?'కోలుకుంటోంది':'Recovering'}</button><button className="button secondary" disabled={statusBusy||r.caseStatus==='RESOLVED'} onClick={()=>setCaseStatus('RESOLVED')}>{language==='te'?'పరిష్కరించబడింది':'Resolved'}</button></div><small>{language==='te'?'ఈ స్థితిని మీరు ఎంచుకుంటారు; AI కోలుకున్నట్లు నిర్ణయించదు.':'You control this status; AI does not decide that the animal has recovered.'}</small></article>
  {sectionsToShow.length>0&&<div className="result-grid">{sectionsToShow.map(([key,title])=><article key={key}><h2>{t[title]||title}</h2><ul>{r[key].filter(x=>String(x).trim()).map((x,i)=><li key={i}>{x}</li>)}</ul></article>)}</div>}
  {Array.isArray(r.observationsToTellVeterinarian)&&r.observationsToTellVeterinarian.length>0&&<article><h2>{t.whatToTellVet}</h2><ul>{r.observationsToTellVeterinarian.map((x,i)=><li key={i}>{observationLabel(x,language)}</li>)}</ul></article>}
  {Array.isArray(r.followUpQuestions)&&r.followUpQuestions.length>0&&<article><h2>{t.followUpQuestions}</h2><ul>{r.followUpQuestions.map((x,i)=><li key={i}>{x}</li>)}</ul><p>{language==='te'?'సమాధానాలు సేకరించడానికి అత్యవసర సంప్రదింపును ఆలస్యం చేయవద్దు.':'Do not delay urgent contact while gathering answers.'}</p></article>}
  <article className="case-conversation"><h2>{language==='te'?'ఈ ఆరోగ్య కేసు':'This health case'}</h2><HealthChatThread messages={r.conversationMessages||[]} language={language} initialReply={!emergency?r.summary:''}/>{emergency&&r.conversationIntent&&<ReviewedPrecautions items={reviewed?.recommendations} language={language} focus={r.guidanceFocus||[]}/>}<form onSubmit={sendFollowup}><RequestProgress busy={sending} language={language} consent={aiConsent}/><label htmlFor="case-followup">{language==='te'?'కొత్తగా గమనించినది లేదా మార్పు':'Add a new observation or change'}</label><PrivateDraft scope={'followup.'+id} owner={'farmer.'+user?.id} language={language} value={{message:followup}} onRestore={v=>setFollowup(v.message||'')}/><VoiceControls language={language} onText={text=>setFollowup(old=>(old+' '+text).trim().slice(0,1000))}/><textarea id="case-followup" disabled={sending} value={followup} onChange={e=>setFollowup(e.target.value)} maxLength={1000} placeholder={language==='te'?'జంతువు ఇప్పుడు ఎలా ఉంది?':'How is the animal doing now?'}/>{warning.length>0&&<div className="care-inline-urgent" role="alert"><strong>{t.emergencyDetected}</strong><p>{t.contactImmediately}</p><ul>{warning.map(x=><li key={x.key}>{x.label}</li>)}</ul><a href="tel:1962">{te?'ఆంధ్రప్రదేశ్‌లో 1962కు కాల్ చేయండి':'Call 1962 in Andhra Pradesh'}</a></div>}{!emergency&&warning.length===0&&<label className="checkbox"><input type="checkbox" checked={aiConsent} onChange={e=>setAiConsent(e.target.checked)}/><span>{language==='te'?'ఈ వివరాలు మరియు సంబంధిత జంతు చరిత్రను ప్రశ్నల ఎంపిక కోసం Groqకు పంపడానికి అంగీకరిస్తున్నాను.':'I agree to share this update and relevant animal history with Groq to select clarification questions.'}</span></label>}<button className="button secondary" disabled={sending}>{sending?(language==='te'?'నమోదు చేస్తోంది…':'Saving…'):(language==='te'?'వివరాలు జోడించండి':'Add observation')}</button>{emergency&&<small>{language==='te'?'వైద్య సహాయం కోసం వేచి ఉండకండి.':'Do not delay veterinary contact for this chat.'}</small>}</form></article>
  {emergency&&<EmergencyClarifications key={id+':'+(r.conversationMessages||[]).length} language={language} request={()=>assessmentApi.emergencyQuestions(id,true)}/>}
  {emergency&&<article aria-live="polite">
   <h2>{t.optionalReviewedGuidance}</h2>
   {!additional&&!loadingMore&&<>
    <p id="ai-explanation-consent">{te?'ఈ బటన్ నొక్కితే, పశువైద్యులు సమీక్షించిన వనరులు ఉన్నప్పుడు ఈ కేసు వివరాలను AI వివరణ కోసం Groqకు పంపేందుకు మీరు అంగీకరిస్తారు. వైద్య సహాయం కోసం వేచి ఉండవద్దు.':'By requesting an explanation, you consent to sharing this case with Groq when veterinarian-reviewed sources are available. Do not wait for this explanation to seek care.'}</p>
    <button type="button" className="button secondary" aria-describedby="ai-explanation-consent" onClick={requestExplanation} disabled={sendingFollowup}>{te?'AI వివరణ కోరండి':'Request AI explanation'}</button>
   </>}
   {loadingMore&&<p>{te?'వివరణ కోసం చూస్తున్నాం. వెంటనే పశువైద్యుడిని సంప్రదించండి.':'Checking for an explanation. Contact a veterinarian now.'}</p>}
   {additional&&(['OPENAI_RAG','OLLAMA_RAG','GROQ_RAG'].includes(mode)&&extra.additionalExplanation&&extra.dataSources?.length>0?<><p><strong>{te?'సమీక్షించిన వనరుల ఆధారంగా AI వివరణ. ఇది నిర్ధారణ కాదు.':'AI explanation based on reviewed sources. This is not a diagnosis.'}</strong> {extra.additionalExplanation}</p>
    {extra.followUpQuestions?.length>0&&<ul>{extra.followUpQuestions.map((q,i)=><li key={i}>{q}</li>)}</ul>}
    <ul>{extra.dataSources.map((s,i)=><li key={i}>{s.sourceUrl?<a href={s.sourceUrl} target="_blank" rel="noreferrer">{s.title}</a>:s.title}</li>)}</ul></>:<p>{mode==='RAG_SOURCES_UNAVAILABLE'?t.noKnowledgeMatch:mode==='AI_PROVIDER_UNAVAILABLE'?t.aiUnavailable:mode==='AI_NOT_CONFIGURED'?t.aiDisabled:(te?'ప్రస్తుతం AI వివరణ అందుబాటులో లేదు. వెంటనే పశువైద్యుడిని సంప్రదించండి.':'The optional AI explanation is unavailable. Contact a veterinarian immediately.')}</p>)}
  </article>}
  {vetStatus&&<article aria-live="polite"><h2>{te?'సమీపంలోని ధృవీకరించిన పశువైద్యులు':'Nearby verified veterinarians'}</h2><p>{vetStatus}</p>{vets.map((v,i)=><div key={`${v.name}-${i}`}><h3>{v.clinicName||v.name}</h3>{v.clinicName&&<p>{v.name}</p>}<p>{v.address}</p>{v.distanceKm!=null&&<p>{v.distanceKm} {te?'కి.మీ. దూరం (సరళరేఖలో అంచనా)':'km away (straight-line estimate)'}</p>}{v.phone&&<p><a href={`tel:${v.phone}`}>{te?'కాల్ చేయండి':'Call'} {v.phone}</a></p>}{v.mapsUrl&&<a href={v.mapsUrl} target="_blank" rel="noreferrer">{te?'దారి చూడండి':'Directions'}</a>}</div>)}</article>}
  {Array.isArray(r.dataSources)&&r.dataSources.length>0&&<article><h2>{t.reviewedSourcesUsed}</h2><ul>{r.dataSources.map((source,i)=><li key={i}>{source.sourceUrl?<a href={source.sourceUrl} target="_blank" rel="noreferrer">{source.title}</a>:source.title}</li>)}</ul></article>}
  <Disclaimer/><Link className="button primary result-continue" to="/assessment">{t.startAnotherCheck}<Icon name="arrow" size={18}/></Link>
 </section>;
}
