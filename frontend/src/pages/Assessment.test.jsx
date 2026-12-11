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
  expect(screen.getByRole('group',{name:'Animal details'})).toBeTruthy();
  fireEvent.click(screen.getByRole('button',{name:'Continue'}));
  expect(screen.getByRole('group',{name:'What have you noticed?'})).toBeTruthy();
  fireEvent.click(screen.getByRole('button',{name:'Back'}));
  fireEvent.change(screen.getByLabelText('Name or ID (optional)'),{target:{value:'Lakshmi'}});
  fireEvent.click(screen.getByRole('button',{name:'Continue'}));
  fireEvent.click(screen.getByRole('button',{name:'Continue'}));
  fireEvent.click(screen.getByRole('button',{name:'Continue'}));
  fireEvent.click(screen.getByRole('button',{name:'Continue'}));
  fireEvent.click(screen.getByRole('button',{name:'Get safe guidance'}));
  expect(screen.getByText('Choose a sign or describe what you observe to continue.')).toBeTruthy();
 });
});
