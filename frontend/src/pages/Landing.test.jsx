// @vitest-environment jsdom
import {afterEach,expect,it,vi} from 'vitest';
import {cleanup,fireEvent,render,screen,waitFor} from '@testing-library/react';
import {MemoryRouter,Route,Routes} from 'react-router-dom';
import {LanguageProvider} from '../context/LanguageContext';
import Landing from './Landing';
vi.mock('../context/AuthContext',()=>({useAuth:()=>({user:null})}));
vi.mock('../services/api',()=>({animalApi:{list:vi.fn()},assessmentApi:{create:vi.fn()},guestApi:{create:vi.fn()}}));
import {guestApi} from '../services/api';
afterEach(()=>{cleanup();vi.clearAllMocks();localStorage.clear();sessionStorage.clear()});
function mount(){return render(<LanguageProvider><MemoryRouter><Routes><Route path="/" element={<Landing/>}/><Route path="/guest-cases/:id" element={<p>Guest case</p>}/></Routes></MemoryRouter></LanguageProvider>)}
it('shows an immediate warning before any network request',()=>{
 mount();fireEvent.change(screen.getByLabelText('Describe the symptoms'),{target:{value:'Synthetic cow has severe abdominal swelling'}});
 expect(screen.getByRole('alert').textContent).toContain('Emergency warning');expect(guestApi.create).not.toHaveBeenCalled();
 expect(screen.getByRole('link',{name:'Call 1962 in Andhra Pradesh'}).getAttribute('href')).toBe('tel:1962');
});
it('submits a guest case without inventing observations',async()=>{
 guestApi.create.mockResolvedValue({data:{id:'synthetic-case',sessionToken:'synthetic-token'}});
 mount();fireEvent.change(screen.getByLabelText('Describe the symptoms'),{target:{value:'Synthetic occasional cough'}});
 fireEvent.click(screen.getByRole('button',{name:'Get Health Assistance'}));
 await screen.findByText('Guest case');
 expect(guestApi.create).toHaveBeenCalledWith(expect.objectContaining({allowAiProcessing:false,assessment:expect.objectContaining({animalType:'Cow',description:'Synthetic occasional cough',breathingNormal:null,standingNormally:null})}),expect.stringMatching(/^[A-Za-z0-9_-]{43}$/));
 expect(sessionStorage.getItem('vetassist.guest.synthetic-case')).toBe('synthetic-token');
});
it('requires a description and supports Telugu selection',async()=>{
 mount();fireEvent.click(screen.getByRole('button',{name:'Get Health Assistance'}));
 expect(await screen.findByRole('alert')).toBeTruthy();expect(guestApi.create).not.toHaveBeenCalled();
 cleanup();localStorage.setItem('vetassist-language','te');mount();
 expect(screen.getByLabelText('మీరు గమనించిన లక్షణాలు')).toBeTruthy();
});
