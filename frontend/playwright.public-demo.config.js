import { defineConfig, devices } from '@playwright/test';

export default defineConfig({
  testDir: './e2e',
  testMatch: '**/public-deployment.pw.js',
  fullyParallel: false,
  workers: 1,
  timeout: 180000,
  expect: { timeout: 8000 },
  reporter: 'list',
  use: {
    baseURL: process.env.PUBLIC_DEMO_URL || 'https://vetassist-rc-site.onrender.com',
    actionTimeout: 8000,
    navigationTimeout: 12000,
    ...devices['Desktop Chrome'],
  },
});
