import {useEffect,useState} from 'react';
import {Link} from 'react-router-dom';
import {animalApi} from '../services/api';
import EmptyState from '../components/EmptyState';
import Icon from '../components/Icon';
import {useLanguage} from '../context/LanguageContext';
const blank={name:'',animalType:'Cow',breed:'',age:'',sex:'UNKNOWN',weight:'',pregnancyStatus:'',notes:'',milkProductionStatus:'',medicalConditions:'',currentMedicines:''};
const types=[['Cow','ఆవు'],['Buffalo','గేదె'],['Calf','దూడ'],['Goat','మేక'],['Sheep','గొర్రె'],['Poultry','కోళ్లు'],['Other livestock','ఇతర పశువు']];
export default function Animals(){
 const [items,setItems]=useState([]),[form,setForm]=useState(blank),[editing,setEditing]=useState(null),[error,setError]=useState(''),[busy,setBusy]=useState(false),[loading,setLoading]=useState(true),[removing,setRemoving]=useState(null),[photo,setPhoto]=useState(null),[photoKey,setPhotoKey]=useState(0),[preview,setPreview]=useState(null);
 const {language,t}=useLanguage(),te=language==='te';
 const tr=(en,tl)=>te?tl:en;
 const [photos,setPhotos]=useState(null);
 const refreshPhotos=()=>animalApi.photoAvailability().then(r=>setPhotos(r.data)).catch(()=>setPhotos({uploadEnabled:false,animalIds:[]}));
 const load=()=>{setLoading(true);refreshPhotos();return animalApi.list().then(r=>setItems(r.data||[])).catch(()=>setError(tr('Your animal records could not be loaded.','జంతు రికార్డులు లోడ్ కాలేదు.'))).finally(()=>setLoading(false))};
 useEffect(()=>{load()},[]);
 useEffect(()=>()=>{if(preview)URL.revokeObjectURL(preview.url)},[preview]);
 const reset=()=>{setForm(blank);setEditing(null);setPhoto(null);setPhotoKey(k=>k+1)};
 const submit=async e=>{e.preventDefault();if(busy)return;setBusy(true);setError('');
  const data={...form,age:form.age===''?null:Number(form.age),weight:form.weight===''?null:Number(form.weight)};
  try{const saved=editing?await animalApi.update(editing,data):await animalApi.create(data);
   if(photo){try{await animalApi.uploadPhoto(saved.data.id,photo)}catch{setError(tr('Animal saved. The photo could not be uploaded; edit the record to retry.','జంతు రికార్డు సేవ్ అయింది. ఫోటో పంపలేకపోయాం. రికార్డును సవరించి మళ్లీ ప్రయత్నించండి.'))}}
   reset();await load();
  }catch{setError(tr('Could not save this animal. Check the details and try again.','జంతు వివరాలు సేవ్ కాలేదు. మళ్లీ ప్రయత్నించండి.'))}finally{setBusy(false)}
 };
 const edit=a=>{setEditing(a.id);setForm(Object.fromEntries(Object.keys(blank).map(k=>[k,a[k]??''])));setPhoto(null);setPhotoKey(k=>k+1);window.scrollTo({top:0,behavior:'auto'})};
 const remove=async()=>{try{await animalApi.remove(removing);setRemoving(null);await load()}catch{setRemoving(null);setError(tr('This record could not be removed. It may be linked to a medical record.','ఈ రికార్డును తొలగించలేకపోయాం. దీనికి వైద్య చరిత్ర ఉండవచ్చు.'))}};
 const viewPhoto=async id=>{try{const r=await animalApi.photo(id);setPreview({id,url:URL.createObjectURL(r.data)})}catch{setError(tr('No photo is available for this animal, or it could not be loaded.','ఈ జంతువు ఫోటో అందుబాటులో లేదు లేదా లోడ్ కాలేదు.'))}};
 const deletePhoto=async id=>{try{await animalApi.deletePhoto(id);setPreview(null);refreshPhotos()}catch{setError(tr('Could not remove the photo.','ఫోటో తొలగించలేకపోయాం.'))}};
 const field=(key,label,options={})=><label key={key}>{label}<input {...options} value={form[key]} onChange={e=>setForm({...form,[key]:e.target.value})}/></label>;
 const longField=(key,label)=><label key={key}>{label}<textarea maxLength="2000" value={form[key]} onChange={e=>setForm({...form,[key]:e.target.value})}/></label>;
 return <section className="animals-page">
  <div className="page-title"><p className="eyebrow">{t.farm}</p><h1>{tr('Your animals','మీ జంతువులు')}</h1><p>{tr('Keep each animal’s details and medical history together.','ప్రతి జంతువు వివరాలు, వైద్య చరిత్రను ఒకేచోట ఉంచండి.')}</p></div>
  {error&&<p className="error" role="alert">{error}</p>}
  <form className="animal-form" onSubmit={submit}>
   <div className="form-heading"><h2>{editing?tr('Edit animal','జంతువు వివరాలు సవరించండి'):tr('Add an animal','జంతువును జోడించండి')}</h2><Icon name="animal"/></div>
   <div className="animal-fields">
    {field('name',tr('Name or ID','పేరు లేదా గుర్తింపు'),{required:true,maxLength:120})}
    <label>{tr('Species','జంతువు రకం')}<select value={form.animalType} onChange={e=>setForm({...form,animalType:e.target.value})}>{types.map(([v,tl])=><option key={v} value={v}>{te?tl:v}</option>)}</select></label>
    {field('breed',tr('Breed','జాతి'),{maxLength:120})}
    {field('age',tr('Age (years)','వయస్సు (సంవత్సరాలు)'),{type:'number',min:0,max:80,step:.1})}
    <label>{tr('Sex','లింగం')}<select value={form.sex} onChange={e=>setForm({...form,sex:e.target.value})}>{[['UNKNOWN','తెలియదు'],['FEMALE','ఆడ'],['MALE','మగ']].map(([v,tl])=><option key={v} value={v}>{te?tl:v}</option>)}</select></label>
    {field('weight',tr('Weight (kg)','బరువు (కిలోలు)'),{type:'number',min:0,max:5000,step:.1})}
    {field('pregnancyStatus',tr('Pregnancy status','గర్భస్థితి'),{maxLength:60})}
    {field('milkProductionStatus',tr('Milk production status','పాల ఉత్పత్తి స్థితి'),{maxLength:120})}
    {longField('medicalConditions',tr('Existing medical conditions','ఇప్పటికే ఉన్న ఆరోగ్య సమస్యలు'))}
    {longField('currentMedicines',tr('Current medicines prescribed by a veterinarian','పశువైద్యుడు సూచించిన ప్రస్తుత మందులు'))}
    {longField('notes',tr('Other notes','ఇతర గమనికలు'))}
    {!photos?.uploadEnabled&&<p role="status">{photos?tr('Photo uploads are unavailable while secure file scanning is offline. You can still save this record.','ఫైల్ భద్రతా తనిఖీ అందుబాటులో లేదు. ఫోటో లేకుండా జంతువు వివరాలు సేవ్ చేయవచ్చు.'):tr('Checking photo uploads…','ఫోటో సేవను తనిఖీ చేస్తున్నాం…')}</p>}
    <label>{tr('Animal photo (optional, JPEG or PNG up to 2 MB)','జంతువు ఫోటో (ఐచ్ఛికం, JPEG లేదా PNG, 2 MB వరకు)')}<input key={photoKey} disabled={!photos?.uploadEnabled} type="file" accept="image/jpeg,image/png" onChange={e=>{const f=e.target.files?.[0];if(f&&f.size>2000000){setError(tr('Photo must be at most 2 MB.','ఫోటో 2 MB కంటే చిన్నదిగా ఉండాలి.'));e.target.value='';setPhoto(null)}else setPhoto(f||null)}}/></label>
   </div>
   <div className="actions"><button className="button primary" disabled={busy}>{busy?tr('Saving…','సేవ్ అవుతోంది…'):editing?tr('Save changes','మార్పులు సేవ్ చేయండి'):tr('Add animal','జంతువును జోడించండి')}</button>{editing&&<button type="button" className="button secondary" onClick={reset}>{tr('Cancel','రద్దు')}</button>}</div>
  </form>
  <div className="records-heading"><h2>{tr('Animal records','జంతు రికార్డులు')}</h2><span className="count-pill">{loading?'…':items.length}</span></div>
  {loading?<p role="status">{tr('Loading records…','రికార్డులు లోడ్ అవుతున్నాయి…')}</p>:items.length?<div className="records">{items.map(a=><article className="record animal-record" key={a.id}><div className="animal-record-main"><span className="badge">{types.find(([v])=>v===a.animalType)?.[te?1:0]||a.animalType}</span><h3>{a.name}</h3><p>{[a.breed,a.age&&a.age+' '+tr('years','సంవత్సరాలు'),a.weight&&a.weight+' kg'].filter(Boolean).join(' · ')}</p><Link className="record-link" to={'/animals/'+a.id+'/history'}>{tr('View medical timeline','వైద్య చరిత్ర చూడండి')} →</Link></div><div className="record-controls"><button className="button secondary" onClick={()=>edit(a)}>{tr('Edit','సవరించండి')}</button>{photos?.animalIds?.includes(a.id)&&<button className="text-button" onClick={()=>viewPhoto(a.id)}>{tr('View photo','ఫోటో చూడండి')}</button>}<button className="text-button" onClick={()=>setRemoving(a.id)}>{tr('Remove','తొలగించండి')}</button></div></article>)}</div>:<EmptyState icon="animal" title={tr('No animals recorded yet','ఇంకా జంతు రికార్డులు లేవు')}>{tr('Add an animal to keep its health history together.','ఆరోగ్య చరిత్ర కోసం జంతువును జోడించండి.')}</EmptyState>}
  {preview&&<section className="card animal-photo-preview"><img src={preview.url} alt={tr('Animal photo','జంతువు ఫోటో')}/><div className="actions"><button className="button" onClick={()=>setPreview(null)}>{tr('Close photo','మూసివేయండి')}</button><button className="button" onClick={()=>deletePhoto(preview.id)}>{tr('Remove photo','ఫోటో తొలగించండి')}</button></div></section>}
  {removing&&<div className="dialog-backdrop"><section className="confirm-dialog" role="dialog" aria-modal="true" aria-labelledby="remove-title"><h2 id="remove-title">{tr('Remove this animal record?','ఈ జంతు రికార్డును తొలగించాలా?')}</h2><p>{tr('Medical records linked to this animal may prevent removal.','వైద్య చరిత్ర ఉంటే తొలగించడం సాధ్యం కాకపోవచ్చు.')}</p><div className="actions"><button className="button secondary" onClick={()=>setRemoving(null)}>{tr('Keep record','ఉంచండి')}</button><button className="button danger-button" onClick={remove}>{tr('Remove record','తొలగించండి')}</button></div></section></div>}
 </section>;
}
