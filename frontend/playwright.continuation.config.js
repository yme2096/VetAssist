import {defineConfig} from '@playwright/test';
export default defineConfig({
  testDir:'./e2e',testMatch:'**/authenticated-guest-continuation.pw.js',
  timeout:480000,workers:1,reporter:'list',
  use:{baseURL:process.env.PLAYWRIGHT_BASE_URL||'http://localhost',browserName:'chromium',
    actionTimeout:45000,navigationTimeout:90000}
});