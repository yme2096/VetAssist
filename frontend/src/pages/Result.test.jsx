// @vitest-environment jsdom
import {afterEach,describe,expect,it,vi} from 'vitest';
import {cleanup,render,screen,waitFor} from '@testing-library/react';
import {MemoryRouter,Route,Routes} from 'react-router-dom';
import Result from './Result';
import {LanguageProvider} from '../context/LanguageContext';

vi.mock('../services/api',()=>({
 assessmentApi:{get:vi.fn(),emergencyExplanation:vi.fn()},
 emergencyApi:{list:vi.fn().mockResolvedValue({data:[]}),escalate:vi.fn()},
 vetApi:{nearby:vi.fn()}
}));
import {assessmentApi,emergencyApi,vetApi} from '../services/api';
afterEach(()=>{cleanup();vi.clearAllMocks()});

const mount=()=>render(<LanguageProvider><MemoryRouter initialEntries={['/result/12']}><Routes><Route path="/result/:id" element={<Result/>}/></Routes></MemoryRouter></LanguageProvider>);

describe('assessment result experience',()=>{
 it('renders the emergency warning and submitted trigger before optional explanation resolves',async()=>{
  let resolveMore;
  assessmentApi.get.mockResolvedValue({data:{id:12,emergency:true,emergencyEventId:3,riskLevel:'EMERGENCY',result:{serviceMode:'EMERGENCY_RULES',riskLevel:'EMERGENCY',summary:'Breathing emergency',triggeredObservations:['Breathing difficulty or abnormal breathing'],immediateActions:['Call now'],thingsToAvoid:['No unapproved medicines'],possibleConcerns:[],preventivePrecautions:[]}}});
  assessmentApi.emergencyExplanation.mockImplementation(()=>new Promise(resolve=>{resolveMore=resolve}));
  mount();
  expect(await screen.findByRole('alert')).toBeTruthy();
  expect(screen.getByText('Breathing difficulty or abnormal breathing')).toBeTruthy();
  expect(screen.getByRole('button',{name:'Find verified veterinarians near me'})).toBeTruthy();
  await waitFor(()=>expect(assessmentApi.emergencyExplanation).toHaveBeenCalledWith('12'));
  expect(screen.queryByText('Possible concerns to discuss (not diagnoses)')).toBeNull();
  expect(screen.queryByText('Preventive precautions')).toBeNull();
  resolveMore({data:{serviceMode:'AI_NOT_CONFIGURED',riskLevel:'EMERGENCY',preventivePrecautions:[],precautionSources:[]}});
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
});
