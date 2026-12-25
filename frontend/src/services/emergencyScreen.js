import spec from './emergency-rules.json';

// Keep the shared rules synchronized with the server using scripts/sync-emergency-rules.mjs.
const word=c=>/[a-z0-9]/.test(c);
const escape=s=>Array.from(s,c=>'\\^$.*+?()[]{}|'.includes(c)?'\\'+c:c).join('');
const rules=spec.rules.map(r=>({...r,compiled:[
  ...r.terms.map(raw=>{
    const t=raw.toLowerCase();
    return new RegExp((word(t[0])?'(?<![a-z0-9])':'')+escape(t)+(word(t.at(-1))?'(?![a-z0-9])':''),'gu');
  }),
  ...r.patterns.map(p=>new RegExp(p,'gu'))
]}));
const before=new RegExp(spec.negationBefore,'u'),after=new RegExp(spec.negationAfter,'u');
const historic=new RegExp(spec.historicBefore,'u'),resolved=new RegExp(spec.resolvedAfter,'u'),past=new RegExp(spec.pastTime,'u');
const normalize=s=>String(s||'').toLowerCase().replace(/\b(?:takign|takng|taikng)\b/g,'taking').replace(/\b(?:breathign|breathng|breating|brething|breathin|breathign)\b/g,'breathing').replace(/’/g,"'").replace(/[\r\n]/g,';').replace(/\s+/g,' ');
function matches(rule,text){
  for(const clause of text.split(/(?<=[.!?;,])|\b(?:but|however)\b/u)){
    for(const pattern of rule.compiled){
      pattern.lastIndex=0;
      for(const m of clause.matchAll(pattern)){
        const prefix=clause.slice(0,m.index),suffix=clause.slice(m.index+m[0].length);
        if(before.test(prefix)||after.test(suffix))continue;
        const isPast=historic.test(prefix+m[0])&&!["since","still","now","currently"].some(x=>clause.includes(x));
        const rest=text.slice(text.indexOf(clause)+clause.length);
        if(isPast&&(past.test(clause)||resolved.test(rest)))continue;
        return true;
      }
    }
  }
  return false;
}
export function emergencyObservations(form,language='en'){
  const observed=normalize([...(form.symptoms||[]),form.description||''].join(';'));
  return rules.filter(r=>(r.key==='BREATHING'&&form.breathingNormal===false)||
    (r.key==='STANDING'&&form.standingNormally===false)||matches(r,observed))
    .map(r=>({key:r.key,label:language==='te'?r.te:r.en}));
}