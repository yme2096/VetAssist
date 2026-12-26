import {afterEach,beforeEach,describe,expect,it,vi} from 'vitest';
const {waitForService,invalidateReadiness}=await vi.importActual('./backendReadiness');
beforeEach(()=>invalidateReadiness());
afterEach(()=>{vi.useRealTimers();vi.unstubAllGlobals()});
describe('bounded startup readiness',()=>{
  it('waits beyond the observed 145-second startup and then succeeds',async()=>{
    vi.useFakeTimers();const start=Date.now();
    const fetch=vi.fn(async()=>({ok:Date.now()-start>=155000,json:async()=>({status:'UP'})}));
    vi.stubGlobal('fetch',fetch);
    const result=waitForService(new AbortController().signal);
    await vi.advanceTimersByTimeAsync(200000);
    expect(await result).toBe(true);
    const count=fetch.mock.calls.length;
    await vi.advanceTimersByTimeAsync(60000);
    expect(fetch).toHaveBeenCalledTimes(count);
  });
  it('stops checking when cancelled',async()=>{
    vi.useFakeTimers();vi.stubGlobal('fetch',vi.fn(async()=>({ok:false})));
    const controller=new AbortController(),result=waitForService(controller.signal);
    await vi.advanceTimersByTimeAsync(5000);controller.abort();
    expect(await result).toBe(false);
    const count=fetch.mock.calls.length;await vi.advanceTimersByTimeAsync(60000);
    expect(fetch).toHaveBeenCalledTimes(count);
  });
  it('stops after the bounded deadline',async()=>{
    vi.useFakeTimers();vi.stubGlobal('fetch',vi.fn(async()=>({ok:false})));
    const result=waitForService(new AbortController().signal,{timeoutMs:30000});
    await vi.advanceTimersByTimeAsync(50000);expect(await result).toBe(false);
  });
});
