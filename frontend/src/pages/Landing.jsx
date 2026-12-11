import {Link} from 'react-router-dom';
import {Disclaimer} from '../components/Disclaimer';
import {useLanguage} from '../context/LanguageContext';
import Icon from '../components/Icon';

export default function Landing(){
  const {t}=useLanguage();
  return <div className="landing-page">
    <section className="hero hero-premium">
      <div className="hero-copy">
        <p className="eyebrow"><span className="eyebrow-dot"/>{t.landingEyebrow}</p>
        <h1>{t.landingTitle}</h1>
        <p className="hero-description">{t.landingDescription}</p>
        <div className="actions hero-actions">
          <Link className="button primary" to="/assessment"><Icon name="heartPulse"/>{t.start}<Icon name="arrow" size={18}/></Link>
          <Link className="button secondary" to="/vets"><Icon name="pin"/>{t.nearby}</Link>
        </div>
        <p className="hero-trust"><Icon name="shield" size={17}/>{t.safetyFirst||'Emergency screening stays independent of optional AI.'}</p>
      </div>
      <div className="hero-panel" aria-label="A simple three-step care process">
        <div className="hero-panel-top"><span className="panel-kicker">VETASSIST</span><span className="status-pill"><span/> {t.informationSupport||'Practical support'}</span></div>
        <div className="hero-illustration"><div className="illustration-sun"/><div className="illustration-hill hill-back"/><div className="illustration-hill hill-front"/><div className="illustration-animal"><Icon name="animal" size={96}/></div></div>
        <div className="hero-panel-caption"><span className="caption-icon"><Icon name="heartPulse" size={20}/></span><div><strong>{t.careStartsWithObservation||'Care starts with observation'}</strong><small>{t.noteSigns||'Notice signs. Share details. Contact a veterinarian.'}</small></div><Icon name="arrow" size={18}/></div>
      </div>
    </section>

    <section className="emergency emergency-callout" aria-label={t.emergencyTitle}>
      <div className="emergency-symbol"><Icon name="warning" size={22}/></div>
      <div className="emergency-copy"><strong>{t.emergencyTitle}</strong><p>{t.emergencyBody}</p></div>
      <Link className="emergency-link" to="/vets">{t.findHelp}<Icon name="arrow" size={17}/></Link>
    </section>

    <section className="action-section">
      <div className="section-heading"><div><p className="eyebrow">{t.simpleCare||'SIMPLE, SAFER CARE'}</p><h2>{t.primaryActions}</h2></div><p>{t.primaryActionsDescription}</p></div>
      <div className="primary-action-grid">
        <Link className="primary-action-card health-action" to="/assessment"><span className="action-icon"><Icon name="heartPulse" size={24}/></span><span className="action-card-copy"><strong>{t.start}</strong><small>{t.healthCheckHelp||'Share what you notice in a few clear steps.'}</small></span><Icon className="action-arrow" name="arrow" size={20}/></Link>
        <Link className="primary-action-card vet-action" to="/vets"><span className="action-icon"><Icon name="pin" size={24}/></span><span className="action-card-copy"><strong>{t.nearby}</strong><small>{t.findVetHelp||'Search active, verified clinics near you.'}</small></span><Icon className="action-arrow" name="arrow" size={20}/></Link>
        <Link className="primary-action-card animal-action" to="/animals"><span className="action-icon"><Icon name="animal" size={24}/></span><span className="action-card-copy"><strong>{t.manageAnimals}</strong><small>{t.manageAnimalsDescription}</small></span><Icon className="action-arrow" name="arrow" size={20}/></Link>
      </div>
    </section>
    <section className="how-section"><span className="how-icon"><Icon name="records" size={22}/></span><div><p className="eyebrow">{t.simpleProcess||'A SIMPLE PROCESS'}</p><h2>{t.howVetAssistWorks||'Make the next step clearer'}</h2></div><ol><li>{t.howOne||'Choose an animal and describe what changed.'}</li><li>{t.howTwo||'Review safety-first information and warning signs.'}</li><li>{t.howThree||'Contact a veterinarian when care is needed.'}</li></ol></section>
    <Disclaimer/>
  </div>;
}
