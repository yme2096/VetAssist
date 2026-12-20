import {Link} from 'react-router-dom';

export default function GuestGate({te,path,draft}){
  const remember=()=>{
    // Keep a blocked submission in this tab only while the farmer signs in.
    sessionStorage.setItem('vetassist.pending'+path,JSON.stringify({draft,until:Date.now()+15*60*1000}));
  };
  const query='?returnTo='+encodeURIComponent(path);
  return <aside className="notice guest-gate" role="status">
    <strong>{te?'మరో సాధారణ తనిఖీ కోసం ఖాతాలో ప్రవేశించండి':'Sign in for another routine check'}</strong>
    <p>{te?'అత్యవసర సహాయానికి ఖాతా అవసరం లేదు. కొత్త ప్రమాద సూచనలను వెంటనే నమోదు చేయవచ్చు.':'You can still report urgent signs and get emergency help without signing in.'}</p>
    <div className="actions"><Link to={'/login'+query} onClick={remember}>{te?'ప్రవేశించండి':'Sign in'}</Link><Link to={'/register'+query} onClick={remember}>{te?'ఖాతా సృష్టించండి':'Create account'}</Link></div>
  </aside>;
}
export function takePending(path){
  const key='vetassist.pending'+path;
  try {
    const value=JSON.parse(sessionStorage.getItem(key));
    sessionStorage.removeItem(key);
    return value?.until>Date.now()?value.draft:null;
  }catch{return null}
}

export function StartupNotice({te,cancel}){
  return <div role="status" className="notice"><p>{te?'సేవ ప్రారంభమవుతోంది. మీ వివరాలు ఇంకా పంపలేదు. అత్యవసరమైతే ఇప్పుడే పశువైద్యుడికి కాల్ చేయండి.':'The service is starting. Your report has not been sent yet. For urgent signs, call a veterinarian now.'}</p>
    <button type="button" onClick={cancel} className="button secondary">{te?'ఆపండి':'Cancel'}</button></div>
}
