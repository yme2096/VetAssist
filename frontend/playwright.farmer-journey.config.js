import { defineConfig, devices } from '@playwright/test';
export default defineConfig({
  testDir: './e2e', testMatch: '**/farmer-journey.pw.js', workers: 1, timeout: 300000, expect: { timeout: 60000 },
  reporter: [['list'], ['html', { outputFolder: 'reports/farmer-journey', open: 'never' }]],
  use: { ...devices['Desktop Chrome'], baseURL: process.env.PLAYWRIGHT_BASE_URL || 'https://vetassist-rc-web.onrender.com' }
});
