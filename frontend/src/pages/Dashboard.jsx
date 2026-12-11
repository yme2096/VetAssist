import {Link} from 'react-router-dom';
import {useEffect,useState} from 'react';
import {animalApi,assessmentApi} from '../services/api';
import {useLanguage} from '../context/LanguageContext';
import Icon from '../components/Icon';

export default function Dashboard(){
  const [stats,setStats]=useState({animals:0,assessments:0,high:0});
  const [loading,setLoading]=useState(true),[error,setError]=useState('');
  const {t}=useLanguage();
  useEffect(()=>{let active=true;Promise.all([animalApi.list(),assessmentApi.list()]).then(([a,h])=>{if(!active)return;const assessments=h.data||[];setStats({animals:a.data.length,assessments:assessments.length,high:assessments.filter(x=>['HIGH','EMERGENCY'].includes(x.riskLevel)).length})}).catch(()=>{if(active)setError(t.dashboardUnavailable||'Your overview could not be loaded right now.')}).finally(()=>{if(active)setLoading(false)});return()=>{active=false}},[t.dashboardUnavailable]);
  return <section className="dashboard-page">
    <div className="dashboard-heading"><div><p className="eyebrow"><span className="eyebrow-dot"/>{t.farmerWorkspace||'FARMER DASHBOARD'}</p><h1>{t.farmerDashboard}</h1><p>{t.dashboardIntro}</p></div><Link className="button primary dashboard-quick" to="/assessment"><Icon name="heartPulse"/>{t.start}</Link></div>
    <section className="stats stats-premium" aria-label={t.careSnapshot||'Care snapshot'}>
      {[[t.animalCount,stats.animals,'animal'],[t.assessmentCount,stats.assessments,'records'],[t.highRiskCount,stats.high,'warning']].map(([label,value,icon])=><article className="stat-card" key={label}><span className="stat-icon"><Icon name={icon}/></span><div><span>{label}</span>{loading?<i className="skeleton skeleton-value" aria-label="Loading"/>:<b>{value}</b>}</div></article>)}
    </section>
    {error&&<div className="error" role="alert"><Icon name="warning"/>{error}</div>}
    <div className="section-heading dashboard-actions-heading"><div><p className="eyebrow">{t.simpleCare||'SIMPLE, SAFER CARE'}</p><h2>{t.primaryActions}</h2></div><p>{t.primaryActionsDescription}</p></div>
    <div className="primary-action-grid dashboard-action-grid">
      <Link className="primary-action-card health-action" to="/assessment"><span className="action-icon"><Icon name="heartPulse" size={24}/></span><span className="action-card-copy"><strong>{t.start}</strong><small>{t.healthCheckHelp||'Share what you notice in a few clear steps.'}</small></span><Icon className="action-arrow" name="arrow" size={20}/></Link>
      <Link className="primary-action-card vet-action" to="/vets"><span className="action-icon"><Icon name="pin" size={24}/></span><span className="action-card-copy"><strong>{t.nearby}</strong><small>{t.findVetHelp||'Search active, verified clinics near you.'}</small></span><Icon className="action-arrow" name="arrow" size={20}/></Link>
      <Link className="primary-action-card animal-action" to="/animals"><span className="action-icon"><Icon name="animal" size={24}/></span><span className="action-card-copy"><strong>{t.manageAnimals}</strong><small>{t.manageAnimalsDescription}</small></span><Icon className="action-arrow" name="arrow" size={20}/></Link>
    </div>
    <div className="dashboard-secondary"><Link to="/history"><Icon name="records"/>{t.healthRecords}<Icon name="arrow" size={16}/></Link><Link to="/preventive"><Icon name="calendar"/>{t.preventive}<Icon name="arrow" size={16}/></Link></div>
  </section>;
}
