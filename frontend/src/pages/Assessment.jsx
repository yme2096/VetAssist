import PrivateDraft,{clearDraft} from '../components/PrivateDraft';
import VoiceControls from '../components/VoiceControls';
import {submissionKey,finishSubmission} from '../services/submissionKeys';
import OfflinePrecautions from '../components/OfflinePrecautions';
import GuestGate,{takePending,StartupNotice} from '../components/GuestGate';
import {useAssessmentStartup} from '../services/assessmentStartup';
import {careLabel} from '../i18n/careLabels';
import {emergencyObservations} from '../services/emergencyScreen';
import {useEffect,useMemo,useState} from 'react';
import {Link,useNavigate} from 'react-router-dom';
import {useLanguage} from '../context/LanguageContext';
import {animalApi,assessmentApi,guestApi} from '../services/api';
import Icon from '../components/Icon';
import {useAuth} from '../context/AuthContext';

const symptoms=['Fever','Cough','Difficulty breathing','Diarrhea','Vomiting','Loss of appetite','Weakness','Excessive salivation','Swelling','Wound','Limping','Skin problems','Eye problems','Nasal discharge','Reduced milk production','Abnormal behavior','Other'];
const symptomTe=['జ్వరం','దగ్గు','శ్వాస తీసుకోవడంలో ఇబ్బంది','విరేచనాలు','వాంతులు','ఆకలి తగ్గడం','బలహీనత','అధిక లాలాజలం','వాపు','గాయం','కుంటడం','చర్మ సమస్యలు','కంటి సమస్యలు','ముక్కు స్రావం','పాల ఉత్పత్తి తగ్గడం','అసాధారణ ప్రవర్తన','ఇతర'];
const symptomEn=['Fever','Cough','Difficulty breathing','Diarrhea','Vomiting','Loss of appetite','Weakness','Excessive salivation','Swelling','Wound','Limping','Skin problems','Eye problems','Nasal discharge','Reduced milk production','Abnormal behavior','Other'];
const initial={animalType:'Cow',age:'',sex:'UNKNOWN',breed:'',animalName:'',symptoms:[],description:'',duration:'UNKNOWN',eatingStatus:'UNKNOWN',drinkingStatus:'UNKNOWN',standingNormally:null,breathingNormal:null,temperature:'',gettingWorse:null,otherAnimalsAffected:null};
const stepNames=['animalDetails','symptomsTitle','observationsTitle','onset','reviewTitle'];
const durations={UNKNOWN:['Not sure','తెలియదు'],LESS_THAN_6_HOURS:['Less than 6 hours','6 గంటల కంటే తక్కువ'],SIX_TO_24_HOURS:['6–24 hours','6–24 గంటలు'],ONE_TO_3_DAYS:['1–3 days','1–3 రోజులు'],MORE_THAN_3_DAYS:['More than 3 days','3 రోజుల కంటే ఎక్కువ']};
const statusValues={NORMAL:['Normal','సాధారణం'],REDUCED:['Reduced','తగ్గింది'],NOT_EATING:['Not eating','తినడం లేదు'],NOT_DRINKING:['Not drinking','నీరు తాగడం లేదు'],UNKNOWN:['Not sure','తెలియదు']};
const sexValues={UNKNOWN:['Not sure','తెలియదు'],FEMALE:['Female','ఆడ'],MALE:['Male','మగ']};

