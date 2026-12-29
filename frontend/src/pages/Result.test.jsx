// @vitest-environment jsdom
import {afterEach,describe,expect,it,vi} from 'vitest';
import {cleanup,fireEvent,render,screen,waitFor} from '@testing-library/react';
import {MemoryRouter,Route,Routes} from 'react-router-dom';
import Result from './Result';
import {LanguageProvider} from '../context/LanguageContext';

vi.mock('../context/AuthContext',()=>({useAuth:()=>({user:{role:'FARMER'}})}));
vi.mock('../services/api',()=>({
 assessmentApi:{get:vi.fn(),followup:vi.fn(),message:vi.fn(),status:vi.fn(),reviewedPrecautions:vi.fn().mockResolvedValue({data:{precautions:[],sources:[]}}),emergencyExplanation:vi.fn()},
 emergencyApi:{list:vi.fn().mockResolvedValue({data:[]}),escalate:vi.fn()},
 vetApi:{nearby:vi.fn()}
}));
import {assessmentApi,emergencyApi,vetApi} from '../services/api';
afterEach(()=>{cleanup();vi.clearAllMocks();localStorage.removeItem('vetassist-language')});

const mount=(path='/results/12')=>render(<LanguageProvider><MemoryRouter initialEntries={[path]}><Routes><Route path="/results/:id" element={<Result/>}/></Routes></MemoryRouter></LanguageProvider>);

