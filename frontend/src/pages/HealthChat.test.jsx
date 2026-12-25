// @vitest-environment jsdom
import {afterEach,expect,it,vi} from 'vitest';
import {cleanup,fireEvent,render,screen,waitFor} from '@testing-library/react';
import {MemoryRouter} from 'react-router-dom';
import {LanguageProvider} from '../context/LanguageContext';
import Landing from './Landing';
import {guestApi} from '../services/api';
vi.mock('../context/AuthContext',()=>({useAuth:()=>({user:null,loading:false})}));
vi.mock('../services/api',()=>({animalApi:{list:vi.fn()},assessmentApi:{create:vi.fn()},guestApi:{create:vi.fn()}}));
afterEach(()=>{cleanup();vi.clearAllMocks();localStorage.clear();sessionStorage.clear()});
function mount(){render(<LanguageProvider><MemoryRouter><Landing/></MemoryRouter></LanguageProvider>)}
it('warns immediately for the reported typo even if the API fails',async()=>{
  guestApi.create.mockRejectedValueOnce(new Error('offline'));
  mount();
  const input=screen.getByLabelText('Describe the symptoms');
  fireEvent.change(input,{target:{value:'my cow is not takign breathing'}});
  expect(screen.getByRole('alert').textContent).toContain('Emergency warning');
  fireEvent.click(screen.getByRole('button',{name:'Get Health Assistance'}));
  await waitFor(()=>expect(guestApi.create).toHaveBeenCalledTimes(1));
  expect(await screen.findByText(/Your message is still here/)).toBeTruthy();
  expect(input.value).toBe('my cow is not takign breathing');
});
it('shows progress while connecting and permits retry without losing observations',async()=>{
  let reject;
  guestApi.create.mockReturnValueOnce(new Promise((_,r)=>{reject=r})).mockResolvedValueOnce({data:{id:'test',sessionToken:'token'}});
  mount();
  fireEvent.change(screen.getByLabelText('Describe the symptoms'),{target:{value:'Cow eating less but breathing normally'}});
  fireEvent.click(screen.getByRole('button',{name:'Get Health Assistance'}));
  expect(await screen.findByText('Connecting to the server…')).toBeTruthy();
  await waitFor(()=>expect(guestApi.create).toHaveBeenCalledTimes(1));
  reject(new Error('timeout'));
  expect(await screen.findByText(/Your message is still here/)).toBeTruthy();
  fireEvent.click(screen.getByRole('button',{name:'Retry request'}));
  await waitFor(()=>expect(guestApi.create).toHaveBeenCalledTimes(2));
});
