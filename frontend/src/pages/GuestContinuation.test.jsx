// @vitest-environment jsdom
import {it,expect,vi,afterEach} from 'vitest';
import {render,screen,fireEvent,waitFor,cleanup} from '@testing-library/react';
import {MemoryRouter,Routes,Route} from 'react-router-dom';
import {LanguageProvider} from '../context/LanguageContext';
import GuestHealthCase from './GuestHealthCase';
import {guestApi} from '../services/api';
vi.mock('../context/AuthContext',()=>({useAuth:()=>({user:{id:1,role:'FARMER'}})}));
vi.mock('../services/api',()=>({
 guestApi:{get:vi.fn().mockResolvedValue({data:{id:'abc',emergency:false,assessment:{animalType:'Cow'},result:{summary:'Recorded'},messages:[]}}),
 claim:vi.fn().mockResolvedValue({data:{assessmentId:42}}),message:vi.fn()},
 animalApi:{list:vi.fn().mockResolvedValue({data:[{id:2,name:'Test cow',animalType:'Cow'}]})}
}));
afterEach(()=>{cleanup();vi.clearAllMocks()});
it('requires explicit animal confirmation and opens the owned result after a single claim',async()=>{
 render(<LanguageProvider><MemoryRouter initialEntries={['/guest-cases/abc']}><Routes>
 <Route path="/guest-cases/:id" element={<GuestHealthCase/>}/><Route path="/results/:id" element={<p>Saved case</p>}/>
 </Routes></MemoryRouter></LanguageProvider>);
 expect(await screen.findByRole('heading',{name:'Continue this health case'})).toBeTruthy();
 expect(screen.queryByLabelText('New emergency signs')).toBeNull();
 const select=await screen.findByLabelText('Choose an animal');
 const button=screen.getByRole('button',{name:'Continue this health case'});
 expect(button.disabled).toBe(true);
 fireEvent.change(select,{target:{value:'2'}});
 fireEvent.click(screen.getByRole('checkbox',{name:/I confirm that this conversation/}));
 fireEvent.click(button);
 expect(await screen.findByText('Saved case')).toBeTruthy();
 await waitFor(()=>expect(guestApi.claim).toHaveBeenCalledTimes(1));
 expect(guestApi.claim).toHaveBeenCalledWith('abc',2);
 expect(guestApi.message).not.toHaveBeenCalled();
});