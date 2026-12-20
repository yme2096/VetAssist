import {useEffect,useState} from 'react';
import {Link} from 'react-router-dom';
import {assessmentApi} from '../services/api';
import {useLanguage} from '../context/LanguageContext';
import {careLabel} from '../i18n/careLabels';

export default function History(){
  const {language,t}=useLanguage(),te=language==='te';
  const [items,setItems]=useState([]),[loading,setLoading]=useState(true),[error,setError]=useState(null),[removing,setRemoving]=useState(null);
  useEffect(()=>{
    let active=true;
    assessmentApi.list().then(r=>{if(active)setItems(r.data||[])})
      .catch(()=>{if(active)setError('load')})
      .finally(()=>{if(active)setLoading(false)});
    return()=>{active=false}
  },[]);
  async function remove(id){
    if(removing!==null||!window.confirm(te?'ఈ ఆరోగ్య తనిఖీ రికార్డును తొలగించాలా?':'Delete this saved assessment?'))return;
    setRemoving(id);setError(null);
    try{await assessmentApi.remove(id);setItems(x=>x.filter(a=>a.id!==id))}
    catch{setError('delete')}
    finally{setRemoving(null)}
  }
  return <section>
    <div className="page-title"><p className="eyebrow">{t.healthRecords}</p><h1>{te?'గత ఆరోగ్య తనిఖీలు':'Previous assessments'}</h1></div>
    {loading&&<p role="status">{te?'ఆరోగ్య రికార్డులు లోడ్ అవుతున్నాయి…':'Loading health records…'}</p>}
    {error&&<div role="alert" className="error">{error==='load'
      ? (te?'ఆరోగ్య రికార్డులు లోడ్ కాలేదు. దయచేసి మళ్లీ ప్రయత్నించండి.':'Could not load saved health records. Please try again.')
      : (te?'రికార్డు తొలగించలేకపోయాం. మళ్లీ ప్రయత్నించండి.':'Could not delete this record. Please try again.')}</div>}
    {!loading&&!error&&!items.length&&<p>{te?'ఇంకా ఆరోగ్య తనిఖీలు నమోదు కాలేదు.':'No health assessments saved yet.'} <Link to="/assessment">{te?'ఇప్పుడే ప్రారంభించండి.':'Start one now.'}</Link></p>}
    <div className="records">{items.map(a=><article key={a.id} className="record">
      <div>
        <span className={'badge '+a.riskLevel}>{careLabel(a.riskLevel,language)}</span>
        <h3>{a.animalName||careLabel(a.animalType,language)}</h3>
        <p>{a.symptoms?.map(x=>careLabel(x,language)).join(', ')||(te?'వివరాలు నమోదయ్యాయి':'Observations recorded')} · {new Date(a.createdAt).toLocaleDateString(te?'te-IN':'en-IN')}</p>
      </div>
      <div><Link className="button" to={'/results/'+a.id}>{te?'తెరవండి':'Open'}</Link>
        <button className="text-button" disabled={removing!==null} onClick={()=>remove(a.id)}>{te?'తొలగించండి':'Delete'}</button></div>
    </article>)}</div>
  </section>
}
