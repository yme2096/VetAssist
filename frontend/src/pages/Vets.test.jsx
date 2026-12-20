// @vitest-environment jsdom
import {afterEach, describe, expect, it, vi} from 'vitest';
import {cleanup, fireEvent, render, screen} from '@testing-library/react';
import {LanguageProvider} from '../context/LanguageContext';
import {vetApi} from '../services/api';
import Vets from './Vets';

vi.mock('../services/api', () => ({vetApi:{nearby:vi.fn(),verified:vi.fn()}}));
afterEach(() => {
  cleanup();
  vi.resetAllMocks();
  vi.unstubAllGlobals();
  localStorage.removeItem('vetassist-language');
});

function showDirectory(language='en') {
  localStorage.setItem('vetassist-language',language);
  render(<LanguageProvider><Vets/></LanguageProvider>);
}
function search(lat,lng) {
  fireEvent.change(screen.getByLabelText('Latitude'),{target:{value:lat}});
  fireEvent.change(screen.getByLabelText('Longitude'),{target:{value:lng}});
  fireEvent.click(screen.getByRole('button',{name:'Search coordinates'}));
}

describe('veterinarian discovery',()=>{
  it('uses entered coordinates and clears old distances when the radius changes',async()=>{
    vetApi.nearby.mockResolvedValue({data:[{name:'Dr Test',clinicName:'Test Clinic',address:'Test Road',phone:'+91 1234567890',distanceKm:4.2,mapsUrl:'https://maps.example.test'}]});
    showDirectory();
    search('17.385','78.4867');
    expect(await screen.findByText('Test Clinic')).toBeTruthy();
    expect(vetApi.nearby).toHaveBeenCalledWith(17.385,78.4867,50);
    expect(screen.getByText('4.2 km')).toBeTruthy();
    expect(screen.getByRole('link',{name:/Call clinic/}).getAttribute('href')).toBe('tel:+911234567890');
    expect(screen.getByRole('link',{name:'Directions'}).getAttribute('href')).toBe('https://maps.example.test');
    fireEvent.change(screen.getByLabelText('Search radius'),{target:{value:'100'}});
    expect(screen.queryByText('4.2 km')).toBeNull();
    expect(screen.queryByText('Test Clinic')).toBeNull();
  });
  it('rejects invalid or missing coordinates before searching',()=>{
    showDirectory();
    search('','');
    expect(screen.getByRole('status').textContent).toMatch(/enter your latitude/i);
    search('91','12');
    expect(screen.getByRole('status').textContent).toMatch(/latitude must be between/i);
    expect(vetApi.nearby).not.toHaveBeenCalled();
  });
  it('lets users browse without exposing location or inferring distance or availability',async()=>{
    const getCurrentPosition=vi.fn();
    vi.stubGlobal('navigator',{geolocation:{getCurrentPosition}});
    vetApi.verified.mockResolvedValue({data:[{name:'Test veterinarian',phone:'*123#',availableForConsultations:false}]});
    showDirectory();
    fireEvent.click(screen.getByRole('button',{name:'Browse clinics without location'}));
    expect(await screen.findByText('Test veterinarian')).toBeTruthy();
    expect(getCurrentPosition).not.toHaveBeenCalled();
    expect(vetApi.nearby).not.toHaveBeenCalled();
    expect(screen.queryByText('straight-line estimate')).toBeNull();
    expect(screen.queryByText('Accepting consultation requests')).toBeNull();
    expect(screen.queryByRole('link',{name:/Call clinic/})).toBeNull();
  });
  it('requests location only by consent and distinguishes empty results from API failure',async()=>{
    const getCurrentPosition=vi.fn(success=>success({coords:{latitude:16.4,longitude:80.7}}));
    vi.stubGlobal('navigator',{geolocation:{getCurrentPosition}});
    vetApi.nearby.mockResolvedValueOnce({data:[]}).mockRejectedValueOnce(new Error('Network failure'));
    showDirectory();
    expect(getCurrentPosition).not.toHaveBeenCalled();
    fireEvent.click(screen.getByRole('button',{name:'Use my location'}));
    expect(await screen.findByText('No listed clinics within 50 km')).toBeTruthy();
    expect(vetApi.nearby).toHaveBeenCalledWith(16.4,80.7,50);
    fireEvent.click(screen.getByRole('button',{name:'Search coordinates'}));
    expect(await screen.findByText(/Search is unavailable/)).toBeTruthy();
    expect(screen.queryByText('No listed clinics within 50 km')).toBeNull();
    expect(screen.getByRole('link',{name:'Call 1962'}).getAttribute('href')).toBe('tel:1962');
  });
  it('preserves published government contacts in Telugu without clinic requests',()=>{
    showDirectory('te');
    expect(screen.getByRole('link',{name:'1962కు కాల్ చేయండి'}).getAttribute('href')).toBe('tel:1962');
    fireEvent.click(screen.getByText('జిల్లా కార్యాలయాలు, పశువైద్యశాలలు'));
    expect(screen.getByRole('link',{name:/08518 277137/}).getAttribute('href')).toBe('tel:08518277137');
    expect(screen.getByRole('link',{name:/0884 2373651/}).getAttribute('href')).toBe('tel:08842373651');
    expect(screen.getByRole('link',{name:/తణుకు/}).getAttribute('href')).toBe('https://westgodavari.ap.gov.in/departments/ah/');
    expect(vetApi.verified).not.toHaveBeenCalled();
    expect(vetApi.nearby).not.toHaveBeenCalled();
  });
});
