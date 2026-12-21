// @vitest-environment jsdom
import {afterEach,expect,it} from 'vitest';
import {submissionKey,finishSubmission} from './submissionKeys';
afterEach(()=>sessionStorage.clear());
it('reuses a key on uncertain retries and replaces it when observations change',async()=>{
  const first=await submissionKey('guest',{description:'Synthetic cough'},true);
  expect(first).toMatch(/^[A-Za-z0-9_-]{43}$/);
  expect(await submissionKey('guest',{description:'Synthetic cough'},true)).toBe(first);
  expect(await submissionKey('guest',{description:'Synthetic change'},true)).not.toBe(first);
  finishSubmission('guest');
  expect(sessionStorage.getItem('vetassist.submission.guest')).toBeNull();
});
