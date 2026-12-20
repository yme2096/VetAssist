import {useState} from 'react';
import {Link,useLocation,useNavigate} from 'react-router-dom';
import {useAuth} from '../context/AuthContext';
import {useLanguage} from '../context/LanguageContext';
import Icon from '../components/Icon';

export default function Register(){
  const location=useLocation(),veterinarian=location.pathname==='/register/veterinarian',nav=useNavigate(),{register}=useAuth(),{language,t}=useLanguage();
  const requestedReturn=new URLSearchParams(location.search).get('returnTo');
  const safeReturn=requestedReturn?.startsWith('/')&&!requestedReturn.startsWith('//')&&!requestedReturn.includes('\\')?requestedReturn:null;
  const restrictedDemo=import.meta.env.VITE_DEMO_MODE==='true';
  const [form,setForm]=useState({fullName:'',email:'',phone:'',password:'',syntheticDemoConsent:false}),[error,setError]=useState(''),[busy,setBusy]=useState(false);
  const change=e=>setForm({...form,[e.target.name]:e.target.value});
  const submit=async e=>{e.preventDefault();if(busy)return;setBusy(true);setError('');try{const result=await register(form,veterinarian);nav(result?.verificationRequired?`/verify-email?email=${encodeURIComponent(form.email)}${safeReturn?`&returnTo=${encodeURIComponent(safeReturn)}`:''}`:(safeReturn|| (veterinarian?'/veterinarian-pending':'/dashboard')),{replace:true})}catch(x){setError(te?'ఖాతా సృష్టించలేకపోయాం. మీ వివరాలు సరిచూసి మళ్లీ ప్రయత్నించండి.':x.response?.data?.message||'Registration failed. Please check your details.')}finally{setBusy(false)}};
  const te=language==='te';
  return <section className="auth-layout register-layout">
    <aside className="auth-sidepanel"><span className="auth-side-icon"><Icon name={veterinarian?'user':'animal'} size={25}/></span><p className="auth-side-kicker">{veterinarian?(te?'పశువైద్యులు':'VETERINARIAN'):(te?'రైతు':'FARMER')} · VETASSIST</p><h2>{veterinarian?(te?'మీ నైపుణ్యాన్ని రైతులతో కలపండి':'Make it easier for farmers to reach your clinic'):(te?'మీ సంరక్షణ రికార్డులను ఒకేచోట ఉంచండి':'Keep your animal care details together')}</h2><p>{veterinarian?(te?'ధృవీకరణ పూర్తయ్యాక, సంప్రదింపుల అభ్యర్థనలను నిర్వహించండి.':'After credential review, you can manage consultation requests.'):(te?'జంతువుల వివరాలు, ఆరోగ్య తనిఖీలు మరియు గుర్తింపులను సులభంగా నిర్వహించండి.':'Manage animal details, health checks, and care reminders in one place.')}</p><div className="auth-side-note"><Icon name="shield" size={18}/><span>{te?'మీ పాత్రకు అనుగుణంగా ఖాతా అనుమతులు పరిమితం చేయబడతాయి.':'Your account access is limited to your role.'}</span></div></aside>
    <div className="auth-content"><p className="eyebrow"><span className="eyebrow-dot"/>{veterinarian?(te?'పశువైద్యుల నమోదు':'VETERINARIAN ONBOARDING'):(te?'రైతు ఖాతా':'FARMER ACCOUNT')}</p><h1>{veterinarian?(te?'పశువైద్య ఖాతా సృష్టించండి':'Create veterinarian account'):(te?'రైతు ఖాతా సృష్టించండి':'Create your farmer account')}</h1><p className="auth-intro">{te?'కొన్ని ప్రాథమిక వివరాలతో ప్రారంభించండి.':'Start with a few basic details.'}</p>
      <form className="auth-form" onSubmit={submit}>{error&&<div className="error" role="alert"><Icon name="warning" size={18}/>{error}</div>}
        <label>{te?'పూర్తి పేరు':'Full name'}<input name="fullName" autoComplete="name" required maxLength="120" value={form.fullName} onChange={change}/></label>
        <label>{te?'ఇమెయిల్':'Email'}<input name="email" type="email" autoComplete="email" required value={form.email} onChange={change}/></label>
        <label>{te?'మొబైల్ నంబర్':'Mobile number'}<input name="phone" type="tel" autoComplete="tel" required maxLength="30" value={form.phone} onChange={change}/></label>
        <label>{te?'పాస్‌వర్డ్':'Password'}<input name="password" type="password" autoComplete="new-password" minLength="10" maxLength="72" required value={form.password} onChange={change}/><small>{te?'కనీసం 10 అక్షరాలు ఉపయోగించండి.':'Use at least 10 characters.'}</small></label>
        {restrictedDemo&&<label className="checkbox"><input name="syntheticDemoConsent" type="checkbox" required checked={form.syntheticDemoConsent} onChange={e=>setForm({...form,syntheticDemoConsent:e.target.checked})}/><span>{te?'నేను సింథటిక్ పరీక్ష వివరాలనే ఉపయోగిస్తాను. నిజమైన రైతు, జంతువు, ఆరోగ్యం లేదా పశువైద్య పత్రాల సమాచారాన్ని నమోదు చేయను.':'I will use synthetic test details only. I will not submit real farmer, animal, health, or veterinarian credential data.'}</span></label>}
        {veterinarian&&<div className="notice"><Icon name="shield" size={18}/><span>{te?'ఖాతా సృష్టించిన తర్వాత లైసెన్స్ వివరాలు మరియు పత్రాన్ని సమర్పించండి. ధృవీకరణ పూర్తయ్యే వరకు సంప్రదింపులు స్వీకరించలేరు.':'Submit your license details and credential document after account creation. An administrator must verify your account before you can receive consultations.'}</span></div>}
        <button className="button primary auth-submit" disabled={busy}>{busy?<><span className="button-spinner"/>{te?'ఖాతా సృష్టిస్తోంది…':'Creating account…'}</>:<>{t.createAccount}<Icon name="arrow" size={17}/></>}</button>
        <p className="auth-switch">{te?'ఇప్పటికే ఖాతా ఉందా?':'Already registered?'} <Link to={safeReturn?'/login?returnTo='+encodeURIComponent(safeReturn):'/login'}>{t.signIn}</Link></p>
      </form>
    </div>
  </section>;
}
