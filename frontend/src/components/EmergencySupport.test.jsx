// @vitest-environment jsdom
import {describe,it,expect} from 'vitest';
import {render,screen,within} from '@testing-library/react';
import {MemoryRouter} from 'react-router-dom';
import EmergencySupport from './EmergencySupport';
import ReviewedPrecautions from './ReviewedPrecautions';

describe('emergency assistance',()=>{
 it('offers contact coordination without any approved clinical entries',()=>{
  render(<MemoryRouter><EmergencySupport language="en" observations={['Fever was also reported']}/></MemoryRouter>);
  expect(screen.getByText('Fever was also reported')).toBeTruthy();
  expect(screen.getByText(/government veterinary hospital/)).toBeTruthy();
  expect(screen.getByRole('link',{name:/1962/}).getAttribute('href')).toBe('tel:1962');
 });
 it('groups only supplied approved fixture wording by section in Telugu',()=>{
  const base={version:1,reviewedAt:'2026-01-01T00:00:00Z',contraindications:'Test limit',restrictions:'Test restriction',sources:['https://example.test/reference']};
  render(<ReviewedPrecautions language="te" items={[
   {...base,id:'1',category:'OBSERVE',instructions:'పరీక్ష పరిశీలన'},
   {...base,id:'2',category:'AVOID',instructions:'పరీక్ష పరిమితి'}]}/>);
  expect(screen.getByRole('heading',{name:'ఏమి గమనించాలి'})).toBeTruthy();
  expect(screen.getByText('పరీక్ష పరిశీలన')).toBeTruthy();
  expect(screen.getByRole('heading',{name:'ఏమి చేయకూడదు'})).toBeTruthy();
  expect(screen.queryByRole('heading',{name:'వెంటనే ఏమి చేయాలి'})).toBeNull();
 });
});
