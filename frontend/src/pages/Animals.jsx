import {useEffect,useState} from 'react';
import {Link} from 'react-router-dom';
import {animalApi} from '../services/api';
import EmptyState from '../components/EmptyState';
import Icon from '../components/Icon';
import {useLanguage} from '../context/LanguageContext';
const blank={name:'',animalType:'Cow',breed:'',age:'',sex:'UNKNOWN',weight:'',pregnancyStatus:'',notes:''};

export default function Animals(){
  const [items,setItems]=useState([]),[form,setForm]=useState(blank),[editing,setEditing]=useState(null),[error,setError]=useState(''),[busy,setBusy]=useState(false),[loading,setLoading]=useState(true),[removing,setRemoving]=useState(null);
  const {t}=useLanguage();
  const load=()=>{setLoading(true);return animalApi.list().then(r=>setItems(r.data||[])).catch(()=>setError('Your animal records could not be loaded. Please try again later.')).finally(()=>setLoading(false))};
  useEffect(()=>{load()},[]);
  const submit=async e=>{e.preventDefault();setBusy(true);setError('');const data={...form,age:form.age===''?null:Number(form.age),weight:form.weight===''?null:Number(form.weight)};try{if(editing)await animalApi.update(editing,data);else await animalApi.create(data);setForm(blank);setEditing(null);await load()}catch(x){setError(x.response?.data?.message||'Could not save this animal. Check the details and try again.')}finally{setBusy(false)}};
  const edit=a=>{setEditing(a.id);setForm(Object.fromEntries(Object.keys(blank).map(k=>[k,a[k]??''])));window.scrollTo({top:0,behavior:'smooth'})};
  const remove=async()=>{if(!removing)return;try{await animalApi.remove(removing);setRemoving(null);await load()}catch{setRemoving(null);setError('This record could not be removed. It may be linked to a medical record.')}};
  return <section className="animals-page">
    <div className="page-title"><p className="eyebrow"><span className="eyebrow-dot"/>{t.farm}</p><h1>{t.myAnimalsTitle||'Your animals'}</h1><p>{t.myAnimalsIntro||'Keep animal details and medical history together in one place.'}</p></div>
    {error&&<div className="error" role="alert">{error}</div>}
    <form className="animal-form" onSubmit={submit}>
      <div className="form-heading"><div><p className="eyebrow">{editing?(t.editRecord||'UPDATE RECORD'):(t.newRecord||'NEW RECORD')}</p><h2>{editing?'Edit animal':'Add an animal'}</h2></div><span className="form-heading-icon"><Icon name="animal"/></span></div>
      <div className="animal-fields"><label>Name or ID<input required maxLength="120" value={form.name} onChange={e=>setForm({...form,name:e.target.value})}/></label><label>Species<select value={form.animalType} onChange={e=>setForm({...form,animalType:e.target.value})}>{['Cow','Buffalo','Calf','Goat','Sheep','Poultry','Other livestock'].map(x=><option key={x}>{x}</option>)}</select></label><label>Breed<input value={form.breed} onChange={e=>setForm({...form,breed:e.target.value})}/></label><label>Age (years)<input type="number" min="0" max="80" step="0.1" value={form.age} onChange={e=>setForm({...form,age:e.target.value})}/></label><label>Sex<select value={form.sex} onChange={e=>setForm({...form,sex:e.target.value})}><option>UNKNOWN</option><option>FEMALE</option><option>MALE</option></select></label><label>Weight (kg)<input type="number" min="0" max="5000" step="0.1" value={form.weight} onChange={e=>setForm({...form,weight:e.target.value})}/></label><label>Pregnancy status<input value={form.pregnancyStatus} onChange={e=>setForm({...form,pregnancyStatus:e.target.value})}/></label><label>Notes<textarea maxLength="2000" value={form.notes} onChange={e=>setForm({...form,notes:e.target.value})}/></label></div>
      <div className="actions"><button className="button primary" disabled={busy}>{busy?'Saving…':editing?'Save changes':'Add animal'}</button>{editing&&<button type="button" className="button secondary" onClick={()=>{setEditing(null);setForm(blank)}}>Cancel</button>}</div>
    </form>
    <div className="records-heading"><div><p className="eyebrow">{t.healthRecords}</p><h2>{t.animalListTitle||'Animal records'}</h2></div><span className="count-pill">{loading?'…':items.length}</span></div>
    {loading?<div className="animal-skeletons" aria-label="Loading animal records"><i/><i/></div>:items.length?<div className="records">{items.map(a=><article className="record animal-record" key={a.id}><div className="animal-record-main"><span className="badge">{a.animalType}</span><h3>{a.name}</h3><p>{[a.breed,a.age&&`${a.age} years`,a.weight&&`${a.weight} kg`].filter(Boolean).join(' · ')||'No additional details'}</p><Link className="record-link" to={`/animals/${a.id}/history`}>View medical timeline <span>→</span></Link></div><div className="record-controls"><button className="button secondary" onClick={()=>edit(a)}>Edit</button><button className="text-button" onClick={()=>setRemoving(a.id)}>Remove</button></div></article>)}</div>:<EmptyState icon="animal" title="No animals recorded yet">Add your first animal to keep its details and health history together.</EmptyState>}
    {removing&&<div className="dialog-backdrop" role="presentation" onClick={e=>{if(e.target===e.currentTarget)setRemoving(null)}}><section className="confirm-dialog" role="dialog" aria-modal="true" aria-labelledby="remove-title"><span className="dialog-icon"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3m3 0-.8 13H6.8L6 7m4 4v5m4-5v5"/></svg></span><h2 id="remove-title">Remove this animal record?</h2><p>This action cannot be undone. Medical records linked to this animal may prevent removal.</p><div className="actions"><button className="button secondary" onClick={()=>setRemoving(null)}>Keep record</button><button className="button danger-button" onClick={remove}>Remove record</button></div></section></div>}
  </section>;
}
