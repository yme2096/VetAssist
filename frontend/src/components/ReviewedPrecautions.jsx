export default function ReviewedPrecautions({items,language}){
 const te=language==='te';
 if(!Array.isArray(items)||!items.length)return null;
 return <section className="reviewed-precautions">
  <h2>{te?'ఆమోదించిన అత్యవసర జాగ్రత్తలు':'Approved emergency precautions'}</h2>
  <p>{te?'ఇవి ప్రథమ చికిత్స జాగ్రత్తలు మాత్రమే. నిర్ధారణ లేదా చికిత్స కోసం పశువైద్యుడిని సంప్రదించండి.':'These are first-aid precautions, not a diagnosis or treatment. Contact a veterinarian immediately.'}</p>
  {items.map(p=><article key={p.id}><h3>{p.title}</h3><p>{p.instructions}</p>
   <p><strong>{te?'ఎప్పుడు పాటించకూడదు':'Contraindications'}</strong> {p.contraindications}</p>
   <p><strong>{te?'పరిమితులు':'Restrictions'}</strong> {p.restrictions}</p>
   <small>{te?'వెర్షన్':'Version'} {p.version} · {te?'సమీక్ష తేదీ':'Reviewed'} {new Date(p.reviewedAt).toLocaleDateString(te?'te-IN':'en-IN')}</small>
   <ul>{p.sources.map(url=><li key={url}><a href={url} target="_blank" rel="noreferrer">{url}</a></li>)}</ul>
  </article>)}
 </section>;
}