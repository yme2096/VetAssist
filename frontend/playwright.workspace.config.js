import {defineConfig} from '@playwright/test';
export default defineConfig({
 testDir:'./e2e',testMatch:'workspace-layout.pw.js',workers:1,timeout:60000,
 use:{baseURL:'http://127.0.0.1:5173',serviceWorkers:'block',launchOptions:process.env.PW_CHROMIUM_EXECUTABLE?{executablePath:process.env.PW_CHROMIUM_EXECUTABLE,args:['--no-sandbox','--disable-dev-shm-usage','--disable-gpu']}:{}},
 webServer:{command:'npm run dev -- --host 127.0.0.1',url:'http://127.0.0.1:5173',reuseExistingServer:true,env:{VITE_DEMO_MODE:'true'}}
});
