import {careLabel} from '../i18n/careLabels';
import {Link} from 'react-router-dom';
import {useEffect,useState} from 'react';
import {animalApi,assessmentApi,careApi} from '../services/api';
import {useLanguage} from '../context/LanguageContext';
import Icon from '../components/Icon';

export default function Dashboard(){
 const {t,language}=useLanguage(),te=language==='te';
 const [animals,setAnimals]=useState([]),[checks,setChecks]=useState([]),[care,setCare]=useState([]),[loading,setLoading]=useState(true),[error,setError]=useState(false);
 useEffect(()=>{let active=true;Promise.allSettled([animalApi.list(),assessmentApi.list(),careApi.list()]).then(results=>{
  if(!active)return;const setters=[setAnimals,setChecks,setCare];results.forEach((r,i)=>{if(r.status==='fulfilled')setters[i](r.value.data||[]);else setError(true)});setLoading(false)
 });return()=>{active=false}},[]);
 const upcoming=care.filter(c=>!c.completedAt).sort((a,b)=>new Date(a.scheduledAt)-new Date(b.scheduledAt));
 const actions=[[t.start,'/assessment','heartPulse'],[t.nearby,'/vets','pin'],[t.manageAnimals,'/animals','animal']];
 return <section className="dashboard-page">
  <div className="dashboard-heading"><div><p className="eyebrow">{t.farmerWorkspace}</p><h1>{t.farmerDashboard}</h1><p>{t.dashboardIntro}</p></div><Link className="button secondary" to="/vets"><Icon name="warning"/>{t.emergency}</Link></div>
  <div className="primary-action-grid dashboard-action-grid">{actions.map(([label,path,icon])=><Link key={path} className="primary-action-card" to={path}><span className="action-icon"><Icon name={icon} size={24}/></span><strong>{label}</strong><Icon className="action-arrow" name="arrow"/></Link>)}</div>
  {error&&<p className="error" role="alert">{te?'కొన్ని రికార్డులు లోడ్ కాలేదు. పేజీని మళ్లీ తెరవండి.':'Some records could not be loaded. Please reopen this page to try again.'}</p>}
  {loading?<p role="status">{te?'రికార్డులు లోడ్ అవుతున్నాయి…':'Loading your records…'}</p>:<>
   <div className="section-heading"><h2>{t.animalCount}</h2><Link className="record-link" to="/animals">{t.manageAnimals} →</Link></div>
   {animals.length?<div className="records">{animals.map(a=>{const ongoing=checks.filter(c=>c.animalId===a.id&&c.result?.caseStatus!=='RESOLVED').length;return <article className="record animal-record" key={a.id}><div><span className="badge">{careLabel(a.animalType,language)}</span><h3>{a.name}</h3><p>{te?'కొనసాగుతున్న కేసులు':'Ongoing cases'} · {ongoing}</p></div><Link className="button secondary" to={'/animals/'+a.id+'/history'}>{te?'వైద్య చరిత్ర':'Medical timeline'}</Link></article>})}</div>:<p>{te?'ఇంకా జంతు రికార్డులు లేవు.':'No animals recorded yet.'} <Link to="/animals">{te?'జంతువును జోడించండి':'Add an animal'}</Link></p>}
   <div className="section-heading"><h2>{te?'రాబోయే సంరక్షణ':'Upcoming care'}</h2><Link to="/preventive">{t.preventive} →</Link></div>
   {upcoming.length?<div className="records">{upcoming.slice(0,5).map(c=><article className="record" key={c.id}><h3>{c.title}</h3><p>{c.animalName} · {new Date(c.scheduledAt).toLocaleString(te?'te-IN':'en-IN')}</p></article>)}</div>:<p>{te?'సమీప సంరక్షణ గుర్తింపులు లేవు.':'No upcoming care reminders.'}</p>}
   <div className="section-heading"><h2>{te?'ఇటీవలి ఆరోగ్య తనిఖీలు':'Recent health checks'}</h2><Link to="/history">{t.healthRecords} →</Link></div>
   {checks.length?<div className="records">{checks.slice(0,5).map(c=><article className="record" key={c.id}><div><h3>{c.animalName||careLabel(c.animalType,language)}</h3><p>{new Date(c.createdAt).toLocaleDateString(te?'te-IN':'en-IN')}{c.result?.caseStatus?' · '+careLabel(c.result.caseStatus,language):''}</p></div><Link className="button secondary" to={'/results/'+c.id}>{te?'కేసు తెరవండి':'Open case'}</Link></article>)}</div>:<p>{te?'ఇంకా ఆరోగ్య తనిఖీలు లేవు.':'No health checks recorded yet.'}</p>}
  </>}
 </section>;
}
