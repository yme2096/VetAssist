import {expect,it} from 'vitest';
import {emergencyObservations} from './emergencyScreen';
import cases from './emergency-screen-cases.json';

it.each(cases)('screens shared description: $text',({text,keys})=>{
  for(const language of ['en','te']){
    expect(emergencyObservations({description:text},language).map(x=>x.key)).toEqual(keys);
  }
});
it('respects structured breathing and standing flags',()=>{
  expect(emergencyObservations({breathingNormal:false,standingNormally:false}).map(x=>x.key)).toEqual(['BREATHING','STANDING']);
  expect(emergencyObservations({description:'Swollen left leg'})).toEqual([]);
});