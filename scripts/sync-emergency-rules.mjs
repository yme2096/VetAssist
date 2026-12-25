import {readFileSync,writeFileSync} from 'node:fs';
const root=new URL('../',import.meta.url);
for(const [source,target] of [
 ['backend/src/main/resources/emergency-rules.json','frontend/src/services/emergency-rules.json'],
 ['backend/src/test/resources/emergency-screen-cases.json','frontend/src/services/emergency-screen-cases.json']
]){
 const data=readFileSync(new URL(source,root));
 const dest=new URL(target,root);
 if(process.argv.includes('--check')){
   if(!data.equals(readFileSync(dest)))throw new Error(target+' is out of sync');
 }else writeFileSync(dest,data);
}