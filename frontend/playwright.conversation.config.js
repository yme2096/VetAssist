import {defineConfig} from '@playwright/test';
import base from './playwright.config';
export default defineConfig({...base,testMatch:'**/conversation-intelligence.pw.js',reporter:[['list']],use:{...base.use,video:'off',trace:'off',screenshot:'only-on-failure'}});
