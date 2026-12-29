import EducationCatalog from './EducationCatalog';
import {useEffect,useState} from 'react';
import {clinicalApi} from '../services/api';

const medicineFields=['indications','contraindications','concentration','administrationRestrictions','milkWithdrawal','meatWithdrawal','labelReference'];
const fields=[['instructionsEn','English instructions'],['instructionsTe','Telugu instructions'],['contraindicationsEn','English contraindications'],['contraindicationsTe','Telugu contraindications'],['restrictionsEn','English restrictions'],['restrictionsTe','Telugu restrictions']];
const labels={administrationRestrictions:'Administration restrictions',milkWithdrawal:'Milk withdrawal from approved label',meatWithdrawal:'Meat withdrawal from approved label',labelReference:'Product label and jurisdiction'};
const categories={IMMEDIATE:'What to do immediately',AVOID:'What not to do',OBSERVE:'What to observe',WHEN_NO_VET:'When a veterinarian is unavailable',CONTACT_TRANSPORT:'Contact and transport'};
const recommendation=()=>({key:crypto.randomUUID(),category:'IMMEDIATE',title:'',instructionsEn:'',instructionsTe:'',contraindicationsEn:'',contraindicationsTe:'',restrictionsEn:'',restrictionsTe:'',sources:[]});
const blank=()=>({recordType:'PROTOCOL',topic:'BLOAT',species:'Cow',title:'',content:{recommendations:[recommendation()]}});
const urls=value=>value.split(/\n/).map(x=>x.trim()).filter(Boolean);

