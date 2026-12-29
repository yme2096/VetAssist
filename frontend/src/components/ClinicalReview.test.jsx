// @vitest-environment jsdom
import {afterEach,describe,expect,it,vi} from 'vitest';
import {cleanup,fireEvent,render,screen,waitFor,within} from '@testing-library/react';
import ClinicalReview from './ClinicalReview';
import {clinicalApi} from '../services/api';
vi.mock('../services/api',()=>({clinicalApi:{list:vi.fn(),submit:vi.fn(),correct:vi.fn(),review:vi.fn(),reviewRecommendation:vi.fn(),publish:vi.fn(),withdraw:vi.fn()}}));
const key='00000000-0000-0000-0000-000000000001';
const item={key,title:'Synthetic item',instructionsEn:'Test wording',instructionsTe:'పరీక్ష',
 contraindicationsEn:'Test limit',contraindicationsTe:'పరీక్ష పరిమితి',restrictionsEn:'Test restriction',
 restrictionsTe:'పరీక్ష నియమం',sources:['https://example.test/reference']};
const row={id:1,title:'Synthetic draft',version:1,recordType:'PROTOCOL',species:'Cow',status:'PENDING',
 content:{recommendations:[item]},recommendationReviews:[]};
afterEach(()=>{cleanup();vi.clearAllMocks()});
describe('professional review',()=>{
 it('records separate language decisions on exact wording',async()=>{
  clinicalApi.list.mockResolvedValue({data:[row]});clinicalApi.reviewRecommendation.mockResolvedValue({});
  render(<ClinicalReview reviewer/>);
  const en=await screen.findByRole('group',{name:'English decision'});
  const te=screen.getByRole('group',{name:'Telugu decision'});
  expect(within(en).getByRole('button',{name:'Approve exact wording'}).disabled).toBe(true);
  fireEvent.change(within(te).getByLabelText('Review note'),{target:{value:'Synthetic translation check'}});
  fireEvent.click(within(te).getByRole('button',{name:'Approve exact wording'}));
  await waitFor(()=>expect(clinicalApi.reviewRecommendation).toHaveBeenCalledWith(1,key,'te',true,'Synthetic translation check'));
  expect(within(en).getByRole('button',{name:'Approve exact wording'}).disabled).toBe(true);
 });
 it('requires explicit confirmation for publication',async()=>{
  clinicalApi.list.mockResolvedValue({data:[{...row,recommendationReviews:[
    {key,language:'en',decision:'APPROVED',reviewedAt:'2026-01-01'},
    {key,language:'te',decision:'APPROVED',reviewedAt:'2026-01-01'}]}]});clinicalApi.publish.mockResolvedValue({});
  render(<ClinicalReview reviewer/>);
  const group=await screen.findByRole('group',{name:'Publish approved recommendations'});
  fireEvent.change(within(group).getByLabelText('Publication note'),{target:{value:'Synthetic publication'}});
  expect(within(group).getByRole('button',{name:'Publish approved wording'}).disabled).toBe(true);
  fireEvent.click(within(group).getByRole('checkbox'));
  fireEvent.click(within(group).getByRole('button',{name:'Publish approved wording'}));
  await waitFor(()=>expect(clinicalApi.publish).toHaveBeenCalledWith(1,'Synthetic publication',true));
 });
});
