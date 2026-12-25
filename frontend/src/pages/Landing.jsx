import PrivateDraft,{clearDraft} from '../components/PrivateDraft';
import VoiceControls from '../components/VoiceControls';
import {submissionKey,finishSubmission} from '../services/submissionKeys';
import OfflinePrecautions from '../components/OfflinePrecautions';
import GuestGate,{takePending,StartupNotice} from '../components/GuestGate';
import {useAssessmentStartup} from '../services/assessmentStartup';
import {careLabel} from '../i18n/careLabels';
import {useEffect,useState} from 'react';
import {Link,useNavigate} from 'react-router-dom';
import {useLanguage} from '../context/LanguageContext';
import {useAuth} from '../context/AuthContext';
import {animalApi,assessmentApi,guestApi} from '../services/api';
import {emergencyObservations} from '../services/emergencyScreen';
import Icon from '../components/Icon';

const species=[['Cow','ఆవు'],['Buffalo','గేదె'],['Calf','దూడ'],['Goat','మేక'],['Sheep','గొర్రె'],['Poultry','కోళ్లు'],['Dog','కుక్క'],['Other livestock','ఇతర పశువు'],['Other','ఇతర జంతువు']];
export default function Landing(){
  const {language,setLanguage,t}=useLanguage(),te=language==='te', {user,loading}=useAuth()||{},nav=useNavigate();
  const [animalType,setAnimalType]=useState('Cow'),[description,setDescription]=useState(''),[animalId,setAnimalId]=useState(''),[animals,setAnimals]=useState([]),[consent,setConsent]=useState(false),[busy,setBusy]=useState(false),[error,setError]=useState('');
  useEffect(()=>{let active=true;if(user?.role==='FARMER')animalApi.list().then(r=>{if(active)setAnimals(r.data||[])}).catch(()=>{if(active)setError(te?'జంతు రికార్డులు లోడ్ కాలేదు.':'Animal records could not be loaded. Refresh before linking this check.')});return()=>{active=false}},[user?.role,user?.id]);
  const [gated,setGated]=useState(false),startup=useAssessmentStartup();
  useEffect(()=>{if(user?.role==='FARMER'){const pending=takePending('/');if(pending){setDescription(pending.description);setAnimalType(pending.animalType)}}},[user?.id]);
  const urgent=emergencyObservations({symptoms:[],description},language);
  const submit=async e=>{
    e.preventDefault();if(busy||loading)return;
    if(!description.trim()){setError(te?'మీరు గమనించిన లక్షణాలను నమోదు చేయండి.':'Describe what you have noticed about the animal.');return}
    setBusy(true);setError('');
    const animal=animals.find(a=>String(a.id)===animalId);
    const assessment={animalType:animal?.animalType||animalType,animalName:animal?.name||'',breed:animal?.breed||'',age:animal?.age??null,sex:animal?.sex||'UNKNOWN',symptoms:[],description:description.trim(),duration:'UNKNOWN',eatingStatus:'UNKNOWN',drinkingStatus:'UNKNOWN',standingNormally:null,breathingNormal:null,temperature:null,gettingWorse:null,otherAnimalsAffected:null,language,allowAiProcessing:consent,animalId:animal?.id||null};
    try{
      if(!urgent.length&&!await startup.prepare())return;
      const scope=user?.role==='FARMER'?'farmer.'+user.id:'guest';
      const guest=scope==='guest', key=await submissionKey(scope,assessment,guest);
      if(guest){const {data}=await guestApi.create({assessment,allowAiProcessing:consent},key);finishSubmission(scope);clearDraft('home',scope);sessionStorage.setItem('vetassist.guest.'+data.id,data.sessionToken);nav('/guest-cases/'+data.id)}
      else {const {data}=await assessmentApi.create(assessment,key);finishSubmission(scope);clearDraft('home',scope);nav('/results/'+data.id)}
    }catch(e){if(e.response?.status===428){setGated(true);return}setError(te?'వివరాలను పంపలేకపోయాం. మళ్లీ ప్రయత్నించండి. అత్యవసరమైతే వెంటనే పశువైద్యుడిని సంప్రదించండి.':'We could not send your observations. Try again. If this is urgent, contact a veterinarian now.')}
    finally{setBusy(false)}
  };
  return <div className="care-home" lang={language}>
    <section className="care-home-grid">
      <div className="care-home-intro">
        <div className="care-home-language"><label htmlFor="home-language">{te?'భాష':'Language'}</label><select id="home-language" value={language} onChange={e=>setLanguage(e.target.value)}><option value="en">English</option><option value="te">తెలుగు</option></select></div>
        <p className="eyebrow"><span className="eyebrow-dot"/>{te?'పశువుల ఆరోగ్య సహాయం':'LIVESTOCK HEALTH ASSISTANCE'}</p>
        <h1>{te?'మీ పశువులో ఏ మార్పు గమనించారు?':'What have you noticed about your animal?'}</h1>
        <p className="care-home-lead">{te?'గమనించిన వివరాలను చెప్పండి. అత్యవసర హెచ్చరికలను చూడండి, పశువైద్య సహాయం పొందండి.':'Describe the signs you see. Get safety-first guidance and find veterinary help.'}</p>
        <div className="care-home-art" aria-hidden="true"><img src="/livestock-landscape.svg" alt=""/></div>
        <div className="care-home-links"><a className="care-emergency-shortcut" href="#emergency-help"><Icon name="warning" size={19}/>{t.emergency}</a><Link to="/vets"><Icon name="pin" size={19}/>{t.nearby}</Link>{!user&&<><Link className="care-auth" to="/login">{t.signIn}</Link><Link className="care-auth" to="/register">{t.createAccount}</Link></>}</div>
      </div>
      <form className="care-home-form" onSubmit={submit}>
        <div className="care-form-title"><span className="care-form-icon"><Icon name="heartPulse" size={23}/></span><div><h2>{te?'ఆరోగ్య సహాయం పొందండి':'Get health assistance'}</h2><p>{user?(te?'మీ జంతు రికార్డును ఎంచుకోవచ్చు.':'Choose a record to save this check to an animal.'):(te?'ఖాతా లేకుండానే ప్రారంభించవచ్చు.':'Start without an account.')}</p></div></div>
        {user?.role==='FARMER'&&animals.length>0&&<label>{te?'జంతు రికార్డు (ఐచ్ఛికం)':'Animal record (optional)'}<select disabled={busy} value={animalId} onChange={e=>{setAnimalId(e.target.value);const a=animals.find(x=>String(x.id)===e.target.value);if(a)setAnimalType(a.animalType)}}><option value="">{te?'రికార్డు ఎంచుకోలేదు':'No record selected'}</option>{animals.map(a=><option key={a.id} value={a.id}>{a.name} · {careLabel(a.animalType,language)}</option>)}</select></label>}
        <label>{te?'జంతువు రకం':'Animal species'}<select value={animalType} disabled={!!animalId||busy} onChange={e=>setAnimalType(e.target.value)}>{species.map(([key,label])=><option key={key} value={key}>{te?label:key}</option>)}</select></label>
        <label htmlFor="home-description">{te?'మీరు గమనించిన లక్షణాలు':'Describe the symptoms'}<textarea id="home-description" value={description} onChange={e=>{startup.cancel();setDescription(e.target.value);setError('')}} maxLength={2000} placeholder={te?'ఏ మార్పులు గమనించారు? ఎప్పుడు మొదలయ్యాయి?':'What changed, and when did you first notice it?'}/></label>
        <VoiceControls language={language} onText={text=>setDescription(old=>(old+' '+text).trim().slice(0,2000))} text={urgent.length?(te?'వెంటనే పశువైద్యుడిని సంప్రదించండి.':'Contact a veterinarian now.'):''}/>
        <PrivateDraft scope="home" owner={user?.role==='FARMER'?'farmer.'+user.id:'guest'} language={language} value={{description,animalType}} onRestore={v=>{setDescription(v.description||'');setAnimalType(v.animalType||'Cow')}}/>
        {!urgent.length&&<label className="checkbox"><input type="checkbox" disabled={busy} checked={consent} onChange={e=>setConsent(e.target.checked)}/><span>{te?'ఈ వివరాలు, జంతు చరిత్రను ప్రశ్నల ఎంపిక కోసం Groqకు పంపేందుకు నా అనుమతి ఉంది.':'Allow Groq to use these details and linked animal history to select clarification questions.'}</span></label>}
        {urgent.length>0&&<div className="care-inline-urgent" role="alert"><strong>{te?'అత్యవసర హెచ్చరిక':'Emergency warning'}</strong><p>{te?'వెంటనే పశువైద్యుడిని సంప్రదించండి. ఆన్‌లైన్ సమాధానం కోసం వేచి ఉండవద్దు.':'Contact a veterinarian now. Do not wait for an online response.'}</p><ul>{urgent.map(x=><li key={x.key}>{x.label}</li>)}</ul><OfflinePrecautions observations={urgent} species={animalType} language={language}/><a href="tel:1962">{te?'1962కు కాల్ చేయండి':'Call 1962'}</a> · <Link to="/vets">{te?'పశువైద్యులను కనుగొనండి':'Find veterinary contacts'}</Link></div>}
        {gated&&!urgent.length&&<GuestGate te={te} path="/" draft={{animalType,description}}/>}
        {startup.waiting&&<StartupNotice te={te} cancel={startup.cancel}/>}
        {error&&<p className="error" role="alert">{error}</p>}
        <button className="button primary care-submit" disabled={busy||loading||(gated&&!urgent.length)}>{busy?(te?'పంపుతోంది…':'Sending…'):(te?'ఆరోగ్య సహాయం పొందండి':'Get Health Assistance')}<Icon name="arrow" size={19}/></button>
        <p className="care-form-note"><Icon name="shield" size={16}/>{te?'ఇది వైద్య నిర్ధారణ కాదు. అత్యవసర పరిస్థితిలో వెంటనే పశువైద్యుడిని సంప్రదించండి.':'This is not a diagnosis. For urgent signs, contact a veterinarian immediately.'}</p>
      </form>
    </section>
    <section id="emergency-help" className="care-emergency-bar" aria-label={te?'అత్యవసర సహాయం':'Emergency help'}>
      <span className="care-urgent-icon"><Icon name="warning" size={22}/></span><div><h2>{te?'అత్యవసర సహాయం':'Emergency help'}</h2><p>{te?'తీవ్రంగా పొట్ట ఉబ్బడం, శ్వాస ఇబ్బంది లేదా కుప్పకూలడం ఉంటే వెంటనే పశువైద్యుడిని సంప్రదించండి.':'For severe swelling, breathing trouble or collapse, contact a veterinarian immediately.'}</p></div>
      <div className="care-urgent-actions"><a className="button secondary" href="tel:1962">{te?'1962కు కాల్ చేయండి':'Call 1962 · AP'}</a><Link className="button secondary" to="/vets">{te?'సంప్రదింపులు':'Find contacts'}<Icon name="arrow" size={17}/></Link></div>
    </section>
  </div>;
}
