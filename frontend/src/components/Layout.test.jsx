// @vitest-environment jsdom
import {it,expect,vi,afterEach} from 'vitest';
import {render,screen,within,cleanup} from '@testing-library/react';
import {MemoryRouter} from 'react-router-dom';
import {LanguageProvider} from '../context/LanguageContext';
import Layout from './Layout';
vi.mock('../context/AuthContext',()=>({useAuth:()=>({user:null})}));
afterEach(cleanup);
it('preserves the guest case when using navigation to sign in or register',()=>{
 const path='/guest-cases/1234abcd-1234-1234-1234-123456789abc';
 render(<LanguageProvider><MemoryRouter initialEntries={[path]}><Layout>Case</Layout></MemoryRouter></LanguageProvider>);
 const nav=within(screen.getByRole('navigation',{name:'Main navigation'}));
 expect(nav.getByRole('link',{name:'Sign in'}).getAttribute('href')).toBe('/login?returnTo='+encodeURIComponent(path));
 expect(nav.getByRole('link',{name:'Create account'}).getAttribute('href')).toBe('/register?returnTo='+encodeURIComponent(path));
});