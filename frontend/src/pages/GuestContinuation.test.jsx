// @vitest-environment jsdom
import {it,expect,vi} from 'vitest';
import {render,screen} from '@testing-library/react';
import {MemoryRouter,Routes,Route} from 'react-router-dom';
import {LanguageProvider} from '../context/LanguageContext';
import GuestHealthCase from './GuestHealthCase';
vi.mock('../context/AuthContext',()=>({useAuth:()=>({user:{id:1,role:'FARMER'}})}));
vi.mock('../services/api',()=>({
 guestApi:{get:vi.fn().mockResolvedValue({data:{id:'abc',emergency:false,assessment:{animalType:'Cow'},result:{summary:'Recorded'},messages:[]}})},
 animalApi:{list:vi.fn().mockResolvedValue({data:[{id:2,name:'Test cow',animalType:'Cow'}]})}
}));
it('offers animal claim instead of posting routine updates to guest endpoint for signed-in farmers',async()=>{
 render(<LanguageProvider><MemoryRouter initialEntries={['/guest-cases/abc']}><Routes><Route path="/guest-cases/:id" element={<GuestHealthCase/>}/></Routes></MemoryRouter></LanguageProvider>);
 expect(await screen.findByRole('heading',{name:'Continue this health case'})).toBeTruthy();
 expect(screen.queryByLabelText('New emergency signs')).toBeNull();
 expect(await screen.findByLabelText('Choose an animal')).toBeTruthy();
});
