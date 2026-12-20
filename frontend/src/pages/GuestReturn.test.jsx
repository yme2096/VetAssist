// @vitest-environment jsdom
import {afterEach,expect,it,vi} from 'vitest';
import {cleanup,fireEvent,render,screen} from '@testing-library/react';
import {MemoryRouter,Route,Routes} from 'react-router-dom';
import {LanguageProvider} from '../context/LanguageContext';
import Login from './Login';
import Register from './Register';

vi.mock('../context/AuthContext',()=>({useAuth:()=>({})}));
afterEach(()=>{cleanup();localStorage.removeItem('vetassist-language')});
function mount(from){
 render(<LanguageProvider><MemoryRouter initialEntries={[from]}>
  <Routes><Route path="/login" element={<Login/>}/><Route path="/register" element={<Register/>}/></Routes>
 </MemoryRouter></LanguageProvider>);
}

it('keeps the guest conversation link when switching between the two account forms',()=>{
 const query='?returnTo=%2Fguest-cases%2Fsynthetic-123';
 mount('/login'+query);
 const link=screen.getByRole('link',{name:'Create farmer account'});
 expect(link.getAttribute('href')).toBe('/register'+query);
 fireEvent.click(link);
 expect(screen.getByRole('link',{name:'Sign in'}).getAttribute('href')).toBe('/login'+query);
});

it('does not forward external return targets through registration',()=>{
 mount('/register?returnTo=%2F%2Fexample.net');
 expect(screen.getByRole('link',{name:'Sign in'}).getAttribute('href')).toBe('/login');
});
