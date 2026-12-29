// @vitest-environment jsdom
import {cleanup,render,screen,fireEvent,waitFor} from '@testing-library/react';
import {afterEach,describe,it,expect,vi} from 'vitest';
import EmergencyClarifications from './EmergencyClarifications';
import ReviewedPrecautions from './ReviewedPrecautions';

afterEach(cleanup);
describe('emergency contextual guidance',()=>{
 it('does not send data until consent and identifies live question selection',async()=>{
  const request=vi.fn().mockResolvedValue({data:{serviceMode:'GROQ_OBSERVATIONS',questions:['When did you first notice this?']}});
  render(<EmergencyClarifications language="en" request={request}/>);
  expect(request).not.toHaveBeenCalled();
  fireEvent.click(screen.getByRole('button',{name:/consent/i}));
  await screen.findByText('When did you first notice this?');
  expect(request).toHaveBeenCalledTimes(1);
 });
 it('shows unavailable state without inventing questions',async()=>{
  render(<EmergencyClarifications language="te" request={()=>Promise.reject(new Error('offline'))}/>);
  fireEvent.click(screen.getByRole('button'));
  await waitFor(()=>expect(screen.getByRole('status').textContent).toContain('అందుబాటులో లేవు'));
 });
 it('prioritizes published categories for the current question',()=>{
  const item=(id,category)=>({id,category,instructions:'Synthetic fixture '+id,contraindications:'Fixture',restrictions:'Fixture',sources:['https://example.test'],version:1,reviewedAt:'2026-01-01'});
  render(<ReviewedPrecautions language="en" focus={['WHEN_NO_VET','CONTACT_TRANSPORT']} items={[item(1,'IMMEDIATE'),item(2,'WHEN_NO_VET')]}/>);
  expect(screen.getAllByRole('heading',{level:3})[0].textContent).toBe('When a veterinarian is unavailable');
 });
});
