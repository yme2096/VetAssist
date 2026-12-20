import {useState} from 'react';
import {vetApi} from '../services/api';
import {useLanguage} from '../context/LanguageContext';
import Icon from '../components/Icon';
import EmptyState from '../components/EmptyState';
import './Vets.css';

const districtOffices=[
  ['Kurnool','కర్నూలు','08518 277137','https://kurnool.ap.gov.in/district-officers-contact-list/'],
  ['Kakinada','కాకినాడ','0884 2373651','https://kakinada.ap.gov.in/directory/']
];

// Public profile numbers are supplied by the practice. Never launch dialer codes.
function clinicNumber(raw) {
  const digits=String(raw || '').replace(/[() .-]/g,'');
  return /^\+?\d{7,15}$/.test(digits) ? digits : null;
}

function PublicContacts({te}){
  return <section className="card public-vet-contacts" aria-labelledby="ap-vet-heading">
    <h2 id="ap-vet-heading">{te?'ఆంధ్రప్రదేశ్ ప్రభుత్వ పశువైద్య సేవలు':'Andhra Pradesh government veterinary contacts'}</h2>
    <p>{te?'సంచార పశువైద్య సేవల కోసం 1962కు కాల్ చేయండి. సేవలు అందుబాటులో లేకపోతే వెంటనే స్థానిక పశువైద్యుడిని సంప్రదించండి.':'Call 1962 for mobile veterinary assistance. If unavailable, call a local veterinarian immediately.'}</p>
    <div className="actions">
      <a className="button primary" href="tel:1962">{te?'1962కు కాల్ చేయండి':'Call 1962'}</a>
      <a href="https://tirupati.ap.gov.in/departments/animal-husbandry/" target="_blank" rel="noreferrer">{te?'తిరుపతి జిల్లా సేవల వివరాలు':'Tirupati district service information'}</a>
    </div>
    <details>
      <summary>{te?'జిల్లా కార్యాలయాలు, పశువైద్యశాలలు':'District offices and veterinary services'}</summary>
      <p>{te?'సమీప పశువైద్యశాల వివరాల కోసం జిల్లా పశుసంవర్ధక శాఖను సంప్రదించవచ్చు. ఇవి అత్యవసర నంబర్లు కావు. బయలుదేరే ముందు సేవలు అందుబాటులో ఉన్నాయో లేదో నిర్ధారించుకోండి.':'Ask the district Animal Husbandry office about nearby veterinary services. These office numbers are for enquiries, not emergency dispatch. Confirm availability before travelling.'}</p>
      {districtOffices.map(([en,tl,phone,source])=><div className="public-vet-office" key={en}>
        <a href={source} target="_blank" rel="noreferrer">{te?tl+' జిల్లా కార్యాలయం':en+' district office'}</a>
        <a href={'tel:'+phone.replaceAll(' ','')} className="button secondary">{te?'కాల్ చేయండి':'Call'} {phone}</a>
      </div>)}
      <a href="https://westgodavari.ap.gov.in/departments/ah/" target="_blank" rel="noreferrer">{te?'పశ్చిమ గోదావరి · తణుకు రాష్ట్ర పశు ఆరోగ్య సంస్థ (రెఫరల్ ఆసుపత్రి)':'West Godavari · State Institute of Animal Health referral hospital, Tanuku'}</a>
      <a href="https://spsnellore.ap.gov.in/animal-husbandry-2/" target="_blank" rel="noreferrer">{te?'శ్రీ పొట్టి శ్రీరాములు నెల్లూరు జిల్లా సేవలు':'SPS Nellore district service information'}</a>
      <a href="https://anakapalli.ap.gov.in/animal-husbandry-2/" target="_blank" rel="noreferrer">{te?'అనకాపల్లి జిల్లా సేవలు':'Anakapalli district service information'}</a>
    </details>
  </section>;
}

