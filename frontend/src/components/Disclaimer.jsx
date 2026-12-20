import {useLanguage} from '../context/LanguageContext';

export function Disclaimer(){
  const {language}=useLanguage();
  return <div className="disclaimer">{language==='te'
    ? 'VetAssist సమాచార సహాయం మాత్రమే అందిస్తుంది. ఇది అర్హత కలిగిన పశువైద్యుడికి ప్రత్యామ్నాయం కాదు. లక్షణాలు తీవ్రంగా ఉన్నా, తీవ్రమవుతున్నా, అంటువ్యాధి అనుమానం ఉన్నా లేదా అత్యవసర పరిస్థితిలోనైనా వెంటనే పశువైద్యుడిని సంప్రదించండి.'
    : 'VetAssist provides informational guidance and does not replace a qualified veterinarian. For severe, worsening, contagious, or emergency conditions, contact a veterinarian immediately.'}</div>
}
