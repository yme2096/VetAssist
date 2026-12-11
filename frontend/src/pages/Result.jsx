import {useEffect,useState} from 'react';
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
 const {language,t}=useLanguage();
 const [data,setData]=useState(); const [event,setEvent]=useState(null); const [error,setError]=useState('');
 const [busy,setBusy]=useState(false); const [additional,setAdditional]=useState(null); const [loadingMore,setLoadingMore]=useState(false);
 const [vets,setVets]=useState([]); const [vetStatus,setVetStatus]=useState(''); const [findingVets,setFindingVets]=useState(false);
 useEffect(()=>{let active=true;assessmentApi.get(id).then(async response=>{if(!active)return;setData(response.data);if(response.data.emergencyEventId){try{const events=await emergencyApi.list();if(active)setEvent(events.data.find(x=>x.id===response.data.emergencyEventId)||null)}catch{}}}).catch(()=>{if(active)setError('This assessment could not be loaded.')});return()=>{active=false}},[id]);
 // Separate effect means the deterministic warning has already committed to the page before optional AI/RAG starts.
 useEffect(()=>{if(!data?.emergency)return;let active=true;const timer=setTimeout(()=>{setLoadingMore(true);assessmentApi.emergencyExplanation(id).then(r=>{if(active)setAdditional(r.data)}).catch(()=>{if(active)setAdditional({serviceMode:'OPTIONAL_GUIDANCE_UNAVAILABLE'})}).finally(()=>{if(active)setLoadingMore(false)})},0);return()=>{active=false;clearTimeout(timer)}},[data?.id,id]);
 const escalate=async()=>{if(!data?.emergencyEventId)return;setBusy(true);setError('');try{const r=await emergencyApi.escalate(data.emergencyEventId);setEvent(r.data)}catch(e){setError(e.response?.data?.message||'Emergency request could not be sent. Contact a veterinarian directly now.')}finally{setBusy(false)}};
 const findNearby=()=>{if(!navigator.geolocation){setVetStatus('Location is unavailable here. Open the veterinarian directory and enter coordinates.');return}setFindingVets(true);setVetStatus('Getting your location. You can call a veterinarian without waiting for this search.');navigator.geolocation.getCurrentPosition(async p=>{try{const r=await vetApi.nearby(p.coords.latitude,p.coords.longitude,50);setVets(r.data);setVetStatus(r.data.length?'Only active, verified clinics that opted into contact sharing are shown.':'No opted-in verified clinics were found within 50 km. Call a local veterinarian or animal-health service now.')}catch{setVetStatus('Verified veterinarian search is unavailable. Call a local veterinarian now.')}finally{setFindingVets(false)}},()=>{setVetStatus('Location permission was denied. Open the directory to enter coordinates, or call a local veterinarian now.');setFindingVets(false)},{enableHighAccuracy:false,timeout:10000,maximumAge:60000})};
 if(error&&!data)return <section className="result-state"><div className="error" role="alert"><Icon name="warning"/>{t.loadResultError}</div><p>{language==='te'?'మీ రికార్డు భద్రంగా ఉంచబడింది. తర్వాత మళ్లీ ప్రయత్నించండి.':'Your saved record is unchanged. Please try again later.'}</p><Link className="button secondary" to="/history">{t.healthRecords}</Link></section>;
 if(!data)return <section className="result-skeleton" aria-label={language==='te'?'ఆరోగ్య ఫలితాన్ని లోడ్ చేస్తున్నాం':'Loading health guidance'}><i/><i/><i/><div/><div/></section>;
 const r=data.result||{},emergency=Boolean(data.emergency),extra=additional||r.additionalGuidance||{};
 const mode=extra.serviceMode;
 const sectionsToShow=sections.filter(([key])=>Array.isArray(r[key])&&r[key].some(x=>String(x).trim()));
 return <section className="result result-page">
  {r.serviceMode==='DEMO_RULE_BASED'&&<div className="notice"><strong>Restricted demonstration guidance.</strong> This personalized text restates reported observations and is not live AI, veterinary-reviewed advice, diagnosis, or treatment.</div>}
  {r.serviceMode==='AI_NOT_CONFIGURED'&&<div className="notice"><strong>AI is not configured.</strong> Emergency screening ran without AI assessment.</div>}
  {r.serviceMode==='IMAGE_ANALYSIS_UNAVAILABLE'&&<div className="notice"><strong>Image not analyzed.</strong> Vision is not enabled for this provider. Describe symptoms and consult a veterinarian.</div>}
  {r.imageAnalysisStatus==='NOT_ANALYZED_EMERGENCY_BYPASS'&&<div className="notice"><strong>Image not analyzed.</strong> Deterministic emergency rules ran without waiting for an AI model.</div>}
  {(r.serviceMode==='OPENAI_RAG'||r.serviceMode==='OLLAMA_RAG'||r.serviceMode==='GROQ_RAG')&&<div className="notice"><strong>AI summary grounded in veterinarian-reviewed sources.</strong> Emergency screening cannot be overridden by AI. This is not a diagnosis or treatment plan.</div>}
  {emergency&&<div className="emergency big" role="alert">
   <strong><Icon name="warning" size={22}/>{t.emergencyDetected}</strong>
   <span>{t.contactImmediately}</span>
   {Array.isArray(r.triggeredObservations)&&r.triggeredObservations.length>0&&<div><b>{t.whatTriggered}</b><ul>{r.triggeredObservations.map((x,i)=><li key={i}>{x}</li>)}</ul></div>}
   <button className="button primary" disabled={busy||Boolean(event&&event.status!=='DETECTED')} onClick={escalate}>{busy?(language==='te'?'అభ్యర్థన పంపుతోంది…':'Sending request…'):event?.status==='DETECTED'?t.requestUrgentContact:event?.status==='REQUESTED'?t.urgentRequestSent:`${language==='te'?'అత్యవసర స్థితి':'Emergency status'}: ${event?.status||'DETECTED'}`}</button>
   {event?.veterinarianName&&<p>Accepted by {event.veterinarianName}</p>}
   <button className="button secondary" onClick={findNearby} disabled={findingVets}>{findingVets?(language==='te'?'సమీప క్లినిక్‌లను వెతుకుతున్నాం…':'Finding nearby clinics…'):t.findVerifiedVets}</button>
   <Link to="/vets">{t.openVetDirectory}</Link>
   {event?.consultationId&&<Link to="/consultations">Open emergency consultation</Link>}
   <p>For immediate care, call your local veterinarian or animal-health service. Do not delay for the location search.</p>
  </div>}
  {error&&<div className="error">{error}</div>}
  <p className="eyebrow">HEALTH GUIDANCE</p>
  <div className={`risk ${r.riskLevel||data.riskLevel||'MODERATE'}`}><span>{t.riskLevel}</span><b>{r.riskLevel||data.riskLevel}</b></div>
  <h1>{r.summary||'A veterinarian should evaluate these observations.'}</h1>
  <p className="vet-call">{t.veterinaryAttention}: <strong>{(r.vetRecommendation||data.vetRecommendation||'RECOMMENDED').replaceAll('_',' ')}</strong></p>
  {sectionsToShow.length>0&&<div className="result-grid">{sectionsToShow.map(([key,title])=><article key={key}><h2>{t[title]||title}</h2><ul>{r[key].filter(x=>String(x).trim()).map((x,i)=><li key={i}>{x}</li>)}</ul></article>)}</div>}
  {Array.isArray(r.observationsToTellVeterinarian)&&r.observationsToTellVeterinarian.length>0&&<article><h2>{t.whatToTellVet}</h2><ul>{r.observationsToTellVeterinarian.map((x,i)=><li key={i}>{x}</li>)}</ul></article>}
  {Array.isArray(r.followUpQuestions)&&r.followUpQuestions.length>0&&<article><h2>{t.followUpQuestions}</h2><ul>{r.followUpQuestions.map((x,i)=><li key={i}>{x}</li>)}</ul><p>{language==='te'?'సమాధానాలు సేకరించడానికి అత్యవసర సంప్రదింపును ఆలస్యం చేయవద్దు.':'Do not delay urgent contact while gathering answers.'}</p></article>}
  {emergency&&<article aria-live="polite"><h2>{t.optionalReviewedGuidance}</h2>{loadingMore&&<p>{language==='te'?'పశువైద్య సమీక్షించిన వనరులను చూస్తున్నాం… అత్యవసర హెచ్చరిక కొనసాగుతుంది.':'Checking for veterinarian-reviewed sources… The emergency warning remains active.'}</p>}{['OPENAI_RAG','OLLAMA_RAG','GROQ_RAG'].includes(mode)?<><p><strong>{language==='te'?'కాన్ఫిగర్ చేసిన ప్రొవైడర్ మరియు సమీక్షించిన వనరుల ఆధారంగా AI వివరణ. ఇది నిర్ధారణ కాదు:':'AI explanation from a configured provider and reviewed sources. Not a diagnosis:'}</strong> {extra.additionalExplanation}</p>{extra.followUpQuestions?.length>0&&<ul>{extra.followUpQuestions.map((q,i)=><li key={i}>{q}</li>)}</ul>}{extra.dataSources?.length>0&&<ul>{extra.dataSources.map((s,i)=><li key={i}>{s.sourceUrl?<a href={s.sourceUrl} target="_blank" rel="noreferrer">{s.title}</a>:s.title}</li>)}</ul>}</>:<p>{mode==='RAG_SOURCES_UNAVAILABLE'?t.noKnowledgeMatch:mode==='AI_PROVIDER_UNAVAILABLE'?t.aiUnavailable:mode==='AI_NOT_CONFIGURED'?t.aiDisabled:mode==='DEMO_RULE_BASED'?(language==='te'?'ఈ పరిమిత ప్రదర్శనలో డెమో ప్రతిస్పందనను ప్రత్యక్ష AIగా చూపించము.':'This restricted demonstration does not present a demo response as live AI.'):(language==='te'?'ఐచ్ఛిక సమీక్షించిన మార్గదర్శకం అందుబాటులో లేదు.':'Optional reviewed guidance is unavailable.')}</p>}{extra.preventivePrecautions?.length>0&&<><h3>{t.preventivePrecautions}</h3><ul>{extra.preventivePrecautions.map((x,i)=><li key={i}>{x}</li>)}</ul></>}{extra.precautionSources?.length>0&&<p>{language==='te'?'సమీక్షించిన వనరు:':'Reviewed source:'} {extra.precautionSources.map((s,i)=><span key={i}>{i>0?', ':''}{s.sourceUrl?<a href={s.sourceUrl} target="_blank" rel="noreferrer">{s.title}</a>:s.title}</span>)}</p>}</article>}
  {vetStatus&&<article aria-live="polite"><h2>Nearby verified veterinarians</h2><p>{vetStatus}</p>{vets.map((v,i)=><div key={`${v.name}-${i}`}><h3>{v.clinicName||v.name}</h3>{v.clinicName&&<p>{v.name}</p>}<p>{v.address}</p>{v.distanceKm!=null&&<p>{v.distanceKm} km away (straight-line estimate)</p>}{v.phone&&<p><a href={`tel:${v.phone}`}>Call {v.phone}</a></p>}{v.mapsUrl&&<a href={v.mapsUrl} target="_blank" rel="noreferrer">Directions</a>}</div>)}</article>}
  {Array.isArray(r.dataSources)&&r.dataSources.length>0&&<article><h2>{t.reviewedSourcesUsed}</h2><ul>{r.dataSources.map((source,i)=><li key={i}>{source.sourceUrl?<a href={source.sourceUrl} target="_blank" rel="noreferrer">{source.title}</a>:source.title}</li>)}</ul></article>}
  <Disclaimer/><Link className="button primary result-continue" to="/assessment">{t.startAnotherCheck}<Icon name="arrow" size={18}/></Link>
 </section>;
}
