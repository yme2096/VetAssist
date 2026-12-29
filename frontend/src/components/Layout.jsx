import {useEffect,useState} from 'react';
import {Link,NavLink,useLocation} from 'react-router-dom';
import {useLanguage} from '../context/LanguageContext';
import {useAuth} from '../context/AuthContext';
import Icon from './Icon';

const links = {
  FARMER: [['/','chat','chat'],['/assessment','healthCheck','heartPulse'],['/dashboard','dashboard','farm'],['/animals','animals','animal'],['/vets','nearby','pin'],['/consultations','consultations','chat'],['/farm','farm','farm'],['/preventive','preventive','calendar']],
  VETERINARIAN: [['/veterinarian-pending','accountStatus','shield'],['/vet/profile','clinicProfile','user'],['/consultations','consultations','chat']],
  ADMIN: [['/admin','adminPortal','shield'],['/admin/knowledge','knowledgeSources','records'],['/admin/management','management','user']],
};

export default function Layout({children}) {
  const {language,setLanguage,t}=useLanguage(),te=language==='te';
  const {user,logout}=useAuth();
  const location=useLocation();
  const guestReturn=/^\/guest-cases\/[0-9a-f-]+$/i.test(location.pathname)?'?returnTo='+encodeURIComponent(location.pathname):'';
  const [menuOpen,setMenuOpen]=useState(false);
  useEffect(()=>setMenuOpen(false),[location.pathname]);
  useEffect(()=>{if(!menuOpen)return;const close=e=>{if(e.key==='Escape')setMenuOpen(false)};window.addEventListener('keydown',close);return()=>window.removeEventListener('keydown',close)},[menuOpen]);
  const demoOnly=import.meta.env.VITE_DEMO_MODE==='true';
  const roleLinks=user?links[user.role]||[]:[['/','chat','chat'],['/assessment','healthCheck','heartPulse'],['/vets','nearby','pin'],['/login?returnTo=%2Fanimals','manageAnimals','animal']];
  const navLink=(path,key,icon)=><NavLink key={path} end className={({isActive})=>`nav-link${isActive&&(!path.includes('?'))?' active':''}`} to={path} onClick={()=>setMenuOpen(false)}><Icon name={icon} size={19}/><span>{key==='chat'?(te?'ఆరోగ్య చాట్':'Health chat'):t[key]||key}</span></NavLink>;
  return <div className="vet-app">
    <header className="site-header">
      <div className="header-inner">
        <Link className="brand" to="/" aria-label="VetAssist home"><span className="brand-mark"><Icon name="animal" size={24}/></span><span>VetAssist</span></Link>
        <label className="language-select"><span className="sr-only">{t.language}</span><select aria-label={t.language} value={language} onChange={e=>setLanguage(e.target.value)}><option value="en">English</option><option value="te">తెలుగు</option></select></label>
        <button className="menu-toggle" type="button" aria-label={menuOpen?'Close navigation':'Open navigation'} aria-expanded={menuOpen} aria-controls="vetassist-nav" onClick={()=>setMenuOpen(v=>!v)}><Icon name={menuOpen?'close':'menu'}/></button>
      </div>
      <div id="vetassist-nav" className={`header-content${menuOpen?' open':''}`}>
        <nav aria-label="Main navigation">
          <div className="nav-primary">{roleLinks.map(([path,key,icon])=>navLink(path,key,icon))}</div>
          {!user&&<div className="nav-account"><Link className="nav-link" to={'/login'+guestReturn} onClick={()=>setMenuOpen(false)}><Icon name="user" size={19}/>{t.signIn}</Link><Link className="button primary" to={'/register'+guestReturn} onClick={()=>setMenuOpen(false)}>{t.createAccount}</Link></div>}
        </nav>
        {user&&<div className="header-tools">
          <span className="account-chip"><span className="account-avatar"><Icon name="user" size={16}/></span><span>{user.fullName||user.email}</span></span>
          <button className="nav-signout" onClick={()=>{setMenuOpen(false);logout()}}>{t.signOut}</button>
        </div>}
      </div>
    </header>
    <div className="vet-main">
      {demoOnly&&<aside className="demo-banner" role="note"><Icon name="shield" size={17}/><strong>{te?'ప్రదర్శన కోసం మాత్రమే':'Restricted demo'}</strong><span>{te?'సింథటిక్ వివరాలనే ఉపయోగించండి. నిజమైన రైతు, జంతువు, ఆరోగ్య లేదా పశువైద్య పత్రాల సమాచారాన్ని నమోదు చేయవద్దు. ఇది అత్యవసర సేవ లేదా వైద్య సలహా కాదు.':'Use synthetic details only. Do not enter real farmer, animal, health, or veterinarian credential data. This is not an emergency service or clinical advice.'}</span></aside>}
      <main className="app-main"><div className="content-shell">{children}</div></main>
      <footer className="site-footer"><div className="footer-inner"><Icon name="shield" size={16}/><span>{t.footer}</span></div></footer>
    </div>
  </div>;
}
