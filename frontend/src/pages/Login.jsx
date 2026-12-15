import {useState} from 'react';
import {Link,useLocation,useNavigate} from 'react-router-dom';
import {useAuth} from '../context/AuthContext';
import {useLanguage} from '../context/LanguageContext';
import Icon from '../components/Icon';

export default function Login(){
  const {login}=useAuth(),nav=useNavigate(),loc=useLocation(),{t,language}=useLanguage();
  const [email,setEmail]=useState(''),[password,setPassword]=useState(''),[error,setError]=useState(''),[busy,setBusy]=useState(false);
  const queryReturn=new URLSearchParams(loc.search).get('returnTo');
  const safeReturn=queryReturn?.startsWith('/')&&!queryReturn.startsWith('//')?queryReturn:null;
  const submit=async e=>{e.preventDefault();setBusy(true);setError('');try{const user=await login({email,password});nav(loc.state?.from||safeReturn||(user.role==='ADMIN'?'/admin':'/dashboard'),{replace:true})}catch(x){setError(x.response?.data?.message||'Sign in failed. Check your details and try again.')}finally{setBusy(false)}};
  return <section className="auth-layout">
    <aside className="auth-sidepanel"><span className="auth-side-icon"><Icon name="heartPulse" size={25}/></span><p className="auth-side-kicker">VETASSIST</p><h2>{language==='te'?'మీ జంతువుల సంరక్షణకు ఒక స్పష్టమైన స్థలం':'A clearer place for everyday animal care'}</h2><p>{language==='te'?'జంతు రికార్డులు, ఆరోగ్య తనిఖీలు మరియు పశువైద్య సంప్రదింపులను ఒకేచోట నిర్వహించండి.':'Keep animal records, health checks, and veterinarian conversations together.'}</p><ul><li><Icon name="check" size={16}/>{language==='te'?'జంతు ఆరోగ్య చరిత్ర':'Animal health history'}</li><li><Icon name="check" size={16}/>{language==='te'?'సురక్షిత ప్రాథమిక మార్గదర్శకం':'Safety-first guidance'}</li><li><Icon name="check" size={16}/>{language==='te'?'ధృవీకరించిన పశువైద్యుల కోసం శోధన':'Verified veterinarian discovery'}</li></ul><span className="auth-side-caption">{language==='te'?'పశువైద్యుడిని సంప్రదించడానికి ప్రత్యామ్నాయం కాదు.':'Designed to support, never replace, veterinary care.'}</span></aside>
    <div className="auth-content"><p className="eyebrow"><span className="eyebrow-dot"/>{t.welcomeBack}</p><h1>{language==='te'?'VetAssist‌లో ప్రవేశించండి':'Sign in to VetAssist'}</h1><p className="auth-intro">{language==='te'?'మీ సంరక్షణ సమాచారాన్ని కొనసాగించడానికి ప్రవేశించండి.':'Sign in to continue to your care information.'}</p><form className="auth-form" onSubmit={submit}>{error&&<div className="error" role="alert"><Icon name="warning" size={18}/>{error}</div>}<label>{language==='te'?'ఇమెయిల్':'Email'}<input type="email" autoComplete="email" required value={email} onChange={e=>setEmail(e.target.value)}/></label><label>{language==='te'?'పాస్‌వర్డ్':'Password'}<input type="password" autoComplete="current-password" required value={password} onChange={e=>setPassword(e.target.value)}/></label><div className="auth-links"><Link to="/forgot-password">{language==='te'?'పాస్‌వర్డ్ మర్చిపోయారా?':'Forgot password?'}</Link></div><button className="button primary auth-submit" disabled={busy}>{busy?<><span className="button-spinner"/>{language==='te'?'ప్రవేశిస్తోంది…':'Signing in…'}</>:<>{t.signIn}<Icon name="arrow" size={17}/></>}</button><p className="auth-switch">{language==='te'?'ఇంకా VetAssist ఖాతా లేదా?':'New to VetAssist?'} <Link to="/register">{language==='te'?'రైతు ఖాతా సృష్టించండి':'Create farmer account'}</Link></p><p className="auth-vet-link">{language==='te'?'పశువైద్యుల కోసం':'For veterinarians'} · <Link to="/register/veterinarian">{language==='te'?'నమోదు చేయండి':'Register as veterinarian'}</Link></p></form>
    </div>
  </section>;
}
