import {Link} from 'react-router-dom';

/** Practical contact coordination, separate from reviewed clinical instructions. */
export default function EmergencySupport({language,observations=[],triggerKeys=[],showContactLinks=true}){
 const te=language==='te';
 return <>
  {observations.length>0&&<div className="notice"><h3>{te?'మీరు తెలిపిన అదనపు వివరాలు':'Additional reported observations'}</h3>
   <ul>{observations.map((x,i)=><li key={i}>{x}</li>)}</ul></div>}
  <section className="notice emergency-coordination">
   <h2>{te?'అత్యవసర సహాయం ఏర్పాటు చేయండి':'Arrange urgent help'}</h2>
   <p>{te?'దగ్గరలో వైద్యుడు లేకపోతే ప్రభుత్వ పశువైద్యశాలకు లేదా మరో నమోదిత పశువైద్యుడికి ఫోన్ చేసి అత్యవసర ఫోన్ సూచనలు, రిఫరల్ అడగండి. ఈ చాట్ కోసం వేచి ఉండవద్దు.':'If no vet is nearby, call a government veterinary hospital or another registered vet for urgent phone guidance and a referral.'}</p>
   <p><strong>{te?'భద్రతా పరిమితులు':'Safety limits'}</strong> {te
     ?'పశువైద్యుడి ప్రత్యక్ష సూచన లేకుండా మందులు ఇవ్వవద్దు లేదా శరీరంలోకి పరికరాలు పెట్టే ప్రయత్నం చేయవద్దు.'
     :'Do not give medicines or attempt invasive procedures without direct veterinary guidance.'}</p>
   <details className="care-disclosure"><summary>{te?'ఫోన్ మరియు రవాణా వివరాలు':'Phone and transport details'}</summary>
   <p>{te?'ఎక్కడ చూపించాలో, తగిన పశువుల రవాణా ఎలా ఏర్పాటు చేయాలో వైద్యుడిని అడగండి. జంతువు నిలబడగలదా, శ్వాస ఎలా ఉందో చెప్పండి.':'Ask where to go and how to arrange safe livestock transport. Tell the vet if the animal cannot stand or is struggling to breathe.'}</p>
   {triggerKeys.includes('BLOAT')&&<p>{te
     ?'ఫోన్‌లో వాపు ఎప్పుడు మొదలైంది, పెరుగుతోందా, శ్వాస లేదా నిలబడే తీరులో మార్పు ఉందా చెప్పండి. ఉష్ణోగ్రత ఇప్పటికే కొలిచితే విలువ, యూనిట్, సమయం చెప్పండి. కొలవడానికి కాల్ ఆలస్యం చేయవద్దు.'
     :'For the call, note when swelling began, whether it is increasing, and any change in breathing or standing. Share any temperature already measured with its unit and time. Do not delay the call to collect it.'}</p>}
   </details>
   {showContactLinks&&<div className="actions"><a className="button secondary" href="tel:1962">{te?'ఆంధ్రప్రదేశ్‌లో 1962కు కాల్ చేయండి':'Call 1962 in Andhra Pradesh'}</a>
    <Link className="button secondary" to="/vets">{te?'ధృవీకరించిన పశువైద్యులను కనుగొనండి':'Find verified veterinarians'}</Link></div>}
   <small>{te?'ఇవి సంప్రదింపు ఏర్పాటు కోసం సూచనలు మాత్రమే. నిర్ధారణ లేదా చికిత్స కాదు.':'Contact coordination only. This is not a diagnosis or treatment plan.'}</small>
  </section>
 </>;
}
