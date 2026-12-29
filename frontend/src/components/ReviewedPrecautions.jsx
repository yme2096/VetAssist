const sections=[
 ['IMMEDIATE','What to do immediately','వెంటనే ఏమి చేయాలి'],
 ['AVOID','What not to do','ఏమి చేయకూడదు'],
 ['OBSERVE','What to observe','ఏమి గమనించాలి'],
 ['WHEN_NO_VET','When a veterinarian is unavailable','పశువైద్యుడు అందుబాటులో లేనప్పుడు'],
 ['CONTACT_TRANSPORT','Contact and transport','సంప్రదింపు మరియు రవాణా']
];
export default function ReviewedPrecautions({items,language,focus=[]}){
 const te=language==='te';
 if(!Array.isArray(items)||!items.length)return null;
 const category=p=>sections.some(([key])=>key===p.category)?p.category:'IMMEDIATE';
 return <section id="published-emergency-guidance" className="reviewed-precautions">
  <h2>{te?'ఆమోదించిన ప్రథమ సహాయ జాగ్రత్తలు':'Approved first-aid precautions'}</h2>
  <p>{te?'ఇవి నిర్ధారణ లేదా చికిత్స కాదు. వెంటనే పశువైద్యుడిని సంప్రదించండి.':'These are first-aid precautions, not a diagnosis or treatment. Contact a veterinarian immediately.'}</p>
  {[...sections].sort(([a],[b])=>{const rank=k=>focus.includes(k)?focus.indexOf(k):focus.length;return rank(a)-rank(b)}).map(([key,en,teLabel])=>{
   const group=items.filter(p=>category(p)===key);
   return group.length>0&&<section key={key}><h3>{te?teLabel:en}</h3>{group.map(p=><article key={p.id}>
    <p>{p.instructions}</p><p><strong>{te?'ఎప్పుడు పాటించకూడదు':'Contraindications'}</strong> {p.contraindications}</p>
    <p><strong>{te?'పరిమితులు':'Restrictions'}</strong> {p.restrictions}</p>
    <small>{te?'వెర్షన్':'Version'} {p.version} · {te?'సమీక్ష తేదీ':'Reviewed'} {new Date(p.reviewedAt).toLocaleDateString(te?'te-IN':'en-IN')}</small>
    <ul>{p.sources.map(url=><li key={url}><a href={url} target="_blank" rel="noreferrer">{url}</a></li>)}</ul>
   </article>)}</section>
  })}
 </section>;
}
