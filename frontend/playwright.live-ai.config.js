import base from './playwright.config.js';

export default {
  ...base,
  testMatch: '**/real-ollama.pw.js',
};