export default function Vets(){
  const [status,setStatus]=useState(''),[vets,setVets]=useState([]),[radius,setRadius]=useState(50),[lat,setLat]=useState(''),[lng,setLng]=useState(''),[busy,setBusy]=useState(false),[searchMode,setSearchMode]=useState(null);
  const {language,t}=useLanguage(),te=language==='te';
  const clear=()=>{setStatus('');setVets([]);setSearchMode(null)};
  const load=async(mode,fetchClinics)=>{
    clear();setBusy(true);
    setStatus(te?'ధృవీకరించిన క్లినిక్‌లను వెతుకుతున్నాం…':'Searching active, verified clinics…');
    try{
      const {data}=await fetchClinics();
      if(!Array.isArray(data))throw new Error();
      setVets(data);setSearchMode(mode);setStatus('');
    }catch{
      setStatus(te?'శోధన ప్రస్తుతం అందుబాటులో లేదు. మళ్లీ ప్రయత్నించండి లేదా పైన ఉన్న ప్రభుత్వ నంబరుకు కాల్ చేయండి.':'Search is unavailable. Try again or use the government contacts above.');
    }finally{setBusy(false)}
  };
  const search=async(latitude=lat,longitude=lng)=>{
    clear();
    if(String(latitude).trim()===''||String(longitude).trim()===''){setStatus(te?'అక్షాంశం మరియు రేఖాంశాన్ని నమోదు చేయండి లేదా మీ స్థానాన్ని ఉపయోగించండి.':'Enter your latitude and longitude, or use your current location.');return}
    const a=Number(latitude),o=Number(longitude);if(!Number.isFinite(a)||a < -90||a>90||!Number.isFinite(o)||o < -180||o>180){setStatus(te?'అక్షాంశం -90 నుండి 90 మధ్య, రేఖాంశం -180 నుండి 180 మధ్య ఉండాలి.':'Latitude must be between -90 and 90 and longitude between -180 and 180.');return}
    setLat(String(a));setLng(String(o));
    await load('nearby',()=>vetApi.nearby(a,o,radius));
  };
  const locate=()=>{clear();if(!navigator.geolocation){setStatus(te?'స్థాన సదుపాయం అందుబాటులో లేదు. కింద అక్షాంశం, రేఖాంశం నమోదు చేయండి.':'Location is not supported. Enter coordinates below.');return}setBusy(true);setStatus(te?'మీ స్థాన అనుమతిని కోరుతున్నాం…':'Requesting permission to use your location…');navigator.geolocation.getCurrentPosition(p=>{setLat(String(p.coords.latitude));setLng(String(p.coords.longitude));search(p.coords.latitude,p.coords.longitude)},error=>{
    setBusy(false);
    setStatus(error.code===1
      ? (te?'స్థాన అనుమతి నిరాకరించబడింది. అక్షాంశం, రేఖాంశం నమోదు చేయండి.':'Location permission was denied. Enter coordinates manually below.')
      : (te?'మీ స్థానాన్ని గుర్తించలేకపోయాం. అక్షాంశం, రేఖాంశం నమోదు చేయండి లేదా స్థానం లేకుండా వెతకండి.':'We could not find your position. Enter coordinates or browse without location.'));
  },{enableHighAccuracy:false,timeout:10000,maximumAge:60000})};
  return <section className="vets-page">
    <div className="page-title"><p className="eyebrow"><span className="eyebrow-dot"/>{te?'ధృవీకరించిన పశువైద్యులు':'VERIFIED VETERINARIANS'}</p><h1>{t.nearby}</h1><p>{te?'క్రియాశీలంగా ఉన్న, అర్హతలు సమీక్షించిన మరియు క్లినిక్ వివరాలను పంచుకోవడానికి అంగీకరించిన పశువైద్యులను మాత్రమే చూపిస్తాము. ప్రయాణానికి ముందు కాల్ చేసి అందుబాటును నిర్ధారించండి.':'Only active, credential-reviewed veterinarians who opted to share their clinic contact details are shown. Call ahead to confirm availability.'}</p></div>
    <PublicContacts te={te}/>
    <section className="vet-search-card">
      <div className="vet-search-heading"><span className="vet-search-icon"><Icon name="pin" size={21}/></span><div><h2>{te?'మీ దగ్గర క్లినిక్‌లను వెతకండి':'Search near you'}</h2><p>{te?'మీ స్థానాన్ని ఉపయోగించండి లేదా అక్షాంశం, రేఖాంశం నమోదు చేయండి.':'Use your location or enter coordinates manually.'}</p></div></div>
      <label className="radius-field">{te?'శోధన పరిధి':'Search radius'}<select value={radius} disabled={busy} onChange={e=>{clear();setRadius(Number(e.target.value))}}><option value={10}>10 km</option><option value={25}>25 km</option><option value={50}>50 km</option><option value={100}>100 km</option><option value={250}>250 km</option></select></label>
      <div className="form-grid vet-coordinates"><label>{te?'అక్షాంశం':'Latitude'}<input disabled={busy} type="number" min="-90" max="90" step="any" value={lat} onChange={e=>{clear();setLat(e.target.value)}} placeholder={te?'ఉదా: 17.385':'e.g. 17.385'}/></label><label>{te?'రేఖాంశం':'Longitude'}<input disabled={busy} type="number" min="-180" max="180" step="any" value={lng} onChange={e=>{clear();setLng(e.target.value)}} placeholder={te?'ఉదా: 78.4867':'e.g. 78.4867'}/></label></div>
      <div className="actions vet-search-actions"><button className="button primary" onClick={()=>search()} disabled={busy}><Icon name="pin" size={18}/>{busy?(te?'వెతుకుతోంది…':'Searching…'):(te?'కోఆర్డినేట్‌లతో వెతకండి':'Search coordinates')}</button><button className="button secondary" onClick={locate} disabled={busy}>{te?'నా స్థానాన్ని ఉపయోగించండి':'Use my location'}</button><button className="button secondary" onClick={()=>load('all',()=>vetApi.verified())} disabled={busy}>{te?'స్థానం పంచుకోకుండా అన్ని క్లినిక్‌లు చూడండి':'Browse clinics without location'}</button></div>
      <p className="field-help vet-search-note"><Icon name="shield" size={16}/>{te?'సమీప క్లినిక్‌లను వెతకడానికి మాత్రమే మీ స్థానాన్ని ఉపయోగిస్తాం.':'Your location is used only to find nearby practices.'}</p>
    </section>
    {status&&<div className="notice search-status" role="status" aria-live="polite">{status}</div>}
    {vets.length>0&&<div className="vet-results-heading"><div><p className="eyebrow">{te?'శోధన ఫలితాలు':'SEARCH RESULTS'}</p><h2>{te?`${vets.length} ధృవీకరించిన క్లినిక్‌లు`:`${vets.length} verified ${vets.length===1?'clinic':'clinics'}`}</h2></div>{searchMode==='nearby'&&<span className="count-pill">{radius} km</span>}</div>}
    {vets.length>0&&<div className="vet-list">{vets.map((v,i)=><article className="vet-card" key={`${v.name}-${v.latitude}-${i}`}><div className="vet-card-heading"><span className="clinic-avatar"><Icon name="heartPulse"/></span><div><p className="demo-label"><Icon name="check" size={13}/> {te?'ఆధారాలు సమీక్షించబడ్డాయి':'CREDENTIALS REVIEWED'}</p><h2>{v.clinicName||v.name}</h2>{v.clinicName&&<p className="vet-name">{v.name}</p>}</div></div><p className="vet-address">{v.address}</p>{searchMode==='nearby'&&Number.isFinite(v.distanceKm)&&<p className="vet-distance"><Icon name="pin" size={16}/><strong>{v.distanceKm} km</strong><span>{te?'సరళరేఖ దూరం':'straight-line estimate'}</span></p>}{v.availableForConsultations&&<p className="availability"><span/>{te?'సంప్రదింపుల అభ్యర్థనలను స్వీకరిస్తున్నారు':'Accepting consultation requests'}</p>}<div className="vet-card-actions">{clinicNumber(v.phone)&&<a className="button primary" href={'tel:'+clinicNumber(v.phone)}><Icon name="chat" size={17}/>{te?'క్లినిక్‌కు కాల్ చేయండి':'Call clinic'} · {v.phone}</a>}{v.mapsUrl&&<a className="button secondary" target="_blank" rel="noreferrer" href={v.mapsUrl}><Icon name="pin" size={17}/>{te?'దిశలు':'Directions'}</a>}</div></article>)}</div>}
    {searchMode==='all'&&!vets.length&&<EmptyState icon="pin" title={te?'క్లినిక్ వివరాలు ప్రస్తుతం అందుబాటులో లేవు':'No verified clinics are listed here yet'}>{te?'పైన ఉన్న ప్రభుత్వ సేవల వివరాలు చూడండి.':'Use the government contacts above.'}</EmptyState>}
    {searchMode==='nearby'&&!vets.length&&<EmptyState icon="pin" title={te?radius+' కి.మీ. పరిధిలో క్లినిక్‌లు కనిపించలేదు':'No listed clinics within '+radius+' km'}>{te?'పరిధిని పెంచండి లేదా మీ పశువైద్య విభాగాన్ని నేరుగా సంప్రదించండి. అత్యవసర పరిస్థితిలో ఆలస్యం చేయవద్దు.':'Try a wider radius or contact your local animal-health service. For emergencies, contact a veterinarian immediately.'}</EmptyState>}
    <div className="directory-note"><Icon name="warning" size={17}/><span>{te?'దూరం సరళరేఖ అంచనా మాత్రమే; క్లినిక్ సమయాలు ప్రత్యక్షంగా అందుబాటులో ఉండకపోవచ్చు. అత్యవసర పరిస్థితిలో స్థాన శోధన కోసం వేచి ఉండవద్దు.':'Distances are estimates and clinic hours are not live. For an emergency, do not wait for a location search.'}</span></div>
  </section>;
}
