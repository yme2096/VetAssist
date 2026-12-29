import React from 'react';

export default function ObservationStatus({result, language}) {
  const te=language==='te', mode=result?.serviceMode;
  const messages={
    GROQ_CONTEXT:te?'Groq పరిశీలనల ఆధారంగా సమాధానాన్ని రూపొందించడంలో సహాయపడింది. ఇది నిర్ధారణ కాదు.':'Groq selected relevant information and questions for this response. This is not a diagnosis.',
    OPENAI_CONTEXT:te?'AI పరిశీలనల ఆధారంగా సమాధానాన్ని రూపొందించింది.':'AI composed a response from reported observations.',
    OLLAMA_CONTEXT:te?'AI పరిశీలనల ఆధారంగా సమాధానాన్ని రూపొందించింది.':'AI composed a response from reported observations.',
    CONTEXT_RULES:te?'స్థానిక పరిశీలనల ఆధారంగా స్పందన.':'Response based on the reported observations.',
    GROQ_OBSERVATIONS:te?'Groq గమనించిన వివరాలకు సంబంధించిన ప్రశ్నలను ఎంచుకుంది. ఇది నిర్ధారణ లేదా చికిత్స కాదు.':'Groq selected clarification questions from a fixed list. This is not a diagnosis or treatment.',
    OPENAI_OBSERVATIONS:te?'AI స్థిరమైన జాబితా నుంచి ప్రశ్నలను ఎంచుకుంది.':'AI selected clarification questions from a fixed list.',
    OLLAMA_OBSERVATIONS:te?'AI స్థిరమైన జాబితా నుంచి ప్రశ్నలను ఎంచుకుంది.':'AI selected clarification questions from a fixed list.',
    AI_CONSENT_REQUIRED:te?'AI ప్రశ్నల కోసం దిగువన అనుమతి ఇవ్వండి.':'You can enable Groq-assisted explanations with your next observation.',
    AI_NOT_CONFIGURED:te?'AI సేవ కాన్ఫిగర్ కాలేదు. మీ వివరాలు, సాధారణ ప్రశ్నలు అందుబాటులో ఉన్నాయి.':'AI is not configured. Your observations and standard questions are still available.',
    AI_PROVIDER_UNAVAILABLE:te?'AI సేవ ప్రస్తుతం అందుబాటులో లేదు. సాధారణ ప్రశ్నలు చూపుతున్నాం.':'Groq is unavailable. Local educational information and questions are shown instead.',
    RAG_SOURCES_UNAVAILABLE:te?'ఈ లక్షణాలకు సమీక్షించిన వనరులు లేవు.':'No reviewed clinical sources matched these observations.'
  };
  if(!messages[mode])return null;
  return <p className="notice" role="status">{messages[mode]}{result?.reviewedSourcesAvailable===false&&['GROQ_OBSERVATIONS','OPENAI_OBSERVATIONS','OLLAMA_OBSERVATIONS'].includes(mode)&&(te?' సమీక్షించిన వైద్య వనరులు లేవు.':' No reviewed clinical sources matched.')}</p>;
}