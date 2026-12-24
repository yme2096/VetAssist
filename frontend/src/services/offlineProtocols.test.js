// @vitest-environment jsdom
import {afterEach,describe,expect,it} from 'vitest';
import {validCatalog,readProtocols,matchingProtocols} from './offlineProtocols';

const now=Date.now(), entry={id:1,version:2,topic:'BLOAT',species:'Cow',language:'te',
  reviewedAt:new Date(now-1000).toISOString(),instructions:'Synthetic reviewed text',
  contraindications:'Synthetic contraindication',restrictions:'Synthetic restriction',sources:['https://example.test/source']};
const catalog={issuedAt:new Date(now-1000).toISOString(),expiresAt:new Date(now+60000).toISOString(),entries:[entry]};
afterEach(()=>localStorage.clear());
describe('offline public protocols',()=>{
  it('requires an unexpired bounded lease',()=>{
    expect(validCatalog(catalog,now)).toBe(true);
    expect(validCatalog(catalog,now+61000)).toBe(false);
    expect(validCatalog({...catalog,expiresAt:new Date(now+86400000).toISOString()},now)).toBe(false);
  });
  it('matches only the requested topic, species and language with HTTPS sources',()=>{
    expect(matchingProtocols([entry],['BLOAT'],'cow','te')).toEqual([entry]);
    expect(matchingProtocols([entry],['BLOAT'],'Goat','te')).toEqual([]);
    expect(matchingProtocols([entry],['BLOAT'],'Cow','en')).toEqual([]);
    expect(matchingProtocols([{...entry,restrictions:''}],['BLOAT'],'Cow','te')).toEqual([]);
    expect(matchingProtocols([{...entry,sources:['http://example.test']}],['BLOAT'],'Cow','te')).toEqual([]);
  });
  it('removes expired copies',()=>{
    localStorage.setItem('vetassist.public-protocols.v2',JSON.stringify(catalog));
    expect(readProtocols(now)).toEqual([entry]);
    expect(readProtocols(now+61000)).toEqual([]);
    expect(localStorage.length).toBe(0);
  });
});
