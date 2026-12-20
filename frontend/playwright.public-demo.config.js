import { defineConfig, devices } from '@playwright/test';

export default defineConfig({
  testDir: './e2e',
  testMatch: '**/public-deployment.pw.js',
  fullyParallel: false,
  workers: 1,
  timeout: 180000,
  expect: { timeout: 25000 },
  reporter: 'list',
  use: {
    baseURL: process.env.PUBLIC_DEMO_URL || 'https://vetassist-rc-web.onrender.com',
    actionTimeout: 30000,
    navigationTimeout: 100000,
    ...devices['Desktop Chrome'],
  },
});
