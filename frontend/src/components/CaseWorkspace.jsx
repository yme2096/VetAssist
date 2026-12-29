import {useState} from 'react';
import {Link} from 'react-router-dom';
import Icon from './Icon';
import {careLabel} from '../i18n/careLabels';

export function CaseHeader({language,animal,risk,emergency=false}){
  const te=language==='te';
  return <header className="case-page-heading">
    <div><h1>{te?'ఆరోగ్య సంభాషణ':'Health conversation'}</h1>{animal&&<p><Icon name="animal" size={17}/>{animal}</p>}</div>
    {!emergency&&<span className="case-risk"><Icon name="shield" size={16}/>{te?careLabel(risk||'REVIEW',language):({LOW:'Low risk',MODERATE:'Moderate risk',HIGH:'High risk',REVIEW:'Needs review'}[risk]||'Needs review')}</span>}
    <Link className="case-new-link" to="/"><Icon name="chat" size={17}/>{te?'కొత్త చాట్':'New chat'}</Link>
  </header>;
}
export function CaseDetails({title,children,open=false}){
  const [expanded,setExpanded]=useState(open);
  return <details className="case-details" open={expanded} onToggle={e=>setExpanded(e.currentTarget.open)}><summary>{title}</summary><div className="case-details-content">{children}</div></details>;
}
export function CaseQuestions({questions,language}){
  if(!questions?.length)return null;
  const te=language==='te';
  return <div className="case-questions"><h3>{te?'ఈ వివరాలు సహాయపడతాయి':'Helpful details to share'}</h3><ul>{questions.map((q,i)=><li key={i}>{q}</li>)}</ul></div>;
}