export default function Assessment(){
  const [form,setForm]=useState(initial),[step,setStep]=useState(1),[error,setError]=useState(''),[sending,setSending]=useState(false);
  const nav=useNavigate(),{language,t}=useLanguage(),{user,loading:authLoading}=useAuth()||{user:null,loading:false},[image,setImage]=useState(null),[animals,setAnimals]=useState([]),[animalsLoading,setAnimalsLoading]=useState(true),[unit,setUnit]=useState('C'),[allowAiProcessing,setAllowAiProcessing]=useState(false);
  useEffect(()=>{let active=true;if(!user){setAnimals([]);setAnimalsLoading(false);return()=>{active=false}}setAnimalsLoading(true);animalApi.list().then(r=>{if(active)setAnimals(r.data||[])}).catch(()=>{}).finally(()=>{if(active)setAnimalsLoading(false)});return()=>{active=false}},[user]);
  const [gated,setGated]=useState(false),startup=useAssessmentStartup();
  useEffect(()=>{if(user?.role==='FARMER'){const pending=takePending('/assessment');if(pending){setForm(pending.form);setUnit(pending.unit);setStep(1)}}},[user?.id]);
  const set=(key,value)=>setForm(current=>({...current,[key]:value}));
  const locale=language==='te'?1:0;
  const temperatureC=useMemo(()=>{if(form.temperature==='')return null;const value=Number(form.temperature);return unit==='F'?(value-32)*5/9:value},[form.temperature,unit]);
  const changeUnit=next=>{if(next===unit)return;if(form.temperature!==''){const old=Number(form.temperature);const converted=next==='F'?(old*9/5)+32:(old-32)*5/9;set('temperature',String(Math.round(converted*10)/10))}setUnit(next)};
  const next=()=>{
    setError('');
    if(step===1&&form.age!==''&&(!Number.isFinite(+form.age)||+form.age<0||+form.age>80)){setError(locale?'వయస్సు 0 నుంచి 80 సంవత్సరాల మధ్య ఉండాలి.':'Age must be between 0 and 80 years.');return}
    if(step===4&&form.temperature!==''&&(!Number.isFinite(temperatureC)||temperatureC<=20||temperatureC>50)){setError(language==='te'?'ఉష్ణోగ్రతను °Cలో 20.1–50 మధ్య లేదా °Fలో 68.1–122 మధ్య నమోదు చేయండి.':'Enter a temperature between 20.1–50 °C or 68.1–122 °F.');return}
    setStep(s=>Math.min(5,s+1));
  };
  const toggleSymptom=value=>set('symptoms',form.symptoms.includes(value)?form.symptoms.filter(x=>x!==value):[...form.symptoms,value]);
  const submit=async()=>{
    if(sending)return;
    if(!form.symptoms.length&&!form.description.trim()){setError(t.symptomRequired);return}
    setSending(true);setError('');
    try{
      const payload={...form,language,allowAiProcessing,animalId:form.animalId?Number(form.animalId):null,age:form.age?Number(form.age):null,temperature:temperatureC===null?null:Number(temperatureC.toFixed(2))};
      if(!urgent.length&&!await startup.prepare())return;
      const scope=user?.role==='FARMER'?'farmer.'+user.id:'guest';
      const key=await submissionKey(scope,{...payload,file:image?{name:image.name,size:image.size,lastModified:image.lastModified}:null},!user);
      let data;
      if(!user){({data}=await guestApi.create({assessment:payload,allowAiProcessing},key));finishSubmission(scope);clearDraft('assessment',scope);sessionStorage.setItem(`vetassist.guest.${data.id}`,data.sessionToken);nav(`/guest-cases/${data.id}`);return}
      if(image){const multipart=new FormData();multipart.append('assessment',new Blob([JSON.stringify(payload)],{type:'application/json'}));multipart.append('image',image);({data}=await assessmentApi.createWithImage(multipart,key))}
      else ({data}=await assessmentApi.create(payload,key));
      finishSubmission(scope);clearDraft('assessment',scope);nav(`/results/${data.id}`);
    }catch(e){if(e.response?.status===428){setGated(true);return}setError(t.errorTryAgain)}finally{setSending(false)}
  };
  const animalOptionChange=id=>{const selected=animals.find(a=>String(a.id)===id);setForm(current=>({...current,animalId:id,animalType:selected?.animalType||current.animalType,animalName:selected?.name||'',breed:selected?.breed||'',age:selected?.age??'',sex:selected?.sex||'UNKNOWN'}))};
  const urgent=emergencyObservations(form,language);
  if(authLoading)return <section className="result-skeleton" aria-label="Loading account state"><i/><i/><div/></section>;
  return <section className="assessment-page">
    <div className="assessment-heading"><div><p className="eyebrow"><span className="eyebrow-dot"/>{t.healthCheck}</p><h1>{language==='te'?'జంతువు గురించి చెప్పండి':'Tell us what you observe'}</h1><p>{language==='te'?'ఇది ఐదు చిన్న దశలు. తెలిసిన వివరాలనే నమోదు చేయండి.':'A guided five-step check. Share only what you know; estimates are okay to leave blank.'}</p></div><span className="assessment-heading-icon"><Icon name="heartPulse" size={27}/></span></div>
    {urgent.length>0&&<div className="emergency big" role="alert"><strong>{language==='te'?'అత్యవసర సూచన':'Emergency warning'}</strong><p>{language==='te'?'వెంటనే స్థానిక పశువైద్యుడిని సంప్రదించండి. ఆన్‌లైన్ సమాధానం కోసం వేచి ఉండకండి.':'Contact a local veterinarian now. Do not wait for an online response.'}</p><ul>{urgent.map(x=><li key={x.key}>{x.label}</li>)}</ul><OfflinePrecautions observations={urgent} species={form.animalType} language={language}/><a href="tel:1962">{locale?'1962కు కాల్ చేయండి':'Call 1962 in AP'}</a> · <Link to="/vets">{language==='te'?'పశువైద్యులను కనుగొనండి':'Find veterinarians'}</Link></div>}
    <section className="assessment-card">
      <div className="assessment-topline"><span>{t.step} {step} {t.of} 5</span><span>{t[stepNames[step-1]]}</span></div>
      <div className="progress assessment-progress" role="progressbar" aria-valuemin="1" aria-valuemax="5" aria-valuenow={step} aria-label={`${t.step} ${step} ${t.of} 5`}><i style={{width:`${step*20}%`}}/></div>
      <div className="step-indicators" aria-hidden="true">{stepNames.map((name,index)=><span key={name} className={index+1<step?'complete':index+1===step?'current':''}><i>{index+1<step?<Icon name="check" size={13}/>:index+1}</i></span>)}</div>
      <PrivateDraft scope="assessment" owner={user?.role==='FARMER'?'farmer.'+user.id:'guest'} language={language} value={{form,unit}} onRestore={v=>{if(v.form)setForm({...initial,...v.form});if(v.unit)setUnit(v.unit);setStep(1)}}/>
      {startup.waiting&&<StartupNotice te={!!locale} cancel={startup.cancel}/>}
      {gated&&!urgent.length&&<GuestGate te={!!locale} path="/assessment" draft={{form,unit}}/>}
      {error&&<div className="error field-error" role="alert"><Icon name="warning" size={19}/>{error}</div>}

      {step===1&&<fieldset className="assessment-fields"><legend>{t.animalDetails}</legend><p className="field-intro">{language==='te'?'జంతువు గురించి తెలిసిన వివరాలను జోడించండి.':'Link an existing record or enter a few details. You can leave optional fields blank.'}</p>
        {user&&animals.length>0&&<label className="field-wide">{t.linkAnimal} <span className="optional-tag">{t.optional}</span><select value={form.animalId||''} onChange={e=>animalOptionChange(e.target.value)}><option value="">{t.noLinkedAnimal}</option>{animals.map(a=><option key={a.id} value={a.id}>{a.name||a.animalType}</option>)}</select></label>}
        {animalsLoading&&<p className="inline-loading">{language==='te'?'జంతు రికార్డులను లోడ్ చేస్తున్నాం…':'Loading animal records…'}</p>}
        {!user&&<p className="field-hint field-wide"><Icon name="shield" size={18}/>{language==='te'?'మీరు అతిథిగా కొనసాగవచ్చు. అత్యవసర హెచ్చరికలకు ఖాతా అవసరం లేదు.':'You can continue as a guest. No account is needed to see an emergency warning.'}</p>}
        {user&&!animalsLoading&&!animals.length&&<p className="field-hint field-wide"><Icon name="records" size={18}/>{t.noAnimals}. {t.addAnimalFirst} <Link to="/animals">{language==='te'?'జంతువును జోడించండి':'Add an animal'}</Link>.</p>}
        <label>{t.animalType}<select disabled={!!form.animalId} value={form.animalType} onChange={e=>set('animalType',e.target.value)}>{['Cow','Buffalo','Calf','Goat','Sheep','Poultry','Dog','Other','Other livestock'].map(x=><option value={x} key={x}>{careLabel(x,language)}</option>)}</select></label>
        <label>{t.animalName} <span className="optional-tag">{t.optional}</span><input aria-label={locale?"పేరు లేదా గుర్తింపు (ఐచ్ఛికం)":"Name or ID (optional)"} disabled={!!form.animalId} value={form.animalName} onChange={e=>set('animalName',e.target.value)} maxLength="120"/></label>
        <label>{t.age} <span className="optional-tag">{t.optional}</span><input type="number" min="0" max="80" step="0.1" disabled={!!form.animalId} value={form.age} onChange={e=>set('age',e.target.value)}/></label>
        <label>{t.sex}<select disabled={!!form.animalId} value={form.sex} onChange={e=>set('sex',e.target.value)}>{Object.entries(sexValues).map(([key,labels])=><option key={key} value={key}>{labels[locale]}</option>)}</select></label>
        <label>{t.breed} <span className="optional-tag">{t.optional}</span><input disabled={!!form.animalId} value={form.breed} onChange={e=>set('breed',e.target.value)} maxLength="100"/></label>
      </fieldset>}

      {step===2&&<fieldset className="assessment-fields symptom-fields"><legend>{t.symptomsTitle}</legend><p className="field-intro">{t.chooseSymptoms}</p><div className="symptom-grid field-wide">{symptoms.map((symptom,index)=><label key={symptom} className={`symptom-option${form.symptoms.includes(symptom)?' selected':''}`}><input type="checkbox" aria-label={locale?symptomTe[index]:symptomEn[index]} checked={form.symptoms.includes(symptom)} onChange={()=>toggleSymptom(symptom)}/><span className="symptom-check"><Icon name="check" size={14}/></span><span>{locale?symptomTe[index]:symptomEn[index]}</span></label>)}</div><p className="field-hint field-wide"><Icon name="warning" size={18}/>{language==='te'?'తీవ్రమైన శ్వాస ఇబ్బంది, కుప్పకూలడం లేదా ఎక్కువ రక్తస్రావం ఉంటే వెంటనే పశువైద్యుడిని సంప్రదించండి.':'If the animal is struggling to breathe, has collapsed, or is bleeding severely, contact a veterinarian immediately.'}</p></fieldset>}

      {step===3&&<fieldset className="assessment-fields"><legend>{t.observationsTitle}</legend><p className="field-intro">{language==='te'?'లక్షణాలు ఎప్పుడు మొదలయ్యాయి, ఎలా కనిపిస్తున్నాయి అని వివరించండి.':'Describe when the signs started or what they look like.'}</p>
        <label className="field-wide">{t.describeSymptoms} <span className="optional-tag">{t.optional}</span><textarea value={form.description} onChange={e=>set('description',e.target.value)} maxLength="2000" placeholder={language==='te'?'ఉదా: ఎప్పుడు మొదలైంది, నడకలో లేదా ప్రవర్తనలో ఏ మార్పు ఉంది…':'For example: when it started or a change in movement or behavior…'}/><small>{form.description.length}/2000</small></label>
        <div className="assessment-input-actions field-wide"><label className="upload-control"><Icon name="records" size={19}/><span>{t.addPhoto}<small>{!user?(language==='te'?'ఫోటో జోడించడానికి రైతు ఖాతాలో ప్రవేశించండి': 'Sign in to attach a photo'):t.photoLimit}</small></span><input type="file" accept="image/jpeg,image/png" capture="environment" disabled={!user} onChange={e=>{const file=e.target.files?.[0];if(file&&file.size>3*1024*1024){setError(language==='te'?'చిత్రం 3 MB కంటే చిన్నదిగా ఉండాలి.':'Photo must be 3 MB or smaller.');setImage(null)}else{setError('');setImage(file||null)}}}/></label></div>
        <VoiceControls language={language} onText={text=>set('description',(form.description+' '+text).trim().slice(0,2000))}/>
        {image&&<p className="selected-file field-wide"><Icon name="check" size={17}/>{image.name}<button type="button" className="link-button" onClick={()=>setImage(null)}>{language==='te'?'తొలగించు':'Remove'}</button></p>}
        <p className="field-hint field-wide"><Icon name="shield" size={18}/>{t.sendPrivacy}</p>
      </fieldset>}

      {step===4&&<fieldset className="assessment-fields"><legend>{language==='te'?'ఆరంభం మరియు పరిస్థితి':'Timing and current condition'}</legend><p className="field-intro">{language==='te'?'తెలియని వివరాలను అలాగే వదిలేయండి. అత్యవసర సహాయం కోరడాన్ని ఆలస్యం చేయవద్దు.':'If you are unsure about a detail, leave it as unknown. Do not delay urgent veterinary contact.'}</p>
        <label>{t.onset}<select value={form.duration} onChange={e=>set('duration',e.target.value)}>{Object.entries(durations).map(([key,labels])=><option key={key} value={key}>{labels[locale]}</option>)}</select></label>
        <label>{t.eating}<select value={form.eatingStatus} onChange={e=>set('eatingStatus',e.target.value)}>{['NORMAL','REDUCED','NOT_EATING','UNKNOWN'].map(key=><option value={key} key={key}>{statusValues[key][locale]}</option>)}</select></label>
        <label>{t.drinking}<select value={form.drinkingStatus} onChange={e=>set('drinkingStatus',e.target.value)}>{['NORMAL','REDUCED','NOT_DRINKING','UNKNOWN'].map(key=><option value={key} key={key}>{statusValues[key][locale]}</option>)}</select></label>
        <div className="temperature-field"><label htmlFor="animal-temperature">{t.temperature} <span className="optional-tag">{t.optional}</span></label><div className="temperature-control"><input id="animal-temperature" type="number" min={unit==='C'?20.1:68.1} max={unit==='C'?50:122} step="0.1" value={form.temperature} onChange={e=>set('temperature',e.target.value)}/><div className="unit-toggle" role="group" aria-label={language==='te'?'ఉష్ణోగ్రత యూనిట్':'Temperature unit'}><button type="button" className={unit==='C'?'selected':''} aria-pressed={unit==='C'} onClick={()=>changeUnit('C')}>°C</button><button type="button" className={unit==='F'?'selected':''} aria-pressed={unit==='F'} onClick={()=>changeUnit('F')}>°F</button></div></div><small className="field-help">{t.temperatureHint}</small></div>
        <div className="toggle-grid field-wide">{[['standingNormally',t.standing],['breathingNormal',t.breathing],['gettingWorse',t.gettingWorse],['otherAnimalsAffected',t.otherAffected]].map(([key,label])=><label key={key}>{label}<select value={form[key]===null?'':String(form[key])} onChange={e=>set(key,e.target.value===''?null:e.target.value==='true')}><option value="">{locale?'తెలియదు':'Not sure'}</option><option value="true">{locale?'అవును':'Yes'}</option><option value="false">{locale?'కాదు':'No'}</option></select></label>)}</div>
      </fieldset>}

      {step===5&&<div className="assessment-review"><h2>{t.reviewTitle}</h2><p className="field-intro">{language==='te'?'మీరు నమోదు చేసిన వివరాలు సరిచూసి, సురక్షిత సూచనల కోసం పంపండి.':'Check the details you entered, then submit for safety-first guidance.'}</p>{!urgent.length&&<label className="checkbox field-wide"><input type="checkbox" checked={allowAiProcessing} onChange={e=>setAllowAiProcessing(e.target.checked)}/><span>{language==='te'?'ఈ ఆరోగ్య వివరాలు, సంబంధిత జంతు చరిత్రను పశువైద్యుడు సమీక్షించిన మూలాల ఆధారంగా AI వివరణ కోసం Groqకు పంపడానికి నేను అంగీకరిస్తున్నాను. ఇది నిర్ధారణ లేదా చికిత్స కాదు.':'I consent to sending these health details and relevant linked animal history to Groq for an AI explanation grounded in veterinarian-reviewed sources. This is not a diagnosis or treatment.'}</span></label>}<div className="review-list">
          <div className="review-row"><span>{t.animalDetails}</span><strong>{form.animalName||careLabel(form.animalType,language)}{form.age?` · ${form.age} ${language==='te'?'సంవత్సరాలు':'years'}`:''}{form.breed?` · ${form.breed}`:''}</strong></div>
          <div className="review-row"><span>{t.symptomsTitle}</span><strong>{form.symptoms.length?form.symptoms.map((s)=>locale?symptomTe[symptomEn.indexOf(s)]:s).join(', '):(form.description.trim()?t.describeSymptoms:'—')}</strong></div>
          {form.description.trim()&&<div className="review-row"><span>{t.observationsTitle}</span><strong>{form.description}</strong></div>}
          <div className="review-row"><span>{t.onset}</span><strong>{durations[form.duration][locale]}</strong></div>
          <div className="review-row"><span>{t.eating} / {t.drinking}</span><strong>{statusValues[form.eatingStatus][locale]} / {statusValues[form.drinkingStatus][locale]}</strong></div>
          {temperatureC!==null&&<div className="review-row"><span>{t.temperature}</span><strong>{Number(temperatureC).toFixed(1)} °C</strong></div>}
          <div className="review-row"><span>{language==='te'?'అదనపు సమాచారం':'Additional observations'}</span><strong>{[[form.standingNormally,t.standing],[form.breathingNormal,t.breathing],[form.gettingWorse,t.gettingWorse],[form.otherAnimalsAffected,t.otherAffected]].filter(([value])=>value!==null).map(([value,label])=>label+' '+(value?(locale?'అవును':'Yes'):(locale?'కాదు':'No'))).join(', ')|| (language==='te'?'ఏవీ ఎంచుకోలేదు':'None selected')}</strong></div>
          {image&&<div className="review-row"><span>{t.addPhoto}</span><strong>{image.name}</strong></div>}
        </div><div className="review-safety"><Icon name="shield" size={19}/><span>{language==='te'?'అత్యవసర లక్షణాలు స్వతంత్రంగా గుర్తించబడతాయి. తీవ్రమైన లక్షణాలు ఉంటే ఆన్‌లైన్ సమాధానం కోసం వేచి ఉండవద్దు.':'Emergency warning signs are checked independently. For severe signs, do not wait for an online response.'}</span></div>
      </div>}

      <div className="assessment-footer"><span>{language==='te'?`దశ ${step} / 5`:`Step ${step} of 5`}</span><div className="actions">{step>1&&<button className="button secondary" type="button" disabled={sending} onClick={()=>{setError('');setStep(s=>s-1)}}><Icon name="arrow" className="flip-icon" size={17}/>{t.back}</button>}{step<5?<button className="button primary" type="button" onClick={next}>{t.continue}<Icon name="arrow" size={17}/></button>:<button className="button primary" type="button" disabled={sending||(gated&&!urgent.length)} onClick={submit}>{sending?<><span className="button-spinner"/>{t.submitting}</>:<>{t.submitAssessment}<Icon name="arrow" size={17}/></>}</button>}</div></div>
    </section>
    <p className="assessment-footnote"><Icon name="shield" size={16}/>{language==='te'?'ఇది వైద్య నిర్ధారణ కాదు. అత్యవసర లక్షణాలు ఉంటే వెంటనే పశువైద్యుడిని సంప్రదించండి.':'This is not a diagnosis. Contact a veterinarian immediately if urgent signs are present.'}</p>
  </section>;
}
