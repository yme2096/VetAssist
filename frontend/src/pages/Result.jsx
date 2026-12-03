import {useEffect,useState} from 'react';
import {Link,useParams} from 'react-router-dom';
import {assessmentApi,emergencyApi,vetApi} from '../services/api';
import {Disclaimer} from '../components/Disclaimer';

const sections=[
 ['possibleConcerns','Possible concerns to discuss (not diagnoses)'],
 ['immediateActions','What you can safely do now'],
 ['thingsToAvoid','What not to do'],
 ['warningSigns','Warning signs — seek urgent help if present'],
 ['untilVetArrives','Until the veterinarian arrives'],
 ['preventivePrecautions','Preventive precautions']
];

export default function Result(){
 const {id}=useParams();
 const [data,setData]=useState(); const [event,setEvent]=useState(null); const [error,setError]=useState('');
 const [busy,setBusy]=useState(false); const [additional,setAdditional]=useState(null); const [loadingMore,setLoadingMore]=useState(false);
 const [vets,setVets]=useState([]); const [vetStatus,setVetStatus]=useState(''); const [findingVets,setFindingVets]=useState(false);
 useEffect(()=>{let active=true;assessmentApi.get(id).then(async response=>{if(!active)return;setData(response.data);if(response.data.emergencyEventId){try{const events=await emergencyApi.list();if(active)setEvent(events.data.find(x=>x.id===response.data.emergencyEventId)||null)}catch{}}}).catch(()=>{if(active)setError('This assessment could not be loaded.')});return()=>{active=false}},[id]);
 // Separate effect means the deterministic warning has already committed to the page before optional AI/RAG starts.
 useEffect(()=>{if(!data?.emergency)return;let active=true;const timer=setTimeout(()=>{setLoadingMore(true);assessmentApi.emergencyExplanation(id).then(r=>{if(active)setAdditional(r.data)}).catch(()=>{if(active)setAdditional({serviceMode:'OPTIONAL_GUIDANCE_UNAVAILABLE'})}).finally(()=>{if(active)setLoadingMore(false)})},0);return()=>{active=false;clearTimeout(timer)}},[data?.id,id]);
 const escalate=async()=>{if(!data?.emergencyEventId)return;setBusy(true);setError('');try{const r=await emergencyApi.escalate(data.emergencyEventId);setEvent(r.data)}catch(e){setError(e.response?.data?.message||'Emergency request could not be sent. Contact a veterinarian directly now.')}finally{setBusy(false)}};
 const findNearby=()=>{if(!navigator.geolocation){setVetStatus('Location is unavailable here. Open the veterinarian directory and enter coordinates.');return}setFindingVets(true);setVetStatus('Getting your location. You can call a veterinarian without waiting for this search.');navigator.geolocation.getCurrentPosition(async p=>{try{const r=await vetApi.nearby(p.coords.latitude,p.coords.longitude,50);setVets(r.data);setVetStatus(r.data.length?'Only active, verified clinics that opted into contact sharing are shown.':'No opted-in verified clinics were found within 50 km. Call a local veterinarian or animal-health service now.')}catch{setVetStatus('Verified veterinarian search is unavailable. Call a local veterinarian now.')}finally{setFindingVets(false)}},()=>{setVetStatus('Location permission was denied. Open the directory to enter coordinates, or call a local veterinarian now.');setFindingVets(false)},{enableHighAccuracy:false,timeout:10000,maximumAge:60000})};
 if(error&&!data)return <div className="error">{error}</div>;
 if(!data)return <p>Loading health guidance…</p>;
 const r=data.result||{},emergency=Boolean(data.emergency),extra=additional||r.additionalGuidance||{};
 const mode=extra.serviceMode;
 const sectionsToShow=sections.filter(([key])=>Array.isArray(r[key])&&r[key].some(x=>String(x).trim()));
 return <section className="result">
  {r.serviceMode==='DEMO_RULE_BASED'&&<div className="notice"><strong>Restricted demonstration guidance.</strong> This personalized text restates reported observations and is not live AI, veterinary-reviewed advice, diagnosis, or treatment.</div>}
  {r.serviceMode==='AI_NOT_CONFIGURED'&&<div className="notice"><strong>AI is not configured.</strong> Emergency screening ran without AI assessment.</div>}
  {r.serviceMode==='IMAGE_ANALYSIS_UNAVAILABLE'&&<div className="notice"><strong>Image not analyzed.</strong> Vision is not enabled for this provider. Describe symptoms and consult a veterinarian.</div>}
  {r.imageAnalysisStatus==='NOT_ANALYZED_EMERGENCY_BYPASS'&&<div className="notice"><strong>Image not analyzed.</strong> Deterministic emergency rules ran without waiting for an AI model.</div>}
  {(r.serviceMode==='OPENAI_RAG'||r.serviceMode==='OLLAMA_RAG'||r.serviceMode==='GROQ_RAG')&&<div className="notice"><strong>AI summary grounded in veterinarian-reviewed sources.</strong> Emergency screening cannot be overridden by AI. This is not a diagnosis or treatment plan.</div>}
  {emergency&&<div className="emergency big" role="alert">
   <strong>⚠️ Emergency warning signs were detected.</strong>
   <span>Do not wait for AI or an online response. Contact a veterinarian immediately.</span>
   {Array.isArray(r.triggeredObservations)&&r.triggeredObservations.length>0&&<div><b>What triggered this warning</b><ul>{r.triggeredObservations.map((x,i)=><li key={i}>{x}</li>)}</ul></div>}
   <button className="button primary" disabled={busy||Boolean(event&&event.status!=='DETECTED')} onClick={escalate}>{busy?'Sending request…':event?.status==='DETECTED'?'Request urgent veterinarian contact':event?.status==='REQUESTED'?'Urgent request sent':`Emergency status: ${event?.status||'DETECTED'}`}</button>
   {event?.veterinarianName&&<p>Accepted by {event.veterinarianName}</p>}
   <button className="button" onClick={findNearby} disabled={findingVets}>{findingVets?'Finding nearby clinics…':'Find verified veterinarians near me'}</button>
   <Link to="/vets">Open veterinarian directory</Link>
   {event?.consultationId&&<Link to="/consultations">Open emergency consultation</Link>}
   <p>For immediate care, call your local veterinarian or animal-health service. Do not delay for the location search.</p>
  </div>}
  {error&&<div className="error">{error}</div>}
  <p className="eyebrow">HEALTH GUIDANCE</p>
  <div className={`risk ${r.riskLevel||data.riskLevel||'MODERATE'}`}><span>Risk level</span><b>{r.riskLevel||data.riskLevel}</b></div>
  <h1>{r.summary||'A veterinarian should evaluate these observations.'}</h1>
  <p className="vet-call">Veterinary attention: <strong>{(r.vetRecommendation||data.vetRecommendation||'RECOMMENDED').replaceAll('_',' ')}</strong></p>
  {sectionsToShow.length>0&&<div className="result-grid">{sectionsToShow.map(([key,title])=><article key={key}><h2>{title}</h2><ul>{r[key].filter(x=>String(x).trim()).map((x,i)=><li key={i}>{x}</li>)}</ul></article>)}</div>}
  {Array.isArray(r.observationsToTellVeterinarian)&&r.observationsToTellVeterinarian.length>0&&<article><h2>What to tell the veterinarian</h2><ul>{r.observationsToTellVeterinarian.map((x,i)=><li key={i}>{x}</li>)}</ul></article>}
  {Array.isArray(r.followUpQuestions)&&r.followUpQuestions.length>0&&<article><h2>Useful follow-up questions</h2><ul>{r.followUpQuestions.map((x,i)=><li key={i}>{x}</li>)}</ul><p>Do not delay urgent contact while gathering answers.</p></article>}
  {emergency&&<article aria-live="polite"><h2>Optional reviewed guidance</h2>{loadingMore&&<p>Checking for veterinarian-reviewed sources… The emergency warning remains active.</p>}{['OPENAI_RAG','OLLAMA_RAG','GROQ_RAG'].includes(mode)?<><p><strong>AI explanation from a configured provider and reviewed sources. Not a diagnosis:</strong> {extra.additionalExplanation}</p>{extra.followUpQuestions?.length>0&&<ul>{extra.followUpQuestions.map((q,i)=><li key={i}>{q}</li>)}</ul>}{extra.dataSources?.length>0&&<ul>{extra.dataSources.map((s,i)=><li key={i}>{s.sourceUrl?<a href={s.sourceUrl} target="_blank" rel="noreferrer">{s.title}</a>:s.title}</li>)}</ul>}</>:<p>{mode==='RAG_SOURCES_UNAVAILABLE'?'No veterinarian-reviewed knowledge source matched, so no possible causes or extra precautions are presented.':mode==='AI_PROVIDER_UNAVAILABLE'?'The configured live AI provider is unavailable or failed output checks. The rule-based emergency warning remains active.':mode==='AI_NOT_CONFIGURED'?'Live AI is disabled for this restricted demonstration.':mode==='DEMO_RULE_BASED'?'This restricted demonstration does not use its demo response as live AI.':'Optional reviewed guidance is unavailable.'}</p>}{extra.preventivePrecautions?.length>0&&<><h3>Veterinarian-reviewed precautions</h3><ul>{extra.preventivePrecautions.map((x,i)=><li key={i}>{x}</li>)}</ul></>}{extra.precautionSources?.length>0&&<p>Reviewed source: {extra.precautionSources.map((s,i)=><span key={i}>{i>0?', ':''}{s.sourceUrl?<a href={s.sourceUrl} target="_blank" rel="noreferrer">{s.title}</a>:s.title}</span>)}</p>}</article>}
  {vetStatus&&<article aria-live="polite"><h2>Nearby verified veterinarians</h2><p>{vetStatus}</p>{vets.map((v,i)=><div key={`${v.name}-${i}`}><h3>{v.clinicName||v.name}</h3>{v.clinicName&&<p>{v.name}</p>}<p>{v.address}</p>{v.distanceKm!=null&&<p>{v.distanceKm} km away (straight-line estimate)</p>}{v.phone&&<p><a href={`tel:${v.phone}`}>Call {v.phone}</a></p>}{v.mapsUrl&&<a href={v.mapsUrl} target="_blank" rel="noreferrer">Directions</a>}</div>)}</article>}
  {Array.isArray(r.dataSources)&&r.dataSources.length>0&&<article><h2>Reviewed sources used</h2><ul>{r.dataSources.map((source,i)=><li key={i}>{source.sourceUrl?<a href={source.sourceUrl} target="_blank" rel="noreferrer">{source.title}</a>:source.title}</li>)}</ul></article>}
  <Disclaimer/><Link className="button primary" to="/assessment">Start another check</Link>
 </section>;
}
