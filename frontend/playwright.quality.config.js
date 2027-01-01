import {defineConfig} from '@playwright/test';
import base from './playwright.config';
export default defineConfig({...base,testMatch:'**/conversation-quality.pw.js',timeout:1800000,
  reporter:[['list']],use:{...base.use,video:'off',trace:'off',screenshot:'only-on-failure'}});