describe('assessment result experience',()=>{
 it('acknowledges a reported death and removes recovery and optional treatment controls',async()=>{
  assessmentApi.get.mockResolvedValue({data:{id:12,emergency:true,riskLevel:'EMERGENCY',result:{serviceMode:'EMERGENCY_RULES',riskLevel:'EMERGENCY',reportedDeath:true,summary:"I'm very sorry. This chat cannot confirm death.",triggerKeys:['DEATH_REPORTED'],triggeredObservations:['Death reported by farmer (not confirmed)'],followUpQuestions:[]}}});
  mount();
  expect(await screen.findByText('Death reported — not confirmed')).toBeTruthy();
  expect(screen.getByText(/This chat cannot confirm death/)).toBeTruthy();
  expect(screen.queryByRole('button',{name:'Recovering'})).toBeNull();
  expect(screen.queryByRole('button',{name:'Request AI explanation'})).toBeNull();
  expect(screen.queryByText('Helpful details to share')).toBeNull();
  expect(assessmentApi.reviewedPrecautions).not.toHaveBeenCalled();
 });
 it('renders the emergency warning and submitted trigger before optional explanation resolves',async()=>{
  let resolveMore;
  assessmentApi.get.mockResolvedValue({data:{id:12,emergency:true,emergencyEventId:3,riskLevel:'EMERGENCY',result:{serviceMode:'EMERGENCY_RULES',riskLevel:'EMERGENCY',summary:'Breathing emergency',triggeredObservations:['Breathing difficulty or abnormal breathing'],immediateActions:['Call now'],possibleConcerns:[],preventivePrecautions:[]}}});
  assessmentApi.emergencyExplanation.mockImplementation(()=>new Promise(resolve=>{resolveMore=resolve}));
  mount();
  expect(await screen.findByRole('alert')).toBeTruthy();
  expect(screen.getByText('Breathing difficulty or abnormal breathing')).toBeTruthy();
  expect(screen.getByRole('button',{name:'Find verified veterinarians near me'})).toBeTruthy();
  expect(assessmentApi.emergencyExplanation).not.toHaveBeenCalled();
  fireEvent.click(screen.getByRole('button',{name:'Request AI explanation'}));
  await waitFor(()=>expect(assessmentApi.emergencyExplanation).toHaveBeenCalledWith('12',true));
  expect(screen.queryByText('Possible concerns to discuss (not diagnoses)')).toBeNull();
  expect(screen.queryByText('Preventive precautions')).toBeNull();
  resolveMore({data:{serviceMode:'AI_NOT_CONFIGURED',riskLevel:'EMERGENCY',preventivePrecautions:[]}});
 });

 it('shows approved precautions independently of an unavailable AI explanation',async()=>{
  assessmentApi.get.mockResolvedValue({data:{id:12,emergency:true,result:{serviceMode:'EMERGENCY_RULES',summary:'Emergency screening'}}});
  assessmentApi.reviewedPrecautions.mockResolvedValueOnce({data:{recommendations:[{id:'synthetic',title:'Precaution',instructions:'Synthetic reviewed precaution',contraindications:'Synthetic contraindication',restrictions:'Synthetic restriction',version:1,reviewedAt:'2026-01-01T00:00:00Z',sources:['https://example.org/reference']}]}});
  assessmentApi.emergencyExplanation.mockRejectedValueOnce(new Error('Provider unavailable'));
  mount();
  expect(await screen.findByText('Synthetic reviewed precaution')).toBeTruthy();
  expect(screen.getByRole('alert')).toBeTruthy();
  fireEvent.click(screen.getByRole('button',{name:'Request AI explanation'}));
  expect(await screen.findByText(/optional AI explanation is unavailable/)).toBeTruthy();
  expect(screen.getByText('Synthetic reviewed precaution')).toBeTruthy();
  expect(screen.getByRole('link',{name:'https://example.org/reference'}).getAttribute('href')).toBe('https://example.org/reference');
 });

 it('shows only actual consented nearby verified-vet API results and phone links',async()=>{
  assessmentApi.get.mockResolvedValue({data:{id:12,emergency:true,emergencyEventId:null,riskLevel:'EMERGENCY',result:{serviceMode:'EMERGENCY_RULES',summary:'అత్యవసర హెచ్చరిక',triggeredObservations:['శ్వాసలో ఇబ్బంది'],immediateActions:['వెంటనే కాల్ చేయండి']}}});
  assessmentApi.emergencyExplanation.mockResolvedValue({data:{serviceMode:'AI_NOT_CONFIGURED'}});
  vetApi.nearby.mockResolvedValue({data:[{name:'Dr Rao',clinicName:'Rural Vet Clinic',address:'Clinic address',phone:'+911234567890',distanceKm:4.2,mapsUrl:'https://maps.google.test',availableForConsultations:true}]});
  const getPosition=vi.fn(callback=>callback({coords:{latitude:17.3,longitude:78.4}}));
  Object.defineProperty(navigator,'geolocation',{configurable:true,value:{getCurrentPosition:getPosition}});
  mount();
  await screen.findByRole('alert');
  screen.getByRole('button',{name:'Find verified veterinarians near me'}).click();
  expect(await screen.findByText('Rural Vet Clinic')).toBeTruthy();
  expect(screen.getByRole('link',{name:'Call +911234567890'}).getAttribute('href')).toBe('tel:+911234567890');
  expect(emergencyApi.list).not.toHaveBeenCalled();
 });

 it('reopens the saved conversation and persists a new observation',async()=>{
  assessmentApi.get.mockResolvedValue({data:{id:42,animalName:'Lakshmi',animalType:'Cow',symptoms:['Cough'],riskLevel:'MODERATE',vetRecommendation:'RECOMMENDED',emergency:false,result:{serviceMode:'DEMO_RULE_BASED',summary:'Your observations were saved.',caseStatus:'ONGOING',conversationMessages:[{sender:'FARMER',body:'Cow — Cough',createdAt:'2026-01-01T00:00:00Z'}]}}});
  assessmentApi.followup.mockResolvedValue({data:{id:42,emergency:false,result:{serviceMode:'AI_NOT_CONFIGURED',summary:'Your update is recorded.',caseStatus:'ONGOING'},messages:[{sender:'FARMER',body:'Cow — Cough'},{sender:'FARMER',body:'Cough continues today'},{sender:'ASSISTANT',body:'Your update is recorded.'}]}});
  mount('/results/42');
  expect(await screen.findByText('Cow — Cough')).toBeTruthy();
  fireEvent.change(screen.getByLabelText('Add a new observation or change'),{target:{value:'Cough continues today'}});
  fireEvent.click(screen.getByRole('button',{name:'Add observation'}));
  expect((await screen.findAllByText('Your update is recorded.')).length).toBeGreaterThan(0);
  expect(assessmentApi.followup).toHaveBeenCalledWith('42','Cough continues today',false,expect.stringMatching(/^[0-9a-f-]{36}$/));
 });

 it('lets the farmer set case recovery status without an AI inference',async()=>{
  assessmentApi.get.mockResolvedValue({data:{id:42,animalType:'Cow',symptoms:[],emergency:false,result:{serviceMode:'AI_NOT_CONFIGURED',summary:'No live guidance is available.',caseStatus:'ONGOING',conversationMessages:[]}}});
  assessmentApi.status.mockResolvedValue({data:{id:42,caseStatus:'RECOVERING'}});
  mount('/results/42');
  fireEvent.click(await screen.findByRole('button',{name:'Recovering'}));
  expect(await screen.findByText('RECOVERING')).toBeTruthy();
  expect(assessmentApi.status).toHaveBeenCalledWith('42','RECOVERING');
 });

 it('refreshes local protocols on every emergency update and ignores stale explanations',async()=>{
  let answer;
  const emergency={id:12,emergency:true,result:{riskLevel:'EMERGENCY',summary:'Synthetic emergency',additionalGuidance:{serviceMode:'GROQ_RAG',additionalExplanation:'Stale cached explanation',dataSources:[{title:'Archived'}]}}};
  assessmentApi.get.mockResolvedValueOnce({data:emergency});
  assessmentApi.reviewedPrecautions.mockResolvedValueOnce({data:{recommendations:[{id:'earlier',title:'Precaution',instructions:'Earlier precaution',contraindications:'Test',restrictions:'Test',version:1,reviewedAt:'2026-01-01T00:00:00Z',sources:['https://example.org/1']}]}})
   .mockResolvedValueOnce({data:{recommendations:[{id:'current',title:'Precaution',instructions:'Current precaution',contraindications:'Test',restrictions:'Test',version:2,reviewedAt:'2026-01-01T00:00:00Z',sources:['https://example.org/2']}]}});
  assessmentApi.emergencyExplanation.mockImplementationOnce(()=>new Promise(resolve=>{answer=resolve}));
  assessmentApi.followup.mockResolvedValueOnce({data:{...emergency,messages:[{sender:'FARMER',body:'Additional signs'}]}});
  mount();
  expect(await screen.findByText('Earlier precaution')).toBeTruthy();
  expect(screen.queryByText(/Stale cached explanation/)).toBeNull();
  fireEvent.click(screen.getByRole('button',{name:'Request AI explanation'}));
  fireEvent.change(screen.getByLabelText('Add a new observation or change'),{target:{value:'Additional signs'}});
  fireEvent.click(screen.getByRole('button',{name:'Add observation'}));
  expect(screen.queryByText('Earlier precaution')).toBeNull();
  expect(await screen.findByText('Current precaution')).toBeTruthy();
  answer({data:{serviceMode:'GROQ_RAG',additionalExplanation:'Outdated answer',dataSources:[{title:'Synthetic'}]}});
  expect(await screen.findByRole('button',{name:'Request AI explanation'})).toBeTruthy();
  expect(screen.queryByText(/Outdated answer/)).toBeNull();
  expect(assessmentApi.reviewedPrecautions).toHaveBeenCalledTimes(2);
 });
 it('distinguishes an unavailable protocol check from no clinical approval in Telugu',async()=>{
  localStorage.setItem('vetassist-language','te');
  assessmentApi.get.mockResolvedValueOnce({data:{id:12,emergency:true,result:{summary:'అత్యవసర హెచ్చరిక',riskLevel:'EMERGENCY',caseStatus:'AWAITING_VETERINARIAN'}}});
  assessmentApi.reviewedPrecautions.mockRejectedValueOnce(new Error('Unavailable'));
  mount();
  expect(await screen.findByText(/తనిఖీ చేయలేకపోయాం/)).toBeTruthy();
  expect(screen.queryByText(/ఆమోదం పొందలేదు/)).toBeNull();
  expect(screen.getByText('పశువైద్యుడి స్పందన కోసం వేచి ఉన్నారు')).toBeTruthy();
  expect(screen.getByRole('link',{name:/1962/}).getAttribute('href')).toBe('tel:1962');
  expect(assessmentApi.emergencyExplanation).not.toHaveBeenCalled();
 });
});
