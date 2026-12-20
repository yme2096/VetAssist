import {careLabel} from '../i18n/careLabels';
import {useEffect,useState} from 'react';
import {Link,useParams} from 'react-router-dom';
import {animalApi,prescriptionApi} from '../services/api';
import {useLanguage} from '../context/LanguageContext';

export default function AnimalMedicalHistory(){
 const {id}=useParams(),{language}=useLanguage(),te=language==='te';
 const [items,setItems]=useState([]),[animal,setAnimal]=useState(null),[error,setError]=useState(''),[loading,setLoading]=useState(true);
 useEffect(()=>{let active=true;setLoading(true);setError('');Promise.all([prescriptionApi.history(id),animalApi.list()]).then(([h,a])=>{if(active){setItems(h.data||[]);setAnimal(a.data.find(x=>String(x.id)===id)||null)}}).catch(()=>{if(active)setError(te?'వైద్య రికార్డులు లోడ్ కాలేదు.':'Could not load the medical record.')}).finally(()=>{if(active)setLoading(false)});return()=>{active=false}},[id,te]);
 const download=async x=>{try{const r=await prescriptionApi.pdf(x.consultationId,x.id);const url=URL.createObjectURL(r.data);const a=document.createElement('a');a.href=url;a.download='prescription-'+x.id+'.pdf';a.click();setTimeout(()=>URL.revokeObjectURL(url),1000)}catch{setError(te?'ప్రిస్క్రిప్షన్ డౌన్‌లోడ్ కాలేదు.':'Could not download the prescription.')}};
 const labels={ASSESSMENT:te?'ఆరోగ్య తనిఖీ':'Health assessment',PRESCRIPTION:te?'పశువైద్య ప్రిస్క్రిప్షన్':'Veterinarian prescription',CONSULTATION:te?'సంప్రదింపు':'Consultation',CARE_RECORD:te?'సంరక్షణ రికార్డు':'Care record'};
 return <section className="page"><Link to="/animals">{te?'← జంతువులు':'← Animals'}</Link><h1>{te?'జంతువు వైద్య చరిత్ర':'Animal medical timeline'}</h1>
  {animal&&<p><strong>{animal.name}</strong> · {careLabel(animal.animalType,language)}{animal.breed?' · '+animal.breed:''}</p>}
  {error&&<p className="error" role="alert">{error}</p>}{loading&&<p role="status">{te?'లోడ్ అవుతోంది…':'Loading medical history…'}</p>}
  {!loading&&items.map(x=><article className="card" key={x.type+'-'+x.id}><p className="eyebrow">{labels[x.type]||x.type} · {x.at?new Date(x.at).toLocaleString(te?'te-IN':'en-IN'):''}</p>
   <h2>{x.type==='ASSESSMENT'?labels.ASSESSMENT:x.type==='PRESCRIPTION'?labels.PRESCRIPTION:x.title}</h2>
   {x.summary&&<p>{x.summary}</p>}{x.symptoms?.length>0&&<p>{te?'గమనించిన లక్షణాలు':'Reported signs'}: {x.symptoms.map(s=>careLabel(s,language)).join(', ')}</p>}
   {x.veterinarian&&<p>{te?'పశువైద్యుడు':'Veterinarian'} · {x.veterinarian}</p>}
   {x.caseStatus&&<p>{te?'కేసు స్థితి':'Case status'} · {careLabel(x.caseStatus,language)}</p>}
   {x.status&&<p>{te?'స్థితి':'Status'} · {careLabel(x.status,language)}</p>}{x.recordType&&<p>{careLabel(x.recordType,language)} · {x.completedAt?(te?'పూర్తయింది':'Completed'):(te?'నిర్దేశించబడింది':'Scheduled')}</p>}
   {x.items?.map((m,j)=><p key={j}><strong>{m.medicineName}</strong> — {m.doseInstruction}; {m.route}; {m.frequency}; {m.duration}. {te?'పాల విరామం':'Milk withdrawal'}: {m.milkWithdrawalDays} {te?'రోజులు':'days'}; {te?'మాంసం విరామం':'meat withdrawal'}: {m.meatWithdrawalDays} {te?'రోజులు':'days'}.</p>)}
   {x.type==='ASSESSMENT'&&<Link className="button secondary" to={'/results/'+x.id}>{te?'కేసు మరియు సంభాషణ':'Open case and conversation'}</Link>}
   {x.type==='PRESCRIPTION'&&<button className="button secondary" onClick={()=>download(x)}>{te?'PDF డౌన్‌లోడ్':'Download PDF'}</button>}
   {x.type==='CONSULTATION'&&<Link className="button secondary" to="/consultations">{te?'సంప్రదింపులు తెరవండి':'Open consultations'}</Link>}
  </article>)}
  {!loading&&!error&&!items.length&&<p>{te?'ఈ జంతువుకు ఇంకా వైద్య చరిత్ర లేదు.':'No medical history is recorded for this animal yet.'}</p>}
 </section>;
}
