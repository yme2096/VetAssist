const PREFIX='vetassist.submission.';
function randomGuest(){
  const bytes=crypto.getRandomValues(new Uint8Array(32));
  return btoa(String.fromCharCode(...bytes)).replaceAll('+','-').replaceAll('/','_').replace(/=+$/,'');
}
export async function submissionKey(scope,payload,guest=false){
  const digest=await crypto.subtle.digest('SHA-256',new TextEncoder().encode(JSON.stringify(payload)));
  const fingerprint=[...new Uint8Array(digest)].map(x=>x.toString(16).padStart(2,'0')).join('');
  const storageKey=PREFIX+scope;
  let prior;
  try{prior=JSON.parse(sessionStorage.getItem(storageKey)||'null')}catch{}
  if(prior?.fingerprint===fingerprint&&prior.until>Date.now())return prior.key;
  const key=guest?randomGuest():crypto.randomUUID();
  try{sessionStorage.setItem(storageKey,JSON.stringify({fingerprint,key,until:Date.now()+15*60*1000}))}catch{}
  return key;
}
export function finishSubmission(scope){try{sessionStorage.removeItem(PREFIX+scope)}catch{}}
