// @vitest-environment jsdom
import {afterEach,describe,expect,it,vi} from 'vitest';
import {cleanup,fireEvent,render,screen} from '@testing-library/react';
import {MemoryRouter,Route,Routes} from 'react-router-dom';
import {LanguageProvider} from '../context/LanguageContext';
import GuestHealthCase from './GuestHealthCase';

vi.mock('../context/AuthContext',()=>({useAuth:()=>({user:null})}));
vi.mock('../services/api',()=>({guestApi:{get:vi.fn(),message:vi.fn(),claim:vi.fn(),reviewedPrecautions:vi.fn().mockResolvedValue({data:{precautions:[],sources:[]}})},animalApi:{list:vi.fn()}}));
import {guestApi} from '../services/api';
afterEach(()=>{cleanup();vi.clearAllMocks();sessionStorage.clear();localStorage.removeItem('vetassist-language')});
const mount=()=>render(<LanguageProvider><MemoryRouter initialEntries={['/guest-cases/case-1']}><Routes><Route path="/guest-cases/:id" element={<GuestHealthCase/>}/></Routes></MemoryRouter></LanguageProvider>);

describe('guest health case',()=>{
 it('shows emergency warning before allowing an unauthenticated follow-up',async()=>{
  guestApi.get.mockResolvedValue({data:{id:'case-1',emergency:true,assessment:{animalType:'Cow'},messages:[],result:{serviceMode:'EMERGENCY_RULES',summary:'Contact a veterinarian now.',triggeredObservations:['Severe abdominal swelling or bloat'],immediateActions:['Call now'],thingsToAvoid:['Do not give medicine.'],followUpQuestions:['When did it start?']}}});
  guestApi.message.mockResolvedValue({data:{id:'case-1',emergency:true,assessment:{animalType:'Cow'},messages:[{sender:'FARMER',body:'Still bloated'}],result:{serviceMode:'EMERGENCY_RULES',summary:'The emergency warning remains active.',triggeredObservations:['Severe abdominal swelling or bloat']}}});
  mount();
  expect(await screen.findByRole('alert')).toBeTruthy();
  expect(screen.getByText('Severe abdominal swelling or bloat')).toBeTruthy();
  fireEvent.change(screen.getByLabelText('Add a new observation'),{target:{value:'Still bloated'}});
  fireEvent.click(screen.getByRole('button',{name:'Add observation'}));
  expect((await screen.findAllByText('The emergency warning remains active.')).length).toBeGreaterThan(0);
  expect(guestApi.message).toHaveBeenCalledWith('case-1','Still bloated',expect.stringMatching(/^[0-9a-f-]{36}$/));
 });

 it('offers the guest result in Telugu and preserves a path back through account access',async()=>{
  localStorage.setItem('vetassist-language','te');
  guestApi.get.mockResolvedValue({data:{id:'case-1',emergency:false,assessment:{animalType:'Cow'},messages:[],result:{serviceMode:'DEMO_RULE_BASED',riskLevel:'MODERATE',summary:'మీరు తెలిపిన వివరాలు భద్రపరచబడ్డాయి.',followUpQuestions:[]}}});
  mount();
  expect(await screen.findByText('మీరు తెలిపిన వివరాలు భద్రపరచబడ్డాయి.')).toBeTruthy();
  expect(screen.getByRole('link',{name:'ఖాతా సృష్టించండి'}).getAttribute('href')).toContain('returnTo=');
  expect(screen.getByText(/24 గంటల తర్వాత/)).toBeTruthy();
 });
});

it('keeps a routine draft when a guest signs in, while checking for emergencies first',async()=>{
  guestApi.get.mockResolvedValue({data:{id:'case-1',emergency:false,assessment:{animalType:'Cow'},messages:[],result:{summary:'Saved'}}});
  guestApi.message.mockResolvedValue({data:{registrationRequired:true}});
  mount();
  const input=await screen.findByLabelText('Add an observation');
  fireEvent.change(input,{target:{value:'Still eating less'}});
  fireEvent.click(screen.getByRole('button',{name:'Add observation'}));
  expect(await screen.findByText(/Sign in below to continue routine assistance/)).toBeTruthy();
  fireEvent.click(screen.getByRole('link',{name:'Sign in'}));
  expect(JSON.parse(sessionStorage.getItem('vetassist.case-pending.case-1')).message).toBe('Still eating less');
});
it('allows the reported emergency typo through without a login gate',async()=>{
  guestApi.get.mockResolvedValue({data:{id:'case-1',emergency:false,assessment:{animalType:'Cow'},messages:[],result:{summary:'Saved'}}});
  guestApi.message.mockResolvedValue({data:{id:'case-1',emergency:true,assessment:{animalType:'Cow'},messages:[],result:{summary:'Contact a veterinarian now'}}});
  mount();
  const input=await screen.findByLabelText('Add an observation');
  fireEvent.change(input,{target:{value:'my cow is not takign breathing'}});
  expect(screen.getByRole('alert').textContent).toContain('Contact a veterinarian now');
  fireEvent.click(screen.getByRole('button',{name:'Add observation'}));
  expect(await screen.findByText('Contact a veterinarian now')).toBeTruthy();
  expect(guestApi.message).toHaveBeenCalledTimes(1);
});

it('shows an answered guest question even when routine observations still require sign-in',async()=>{
  guestApi.get.mockResolvedValue({data:{id:'case-1',emergency:false,assessment:{animalType:'Cow'},messages:[{sender:'FARMER',body:'Not eating'}],result:{summary:'Initial response'}}});
  guestApi.message.mockResolvedValue({data:{id:'case-1',emergency:false,registrationRequired:true,assessment:{animalType:'Cow'},
    messages:[{sender:'FARMER',body:'Not eating'},{sender:'ASSISTANT',body:'Initial response'},
      {sender:'FARMER',body:'What should I do?'},{sender:'ASSISTANT',body:'Call the veterinarian promptly.'}],
    result:{summary:'Call the veterinarian promptly.'}}});
  mount();
  fireEvent.change(await screen.findByLabelText('Add an observation'),{target:{value:'What should I do?'}});
  fireEvent.click(screen.getByRole('button',{name:'Add observation'}));
  expect(await screen.findByText('Call the veterinarian promptly.')).toBeTruthy();
  expect(screen.queryByText(/Sign in below to continue routine assistance/)).toBeNull();
});

it('offers a retry after a conversation connection failure',async()=>{
  guestApi.get.mockRejectedValueOnce(new Error('offline')).mockResolvedValueOnce({data:{id:'case-1',emergency:false,assessment:{animalType:'Cow'},messages:[],result:{summary:'Recovered conversation'}}});
  mount();
  expect(await screen.findByText(/Could not connect to your conversation/)).toBeTruthy();
  fireEvent.click(screen.getByRole('button',{name:'Retry loading'}));
  expect(await screen.findByText('Recovered conversation')).toBeTruthy();
});
