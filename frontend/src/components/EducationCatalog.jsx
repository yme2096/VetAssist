import {useEffect,useState} from 'react';
import {clinicalApi} from '../services/api';

/** Professional reference drafts. Nothing here is published to farmers. */
export default function EducationCatalog(){
 const [rows,setRows]=useState([]),[key,setKey]=useState(''),[error,setError]=useState('');
 useEffect(()=>{if(!clinicalApi.educationDrafts)return;let active=true;clinicalApi.educationDrafts().then(r=>{if(active)setRows(r.data)})
   .catch(()=>{if(active)setError('Reference drafts could not be loaded. Reopen this page to retry.')});return()=>{active=false}},[]);
 const row=rows.find(r=>r.key===key);
 return <details className="card"><summary>Educational reference drafts ({rows.length})</summary>
  <p>Professional workspace only. These source-linked drafts are unreviewed and cannot be published as clinical guidance. Check the source, translations and restrictions with a qualified veterinarian.</p>
  {error&&<p role="alert">{error}</p>}
  <label>Choose a topic<select value={key} onChange={e=>setKey(e.target.value)}><option value="">Select a topic</option>
   {rows.map(r=><option key={r.key} value={r.key}>{r.titleEn}</option>)}</select></label>
  {row&&<article><h3>{row.titleEn} · {row.titleTe}</h3><p>{row.reviewStatus} · version {row.version} · {row.species.join(', ')}</p>
   {['observations','warningSigns','questions','proposedPrecautions','restrictions'].map(k=><section key={k}><h4>{({observations:'Observations to discuss',warningSigns:'Warning signs to check',questions:'Questions',proposedPrecautions:'Proposals for review',restrictions:'Restrictions'})[k]}</h4>
     <p>{(row[k+'En']||[]).join(' · ')}</p><p lang="te">{(row[k+'Te']||[]).join(' · ')}</p></section>)}
   <a href={row.sourceUrl} target="_blank" rel="noreferrer">Open reference</a>
   <p>Use the existing source or protocol review workflow to submit corrected material for independent approval.</p>
  </article>}
 </details>;
}