export default function ClinicalReview({reviewer=false}){
 const [rows,setRows]=useState([]),[draft,setDraft]=useState(blank),[revision,setRevision]=useState(null);
 const [notes,setNotes]=useState({}),[confirm,setConfirm]=useState({}),[error,setError]=useState(''),[busy,setBusy]=useState(false);
 const load=()=>clinicalApi.list().then(r=>setRows(r.data)).catch(()=>setError('Clinical records could not be loaded.'));
 useEffect(()=>{load()},[]);
 const update=(key,value)=>setDraft(d=>({...d,[key]:value}));
 const content=(key,value)=>setDraft(d=>({...d,content:{...d.content,[key]:value}}));
 const updateRec=(index,key,value)=>setDraft(d=>({...d,content:{...d.content,recommendations:d.content.recommendations.map((r,i)=>i===index?{...r,[key]:value}:r)}}));
 const setNote=(key,value)=>setNotes(n=>({...n,[key]:value}));
 const perform=async action=>{setBusy(true);setError('');try{await action();await load()}catch(e){setError(e.response?.data?.message||e.message||'The action could not be saved.')}finally{setBusy(false)}};
 const submit=e=>{e.preventDefault();perform(async()=>{if(revision)await clinicalApi.correct(revision,draft);else await clinicalApi.submit(draft);setDraft(blank());setRevision(null)})};
 const correct=r=>{
   let c=r.content;
   if(r.recordType==='PROTOCOL'&&!Array.isArray(c.recommendations))c={recommendations:[{...recommendation(),title:r.title,
     instructionsEn:c.instructionsEn||'',instructionsTe:c.instructionsTe||'',contraindicationsEn:c.contraindicationsEn||'',contraindicationsTe:c.contraindicationsTe||'',sources:c.sources||[]}]};
   setRevision(r.id);setDraft({recordType:r.recordType,topic:r.topic,species:r.species,title:r.title,content:c});window.scrollTo(0,0);
 };
 const template=async()=>{setBusy(true);setError('');try{const {data}=await clinicalApi.bloatTemplate();setRevision(null);setDraft(data);setError('Unapproved draft loaded. Review and correct every item and translation before submission.')}catch(e){setError(e.response?.data?.message||'Could not load the professional draft.')}finally{setBusy(false)}};
 const download=()=>{const blob=new Blob([JSON.stringify({status:'UNAPPROVED PROFESSIONAL DRAFT',...draft},null,2)],{type:'application/json'});const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download='vetassist-review-draft.json';a.click();setTimeout(()=>URL.revokeObjectURL(url),1000)};
 return <section className="card clinical-review"><h2>Clinical review</h2>
 <EducationCatalog/>
 <p>Review exact wording in each language. Only independently approved recommendations with both language decisions can be published. Medicines remain in this professional workspace.</p>
 {error&&<p role="alert" className="error">{error}</p>}
 <button type="button" className="button" disabled={busy} onClick={template}>Load source-linked bloat review draft</button>
 <form className="auth-form" onSubmit={submit}><h3>{revision?'Correct this version':'Prepare a draft'}</h3>
 <label>Record type<select disabled={!!revision} value={draft.recordType} onChange={e=>{const type=e.target.value;setDraft(type==='PROTOCOL'?blank():{recordType:type,topic:'MEDICINE',species:'Cow',title:'',content:{sources:[]}})}}><option>PROTOCOL</option><option>MEDICINE</option></select></label>
 <label>Topic key<input required disabled={!!revision} value={draft.topic} onChange={e=>update('topic',e.target.value.toUpperCase())}/></label>
 <label>Species<input required disabled={!!revision} value={draft.species} onChange={e=>update('species',e.target.value)}/></label>
 <label>Title<input required value={draft.title} onChange={e=>update('title',e.target.value)}/></label>
 {draft.recordType==='PROTOCOL'?draft.content.recommendations.map((r,i)=><fieldset key={r.key}><legend>Recommendation {i+1}</legend>
 <label>Response section<select value={r.category||'IMMEDIATE'} onChange={e=>updateRec(i,'category',e.target.value)}>{Object.entries(categories).map(([k,v])=><option key={k} value={k}>{v}</option>)}</select></label>
 <label>Review title<input required maxLength={160} value={r.title} onChange={e=>updateRec(i,'title',e.target.value)}/></label>
 {fields.map(([k,label])=><label key={k}>{label}<textarea required maxLength={4000} value={r[k]} onChange={e=>updateRec(i,k,e.target.value)}/></label>)}
 <label>Source URLs, one HTTPS URL per line<textarea required value={r.sources.join('\n')} onChange={e=>updateRec(i,'sources',e.target.value.split('\n'))}/></label>
 {draft.content.recommendations.length>1&&<button type="button" className="button" onClick={()=>content('recommendations',draft.content.recommendations.filter((_,j)=>j!==i))}>Remove recommendation</button>}
 </fieldset>):<>{medicineFields.map(k=><label key={k}>{labels[k]||k}<textarea required maxLength={4000} value={draft.content[k]||''} onChange={e=>content(k,e.target.value)}/></label>)}
 <label>Source URLs, one HTTPS URL per line<textarea required value={(draft.content.sources||[]).join('\n')} onChange={e=>content('sources',e.target.value.split('\n'))}/></label></>}
 {draft.recordType==='PROTOCOL'&&<button type="button" className="button" disabled={draft.content.recommendations.length>=12} onClick={()=>content('recommendations',[...draft.content.recommendations,recommendation()])}>Add recommendation</button>}
 <button type="button" className="button" onClick={download}>Export unapproved draft</button>
 <button className="button primary" disabled={busy}>Submit for independent review</button>
 {revision&&<button type="button" className="button" onClick={()=>{setRevision(null);setDraft(blank())}}>Cancel correction</button>}</form>
 <h3>Protocol and medicine versions</h3>
 {rows.map(r=><article className="card" key={r.id}><h4>{r.title} · v{r.version}</h4><p>{r.recordType} · {r.species} · {r.status}</p>
 {r.recordType==='PROTOCOL'&&Array.isArray(r.content.recommendations)?r.content.recommendations.map((item,i)=>{
   const decisions=(r.recommendationReviews||[]).filter(d=>d.key===item.key);
   return <fieldset key={item.key}><legend>{i+1}. {item.title}</legend>
    <p>{categories[item.category]||categories.IMMEDIATE}</p>{item.reviewRationale&&<p><strong>Review context </strong>{item.reviewRationale}</p>}
    {fields.map(([k,label])=><p key={k}><strong>{label} </strong>{item[k]}</p>)}
    <ul>{item.sources.map(url=><li key={url}><a href={url} target="_blank" rel="noreferrer">{url}</a></li>)}</ul>
    {['en','te'].map(lang=>{const key=r.id+'.'+item.key+'.'+lang,d=decisions.find(x=>x.language===lang);
      return <fieldset key={lang}><legend>{lang==='en'?'English':'Telugu'} decision</legend>
       {d?<p>{d.decision} · License {d.license} · {new Date(d.reviewedAt).toLocaleDateString()} · {d.note}</p>:reviewer&&r.status==='PENDING'&&<>
       <label>Review note<textarea maxLength={900} value={notes[key]||''} onChange={e=>setNote(key,e.target.value)}/></label>
       <div className="actions">{[true,false].map(approve=><button key={String(approve)} className="button" disabled={busy||!notes[key]?.trim()} onClick={()=>perform(()=>clinicalApi.reviewRecommendation(r.id,item.key,lang,approve,notes[key]))}>{approve?'Approve exact wording':'Reject wording'}</button>)}</div></>}
      </fieldset>})}
   </fieldset>})
 :<><p>{r.recordType==='PROTOCOL'?'Legacy draft requires a corrected version for individual review.':'Professional medicine record'}</p>
 {Object.entries(r.content).filter(([k])=>k!=='sources').map(([k,v])=><p key={k}><strong>{labels[k]||k} </strong>{String(v)}</p>)}
 {(r.content.sources||[]).map(url=><p key={url}><a href={url} target="_blank" rel="noreferrer">{url}</a></p>)}</>}
 {reviewer&&r.recordType==='PROTOCOL'&&r.status==='PENDING'&&Array.isArray(r.content.recommendations)&&<fieldset><legend>Publish approved recommendations</legend>
 <p>Decisions are required in both languages for every item. Only items approved in both languages are published. Correct rejected wording in a new version.</p>
 <label>Publication note<textarea value={notes['publish'+r.id]||''} onChange={e=>setNote('publish'+r.id,e.target.value)}/></label>
 <label className="checkbox"><input type="checkbox" checked={!!confirm[r.id]} onChange={e=>setConfirm(c=>({...c,[r.id]:e.target.checked}))}/> I confirm publication of only the individually approved bilingual recommendations.</label>
 <button className="button primary" disabled={busy||!confirm[r.id]||!notes['publish'+r.id]?.trim()||!r.content.recommendations.every(item=>['en','te'].every(lang=>(r.recommendationReviews||[]).some(d=>d.key===item.key&&d.language===lang)))||!r.content.recommendations.some(item=>['en','te'].every(lang=>(r.recommendationReviews||[]).some(d=>d.key===item.key&&d.language===lang&&d.decision==='APPROVED')))} onClick={()=>perform(()=>clinicalApi.publish(r.id,notes['publish'+r.id],true))}>Publish approved wording</button></fieldset>}
 {reviewer&&r.recordType==='MEDICINE'&&r.status==='PENDING'&&<fieldset><legend>Medicine review</legend>
 <label>Review note<textarea value={notes['med'+r.id]||''} onChange={e=>setNote('med'+r.id,e.target.value)}/></label>
 {[true,false].map(a=><button className="button" key={String(a)} disabled={busy||!notes['med'+r.id]?.trim()} onClick={()=>perform(()=>clinicalApi.review(r.id,a,notes['med'+r.id]))}>{a?'Approve':'Reject'}</button>)}</fieldset>}
 <button className="button" onClick={()=>correct(r)}>Prepare correction</button>
 {reviewer&&r.status==='APPROVED'&&<><label>Withdrawal reason<textarea value={notes['withdraw'+r.id]||''} onChange={e=>setNote('withdraw'+r.id,e.target.value)}/></label><button className="button" disabled={busy||!notes['withdraw'+r.id]?.trim()} onClick={()=>perform(()=>clinicalApi.withdraw(r.id,notes['withdraw'+r.id]))}>Withdraw version</button></>}
 </article>)}</section>;
}
