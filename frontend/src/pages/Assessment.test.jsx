// @vitest-environment jsdom
import {afterEach,describe,expect,it,vi} from 'vitest';
import {cleanup,fireEvent,render,screen} from '@testing-library/react';
import {MemoryRouter} from 'react-router-dom';
import Assessment from './Assessment';
import {LanguageProvider} from '../context/LanguageContext';

vi.mock('../services/api',()=>({assessmentApi:{create:vi.fn(),createWithImage:vi.fn(),list:vi.fn(),get:vi.fn(),remove:vi.fn()},animalApi:{list:vi.fn().mockResolvedValue({data:[]})}}));
afterEach(()=>{cleanup();vi.clearAllMocks()});

describe('health assessment intake',()=>{
 it('collects animal details and requires symptoms before continuing',()=>{
  render(<LanguageProvider><MemoryRouter><Assessment/></MemoryRouter></LanguageProvider>);
  expect(screen.getByText('Animal information')).toBeTruthy();
  fireEvent.click(screen.getByRole('button',{name:'Continue'}));
  expect(screen.getByText('Symptoms and observations')).toBeTruthy();
  fireEvent.click(screen.getByRole('button',{name:'Back'}));
  fireEvent.change(screen.getByLabelText('Name or ID (optional)'),{target:{value:'Lakshmi'}});
  fireEvent.click(screen.getByRole('button',{name:'Continue'}));
  fireEvent.click(screen.getByRole('button',{name:'Continue'}));
  expect(screen.getByText('Choose at least one symptom or describe what you observe.')).toBeTruthy();
 });
});
