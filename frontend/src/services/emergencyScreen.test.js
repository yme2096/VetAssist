import {expect,it} from 'vitest';
import {emergencyObservations} from './emergencyScreen';

it('detects urgent free text before network requests in both languages',()=>{
 for(const [description,language] of [
   ['Swollen left flank and struggling to breathe','en'],
   ["The belly is swollen and she can’t   breathe",'en'],
   ['ఆవు పొట్ట బాగా ఉబ్బింది. శ్వాస తీసుకోవడంలో ఇబ్బంది ఉంది','te'],
   ['గేదె కడుపు ఉబ్బింది. ఊపిరి ఆడటం లేదు','te']
 ]){
   const matches=emergencyObservations({description},language);
   expect(matches.map(x=>x.key)).toEqual(['BREATHING','BLOAT']);
   if(language==='te')expect(matches.every(x=>/[ఀ-౿]/.test(x.label))).toBe(true);
 }
 expect(emergencyObservations({description:'Swollen left leg'})).toEqual([]);
});
