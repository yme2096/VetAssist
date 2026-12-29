import {useState} from 'react';

/** Optional provider call only after a separate, explicit consent action. */
export default function EmergencyClarifications({language,request}){
 const te=language==='te';
 const [state,setState]=useState(null),[busy,setBusy]=useState(false);
 const ask=async()=>{
  setBusy(true);setState(null);
  try{const response=await request();setState(response.data)}
  catch{setState({serviceMode:'AI_PROVIDER_UNAVAILABLE'})}
  finally{setBusy(false)}
 };
 const live=['GROQ_OBSERVATIONS','OPENAI_OBSERVATIONS','OLLAMA_OBSERVATIONS'].includes(state?.serviceMode);
 return <section className="notice emergency-clarifications">
  <h2>{te?'ఐచ్ఛిక స్పష్టీకరణ ప్రశ్నలు':'Optional clarification questions'}</h2>
  <p>{te?'పశువైద్య సహాయం కోసం వేచి ఉండవద్దు. ప్రశ్నలను ఎంచుకోవడానికి ఈ కేసు వివరాలను AI సేవకు పంపేందుకు బటన్ నొక్కండి.':'Do not wait for this to contact a veterinarian. Selecting the button shares this case and relevant history with the configured AI provider to select questions.'}</p>
  <button type="button" className="button secondary" disabled={busy} onClick={ask}>{busy?(te?'ప్రశ్నలు సిద్ధమవుతున్నాయి…':'Selecting questions…'):(te?'అంగీకరించి ప్రశ్నలు అడగండి':'Consent and get clarification questions')}</button>
  {state&&<div role="status">{live&&state.questions?.length?<><strong>{te?'AI ఎంచుకున్న ప్రశ్నలు':'AI-selected questions'}</strong><ul>{state.questions.map(q=><li key={q}>{q}</li>)}</ul></>
   :<p>{state.serviceMode==='NO_UNANSWERED_QUESTIONS'?(te?'మరిన్ని ప్రశ్నలు లేవు.':'No additional unanswered questions were selected.')
   :state.serviceMode==='AI_RATE_LIMITED'?(te?'దయచేసి కొద్దిసేపటి తర్వాత ప్రయత్నించండి.':'Please wait before requesting more questions.')
   :(te?'AI ప్రశ్నలు ప్రస్తుతం అందుబాటులో లేవు. అత్యవసర సహాయం కోసం వేచి ఉండవద్దు.':'AI questions are currently unavailable. Do not delay urgent veterinary contact.')}</p>}</div>}
 </section>;
}
