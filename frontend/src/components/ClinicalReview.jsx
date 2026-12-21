import {useEffect,useState} from 'react';
import {clinicalApi} from '../services/api';

const fields={
  PROTOCOL:['instructionsEn','instructionsTe','contraindicationsEn','contraindicationsTe'],
  MEDICINE:['indications','contraindications','concentration','administrationRestrictions','milkWithdrawal','meatWithdrawal','labelReference']
};
const labels={instructionsEn:'Instructions in English',instructionsTe:'Instructions in Telugu',contraindicationsEn:'Contraindications in English',contraindicationsTe:'Contraindications in Telugu',administrationRestrictions:'Administration restrictions',milkWithdrawal:'Milk withdrawal from approved label',meatWithdrawal:'Meat withdrawal from approved label',labelReference:'Product label and jurisdiction'};
const blank=()=>({recordType:'PROTOCOL',topic:'BLOAT',species:'Cow',title:'',content:{sources:[]}});
export default function ClinicalReview({reviewer=false}){
 const [rows,setRows]=useState([]),[draft,setDraft]=useState(blank),[revision,setRevision]=useState(null),[source,setSource]=useState(''),[notes,setNotes]=useState({}),[error,setError]=useState(''),[busy,setBusy]=useState(false);
 const load=()=>clinicalApi.list().then(r=>setRows(r.data)).catch(()=>setError('Clinical records could not be loaded.'));
 useEffect(()=>{load()},[]);
 const useBloatDraft=()=>{setRevision(null);setDraft({recordType:'PROTOCOL',topic:'BLOAT',species:'Cow',title:'Suspected ruminal bloat — review draft',content:{instructionsEn:'Contact a veterinarian immediately. Keep people safe and avoid stressful handling. Tell the veterinarian when swelling began, whether breathing or standing has changed, and what the animal recently ate.',contraindicationsEn:'Do not force anything by mouth or attempt invasive procedures without direct veterinary instruction. Do not delay urgent contact while collecting details.',instructionsTe:'వెంటనే పశువైద్యుడిని సంప్రదించండి. మనుషుల భద్రతను చూసుకోండి, జంతువుకు ఒత్తిడి కలిగించే విధంగా వ్యవహరించవద్దు. పొట్ట ఎప్పుడు ఉబ్బింది, శ్వాస లేదా నిలబడే తీరు మారిందా, ఇటీవల ఏమి తిన్నదో పశువైద్యుడికి చెప్పండి.',contraindicationsTe:'పశువైద్యుడి ప్రత్యక్ష సూచన లేకుండా నోటిలోకి బలవంతంగా ఏమీ పోయవద్దు లేదా శరీరంలోకి పరికరాలు పెట్టవద్దు. వివరాల కోసం అత్యవసర సంప్రదింపును ఆలస్యం చేయవద్దు.'}});setSource('https://www.msdvetmanual.com/digestive-system/diseases-of-the-ruminant-forestomach/bloat-in-ruminants\nhttps://www.fao.org/4/t0690e/t0690e05.htm');setError('Draft loaded for professional review. Check the wording, translation, species and sources before submitting.');};
 const update=(key,value)=>setDraft(d=>({...d,[key]:value}));
 const content=(key,value)=>setDraft(d=>({...d,content:{...d.content,[key]:value}}));
 const submit=async e=>{e.preventDefault();setBusy(true);setError('');try{
   const payload={...draft,content:{...draft.content,sources:source.split(/\n/).map(x=>x.trim()).filter(Boolean)}};
   if(revision)await clinicalApi.correct(revision,payload);else await clinicalApi.submit(payload);
   setDraft(blank());setSource('');setRevision(null);await load();
 }catch(e){setError(e.response?.data?.message||'Could not save the draft.')}finally{setBusy(false)}};
 const correct=r=>{setRevision(r.id);setDraft({recordType:r.recordType,topic:r.topic,species:r.species,title:r.title,content:r.content});setSource((r.content.sources||[]).join('\n'));window.scrollTo(0,0)};
 const withdraw=async id=>{setBusy(true);setError('');try{await clinicalApi.withdraw(id,notes[id]||'');await load()}catch(e){setError(e.response?.data?.message||'Withdrawal could not be saved.')}finally{setBusy(false)}};
 const decide=async(id,approve,language)=>{setBusy(true);setError('');try{await clinicalApi.review(id,approve,notes[id+'.'+(language||'medicine')]||'',language);await load()}catch(e){setError(e.response?.data?.message||'Review could not be saved.')}finally{setBusy(false)}};
 const exportDraft=()=>{
   const body=['VETASSIST — UNAPPROVED PROFESSIONAL REVIEW DRAFT',draft.title,'Topic: '+draft.topic,'Species: '+draft.species,
     ...Object.entries(draft.content).filter(([k])=>k!=='sources').map(([k,v])=>k+'\\n'+v),'Sources:',source,
     'For qualified veterinary review only. No clinical approval has been recorded.'].join('\\n\\n').replaceAll('\\n','\n');
   const url=URL.createObjectURL(new Blob([body],{type:'text/plain;charset=utf-8'}));
   const a=document.createElement('a');a.href=url;a.download='vetassist-protocol-review-draft.txt';a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);
 };
 return <section className="card clinical-review"><h2>Clinical review</h2><p>Only approved protocols can appear in emergency guidance. Medicine records remain in this professional workspace.</p>
 {error&&<p role="alert" className="error">{error}</p>}
 <button type="button" className="button" onClick={useBloatDraft}>Load bloat review draft</button>
 <form className="auth-form" onSubmit={submit}><h3>{revision?'Correct this version':'Prepare a draft'}</h3>
 <label>Record type<select disabled={!!revision} value={draft.recordType} onChange={e=>{setDraft({...blank(),recordType:e.target.value,topic:e.target.value==='MEDICINE'?'MEDICINE':'BLOAT'})}}><option>PROTOCOL</option><option>MEDICINE</option></select></label>
 <label>Topic key<input required disabled={!!revision} value={draft.topic} onChange={e=>update('topic',e.target.value.toUpperCase())}/></label>
 <label>Species<input required disabled={!!revision} value={draft.species} onChange={e=>update('species',e.target.value)}/></label>
 <label>Title<input required value={draft.title} onChange={e=>update('title',e.target.value)}/></label>
 {fields[draft.recordType].map(k=><label key={k}>{labels[k]||k}<textarea required maxLength={4000} value={draft.content[k]||''} onChange={e=>content(k,e.target.value)}/></label>)}
 <label>Source URLs, one HTTPS URL per line<textarea required value={source} onChange={e=>setSource(e.target.value)}/></label>
 <button type="button" className="button" onClick={exportDraft}>Export draft for veterinary review</button>
 <button className="button primary" disabled={busy}>Submit for independent review</button>
 {revision&&<button type="button" className="button" onClick={()=>{setRevision(null);setDraft(blank());setSource('')}}>Cancel correction</button>}</form>
 <h3>Awaiting review</h3><p>{rows.filter(r=>r.status==='PENDING').length} pending versions</p>
 <h3>Versions</h3>{rows.map(r=><article className="card" key={r.id}><h4>{r.title} · v{r.version}</h4><p>{r.recordType} · {r.species} · {r.status}</p>
 {Object.entries(r.content).filter(([k])=>k!=='sources').map(([k,v])=><p key={k}><strong>{labels[k]||k}</strong> {String(v)}</p>)}
 {(r.content.sources||[]).map(url=><p key={url}><a href={url} target="_blank" rel="noreferrer">{url}</a></p>)}
 {r.reviewerLicense&&<p>Reviewer license {r.reviewerLicense} · {new Date(r.reviewedAt).toLocaleDateString()}</p>}
 <button className="button" onClick={()=>correct(r)}>Prepare correction</button>
 {reviewer&&r.status==='APPROVED'&&<><label>Reason for withdrawal<textarea value={notes[r.id]||''} onChange={e=>setNotes({...notes,[r.id]:e.target.value})}/></label><button className="button" disabled={busy||!notes[r.id]?.trim()} onClick={()=>withdraw(r.id)}>Withdraw published version</button></>}
 {r.withdrawalNote&&<p>Withdrawal reason {r.withdrawalNote}</p>}
 {reviewer&&r.status==='PENDING'&&(r.recordType==='PROTOCOL'?['en','te']:['medicine']).map(lang=>{
   const key=r.id+'.'+lang, reviewed=r.languageReviews?.[lang];
   return <fieldset key={lang}><legend>{lang==='en'?'English review':lang==='te'?'Telugu review':'Medicine review'}</legend>
     {reviewed?<p>Reviewed by {reviewed.license} · {new Date(reviewed.reviewedAt).toLocaleDateString()}</p>:<>
       <label>Review note<textarea maxLength={900} value={notes[key]||''} onChange={e=>setNotes({...notes,[key]:e.target.value})}/></label>
       <div className="actions"><button className="button primary" disabled={busy||!notes[key]?.trim()} onClick={()=>decide(r.id,true,lang==='medicine'?undefined:lang)}>Approve</button>
       <button className="button" disabled={busy||!notes[key]?.trim()} onClick={()=>decide(r.id,false,lang==='medicine'?undefined:lang)}>Reject version</button></div></>}
   </fieldset>
 })}</article>)}</section>;
}
