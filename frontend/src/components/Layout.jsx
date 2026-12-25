import {useState} from 'react';
import {Link,NavLink,useLocation} from 'react-router-dom';
import {useLanguage} from '../context/LanguageContext';
import {useAuth} from '../context/AuthContext';
import Icon from './Icon';

const links = {
  FARMER: [['/dashboard','dashboard'],['/farm','farm'],['/animals','animals'],['/assessment','healthCheck'],['/consultations','consultations'],['/vets','nearby'],['/preventive','preventive']],
  VETERINARIAN: [['/veterinarian-pending','accountStatus'],['/vet/profile','clinicProfile'],['/consultations','consultations']],
  ADMIN: [['/admin','adminPortal'],['/admin/knowledge','knowledgeSources'],['/admin/management','management']],
};

export default function Layout({children}) {
  const {language,setLanguage,t}=useLanguage();
  const {user,logout}=useAuth();
  const location=useLocation();
  const guestReturn=/^\/guest-cases\/[0-9a-f-]+$/i.test(location.pathname)?'?returnTo='+encodeURIComponent(location.pathname):'';
  const [menuOpen,setMenuOpen]=useState(false);
  const demoOnly=import.meta.env.VITE_DEMO_MODE==='true';
  const roleLinks=user?links[user.role]||[]:[];
  const navLink=(path,key)=><NavLink key={path} end={path==='/dashboard'} className={({isActive})=>`nav-link${isActive?' active':''}`} to={path} onClick={()=>setMenuOpen(false)}>{t[key]||key}</NavLink>;
  return <>
    <header className="site-header">
      <div className="header-inner">
        <Link className="brand" to="/" aria-label="VetAssist home"><span className="brand-mark"><Icon name="animal" size={22}/></span><span>VetAssist</span><span className="brand-ai">Care, made clearer</span></Link>
        <button className="menu-toggle" type="button" aria-label={menuOpen?'Close navigation':'Open navigation'} aria-expanded={menuOpen} onClick={()=>setMenuOpen(v=>!v)}><Icon name={menuOpen?'close':'menu'}/></button>
        <div className={`header-content${menuOpen?' open':''}`}>
          <nav aria-label="Main navigation">
            {user?roleLinks.map(([path,key])=>navLink(path,key)):<><NavLink end className={({isActive})=>`nav-link${isActive?' active':''}`} to="/" onClick={()=>setMenuOpen(false)}>{language==='te'?'హోమ్':'Home'}</NavLink><NavLink className={({isActive})=>`nav-link${isActive?' active':''}`} to="/assessment" onClick={()=>setMenuOpen(false)}>{t.healthCheck}</NavLink><NavLink className={({isActive})=>`nav-link${isActive?' active':''}`} to="/vets" onClick={()=>setMenuOpen(false)}>{t.nearby}</NavLink><Link className="nav-link" to="/login?returnTo=%2Fanimals" onClick={()=>setMenuOpen(false)}>{t.manageAnimals}</Link><NavLink className={({isActive})=>`nav-link${isActive?' active':''}`} to={'/login'+guestReturn} onClick={()=>setMenuOpen(false)}>{t.signIn}</NavLink><Link className="button button-small primary" to={'/register'+guestReturn} onClick={()=>setMenuOpen(false)}>{t.createAccount}</Link></>}
          </nav>
          <div className="header-tools">
            {user&&<span className="account-chip"><span className="account-avatar"><Icon name="user" size={16}/></span><span>{user.fullName||user.email}</span></span>}
            <label className="language-select"><span className="sr-only">{t.language}</span><select aria-label={t.language} value={language} onChange={e=>setLanguage(e.target.value)}><option value="en">English</option><option value="te">తెలుగు</option></select></label>
            {user&&<button className="nav-signout" onClick={()=>{setMenuOpen(false);logout()}}>{t.signOut}</button>}
          </div>
        </div>
      </div>
    </header>
    {demoOnly&&<aside className="demo-banner" role="note"><strong>{language==='te'?'ప్రదర్శన కోసం మాత్రమే':'Restricted demo'}</strong><span>{language==='te'?'సింథటిక్ వివరాలనే ఉపయోగించండి. నిజమైన రైతు, జంతువు, ఆరోగ్య లేదా పశువైద్య పత్రాల సమాచారాన్ని నమోదు చేయవద్దు. ఇది అత్యవసర సేవ లేదా వైద్య సలహా కాదు.':'Use synthetic details only. Do not enter real farmer, animal, health, or veterinarian credential data. This is not an emergency service or clinical advice.'}</span></aside>}
    <main className="app-main"><div className="content-shell">{children}</div></main>
    <footer className="site-footer"><div className="footer-inner"><span className="footer-brand"><Icon name="animal" size={18}/> VetAssist</span><span>{t.footer}</span><span className="footer-note">{t.footerEmergency}</span></div></footer>
  </>;
}
