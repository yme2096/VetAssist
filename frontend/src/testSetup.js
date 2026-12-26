import {vi} from 'vitest';
// Component tests exercise UI behavior without waking a remote service.
vi.mock('./services/backendReadiness',()=>({
  waitForService:vi.fn(async()=>true),
  checkReady:vi.fn(async()=>true),
  invalidateReadiness:vi.fn()
}));
