import {useState} from 'react';
import {vetApi} from '../services/api';
import {useLanguage} from '../context/LanguageContext';
import Icon from '../components/Icon';
import EmptyState from '../components/EmptyState';

export default function Vets(){
  const [status,setStatus]=useState(''),[vets,setVets]=useState([]),[radius,setRadius]=useState(50),[lat,setLat]=useState(''),[lng,setLng]=useState(''),[busy,setBusy]=useState(false),[searched,setSearched]=useState(false);
  const {language,t}=useLanguage(),te=language==='te';
  const search=async(latitude=lat,longitude=lng)=>{
    if(String(latitude).trim()===''||String(longitude).trim()===''){setStatus(te?'అక్షాంశం మరియు రేఖాంశాన్ని నమోదు చేయండి లేదా మీ స్థానాన్ని ఉపయోగించండి.':'Enter your latitude and longitude, or use your current location.');return}
    const a=Number(latitude),o=Number(longitude);if(!Number.isFinite(a)||a < -90||a>90||!Number.isFinite(o)||o < -180||o>180){setStatus(te?'అక్షాంశం -90 నుండి 90 మధ్య, రేఖాంశం -180 నుండి 180 మధ్య ఉండాలి.':'Latitude must be between -90 and 90 and longitude between -180 and 180.');return}
    setLat(String(a));setLng(String(o));setBusy(true);setStatus(te?'ధృవీకరించిన క్లినిక్‌లను వెతుకుతున్నాం…':'Searching active, verified clinics…');setSearched(false);
    try{const {data}=await vetApi.nearby(a,o,radius);setVets(data||[]);setSearched(true);setStatus(data.length?'':(te?`${radius} కి.మీ లోపు సంప్రదింపులకు అంగీకరించిన క్లినిక్‌లు కనిపించలేదు.`:`No clinics that opted into contact sharing were found within ${radius} km.`))}
    catch(e){setVets([]);setSearched(true);setStatus(e.response?.data?.message||(te?'పశువైద్యుల శోధన అందుబాటులో లేదు. తర్వాత ప్రయత్నించండి.':'Veterinary location search is unavailable. Please try again later.'))}
    finally{setBusy(false)}
  };
  const locate=()=>{if(!navigator.geolocation){setStatus(te?'స్థాన సదుపాయం అందుబాటులో లేదు. కింద అక్షాంశం, రేఖాంశం నమోదు చేయండి.':'Location is not supported. Enter coordinates below.');return}setBusy(true);setStatus(te?'మీ స్థాన అనుమతిని కోరుతున్నాం…':'Requesting permission to use your location…');navigator.geolocation.getCurrentPosition(p=>{setLat(String(p.coords.latitude));setLng(String(p.coords.longitude));search(p.coords.latitude,p.coords.longitude)},()=>{setBusy(false);setStatus(te?'స్థాన అనుమతి నిరాకరించబడింది. అక్షాంశం, రేఖాంశం నమోదు చేయండి.':'Location permission was denied. Enter coordinates manually below.')},{enableHighAccuracy:false,timeout:10000,maximumAge:60000})};
  return <section className="vets-page">
    <div className="page-title"><p className="eyebrow"><span className="eyebrow-dot"/>{te?'ధృవీకరించిన పశువైద్యులు':'VERIFIED VETERINARIANS'}</p><h1>{t.nearby}</h1><p>{te?'క్రియాశీలంగా ఉన్న, అర్హతలు సమీక్షించిన మరియు క్లినిక్ వివరాలను పంచుకోవడానికి అంగీకరించిన పశువైద్యులను మాత్రమే చూపిస్తాము. ప్రయాణానికి ముందు కాల్ చేసి అందుబాటును నిర్ధారించండి.':'Only active, credential-reviewed veterinarians who opted to share their clinic contact details are shown. Call ahead to confirm availability.'}</p></div>
    <section className="card" aria-label="Government veterinary contacts">
      <h2>{te?'ఆంధ్రప్రదేశ్ ప్రభుత్వ పశువైద్య సేవలు':'Andhra Pradesh government veterinary contacts'}</h2>
      <p>{te?'అత్యవసర పశువైద్య సేవల కోసం మొబైల్ వెటర్నరీ హెల్ప్‌లైన్‌ను సంప్రదించండి. అందుబాటు మారవచ్చు.':'For mobile veterinary assistance, call the published animal helpline. Availability can vary.'}</p>
      <a className="button primary" href="tel:1962">{te?'1962కు కాల్ చేయండి':'Call 1962'}</a>
      <p><a href="https://tirupati.ap.gov.in/departments/animal-husbandry/" target="_blank" rel="noreferrer">{te?'ప్రభుత్వ జిల్లా సమాచారం':'Government district information'}</a></p>
      <p><a href="https://kurnool.ap.gov.in/district-officers-contact-list/" target="_blank" rel="noreferrer">Kurnool Animal Husbandry office directory</a> · <a href="tel:08518277137">08518 277137</a></p>
      <p><a href="https://spsnellore.ap.gov.in/animal-husbandry-2/" target="_blank" rel="noreferrer">SPS Nellore district service information</a></p>
      <p><a href="https://anakapalli.ap.gov.in/animal-husbandry-2/" target="_blank" rel="noreferrer">Anakapalli district service information</a></p>
    </section>
    <section className="vet-search-card">
      <div className="vet-search-heading"><span className="vet-search-icon"><Icon name="pin" size={21}/></span><div><h2>{te?'మీ దగ్గర క్లినిక్‌లను వెతకండి':'Search near you'}</h2><p>{te?'మీ స్థానాన్ని ఉపయోగించండి లేదా అక్షాంశం, రేఖాంశం నమోదు చేయండి.':'Use your location or enter coordinates manually.'}</p></div></div>
      <label className="radius-field">{te?'శోధన పరిధి':'Search radius'}<select value={radius} onChange={e=>setRadius(Number(e.target.value))}><option value={10}>10 km</option><option value={25}>25 km</option><option value={50}>50 km</option><option value={100}>100 km</option><option value={250}>250 km</option></select></label>
      <div className="form-grid vet-coordinates"><label>{te?'అక్షాంశం':'Latitude'}<input aria-label="Latitude" type="number" min="-90" max="90" step="any" value={lat} onChange={e=>setLat(e.target.value)} placeholder={te?'ఉదా: 17.385':'e.g. 17.385'}/></label><label>{te?'రేఖాంశం':'Longitude'}<input aria-label="Longitude" type="number" min="-180" max="180" step="any" value={lng} onChange={e=>setLng(e.target.value)} placeholder={te?'ఉదా: 78.4867':'e.g. 78.4867'}/></label></div>
      <div className="actions vet-search-actions"><button className="button primary" onClick={()=>search()} disabled={busy}><Icon name="pin" size={18}/>{busy?(te?'వెతుకుతోంది…':'Searching…'):(te?'కోఆర్డినేట్‌లతో వెతకండి':'Search coordinates')}</button><button className="button secondary" onClick={locate} disabled={busy}>{te?'నా స్థానాన్ని ఉపయోగించు':'Use my location'}</button></div>
      <p className="field-help vet-search-note"><Icon name="shield" size={16}/>{te?'మీ సమీప శోధన కోసం మీ స్థాన అనుమతి అవసరం.':'Your location is used only to find nearby practices.'}</p>
    </section>
    {status&&<div className={searched&&!vets.length?'notice search-status':'notice search-status'} role="status" aria-live="polite">{status}</div>}
    {vets.length>0&&<div className="vet-results-heading"><div><p className="eyebrow">{te?'శోధన ఫలితాలు':'SEARCH RESULTS'}</p><h2>{te?`${vets.length} ధృవీకరించిన క్లినిక్‌లు`:`${vets.length} verified ${vets.length===1?'clinic':'clinics'}`}</h2></div><span className="count-pill">{radius} km</span></div>}
    {vets.length>0&&<div className="vet-list">{vets.map((v,i)=><article className="vet-card" key={`${v.name}-${v.latitude}-${i}`}><div className="vet-card-heading"><span className="clinic-avatar"><Icon name="heartPulse"/></span><div><p className="demo-label"><Icon name="check" size={13}/> {te?'ఆధారాలు సమీక్షించబడ్డాయి':'CREDENTIALS REVIEWED'}</p><h2>{v.clinicName||v.name}</h2>{v.clinicName&&<p className="vet-name">{v.name}</p>}</div></div><p className="vet-address">{v.address}</p><p className="vet-distance"><Icon name="pin" size={16}/><strong>{v.distanceKm} km</strong><span>{te?'సరళరేఖ దూరం':'straight-line estimate'}</span></p>{v.availableForConsultations&&<p className="availability"><span/>{te?'సంప్రదింపుల అభ్యర్థనలను స్వీకరిస్తున్నారు':'Accepting consultation requests'}</p>}<div className="vet-card-actions">{v.phone&&<a className="button primary" href={`tel:${v.phone}`}><Icon name="chat" size={17}/>{te?'క్లినిక్‌కు కాల్ చేయండి':'Call clinic'}</a>}{v.mapsUrl&&<a className="button secondary" target="_blank" rel="noreferrer" href={v.mapsUrl}><Icon name="pin" size={17}/>{te?'దిశలు':'Directions'}</a>}</div></article>)}</div>}
    {searched&&!vets.length&&<EmptyState icon="pin" title={te?'ఇక్కడ క్లినిక్‌లు కనిపించలేదు':'No clinics found in this search'}>{te?'పరిధిని పెంచండి లేదా మీ పశువైద్య విభాగాన్ని నేరుగా సంప్రదించండి. అత్యవసర పరిస్థితిలో ఆలస్యం చేయవద్దు.':'Try a wider radius or contact your local animal-health service. For emergencies, contact a veterinarian immediately.'}</EmptyState>}
    <div className="directory-note"><Icon name="warning" size={17}/><span>{te?'దూరం సరళరేఖ అంచనా మాత్రమే; క్లినిక్ సమయాలు ప్రత్యక్షంగా అందుబాటులో ఉండకపోవచ్చు. అత్యవసర పరిస్థితిలో స్థాన శోధన కోసం వేచి ఉండవద్దు.':'Distances are estimates and clinic hours are not live. For an emergency, do not wait for a location search.'}</span></div>
  </section>;
}
