import {Link} from 'react-router-dom';
import {useLanguage} from '../context/LanguageContext';
import {useAuth} from '../context/AuthContext';
import '../styles/demo.css';

export default function Layout({children}) {
  const {language,setLanguage,t}=useLanguage();
  const {user,logout}=useAuth();
  const demoOnly=import.meta.env.VITE_DEMO_MODE==='true';
  return <>
    <header>
      <Link className="brand" to="/">🐾 VetAssist <small>AI</small></Link>
      <nav>
        {user?.role==='FARMER'&&<><Link to="/dashboard">{t.dashboard}</Link><Link to="/farm">My farm</Link><Link to="/animals">Animals</Link><Link to="/assessment">{t.healthCheck}</Link><Link to="/consultations">Consultations</Link><Link to="/vets">{t.nearby}</Link></>}
        {user?.role==='VETERINARIAN'&&<><Link to="/veterinarian-pending">Account status</Link><Link to="/vet/profile">Clinic profile</Link><Link to="/consultations">Consultations</Link></>}
        {user?.role==='ADMIN'&&<><Link to="/admin">Admin portal</Link><Link to="/admin/knowledge">Knowledge sources</Link></>}
        {!user&&<><Link to="/vets">{t.nearby}</Link><Link to="/login">Sign in</Link><Link to="/register">Register</Link></>}
        <select aria-label={t.language} value={language} onChange={e=>setLanguage(e.target.value)}><option value="en">English</option><option value="te">తెలుగు</option></select>
        {user&&<button className="text-button" onClick={logout}>Sign out</button>}
      </nav>
    </header>
    {demoOnly&&<aside className="demo-banner" role="note"><strong>{language==='te'?'ప్రదర్శన మాత్రమే — వాస్తవ వివరాలు నమోదు చేయవద్దు.':'Restricted demonstration only.'}</strong> {language==='te'?'సింథటిక్ వివరాలనే ఉపయోగించండి. నిజమైన రైతు, జంతువు, ఆరోగ్య లేదా పశువైద్య పత్రాల సమాచారాన్ని నమోదు చేయవద్దు. ఇది అత్యవసర సేవ లేదా వైద్య సలహా కాదు.':'Use synthetic details only. Do not enter real farmer, animal, health, or veterinarian credential data. This is not an emergency service or clinical advice.'}</aside>}
    <main>{children}</main>
    <footer>VetAssist provides informational guidance and does not replace a qualified veterinarian. See the documented security and service limitations before use.</footer>
  </>;
}
