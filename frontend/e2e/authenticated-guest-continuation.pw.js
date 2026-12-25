import {selectPageLanguage} from './language-helper';
import {test,expect} from '@playwright/test';
import {randomBytes} from 'node:crypto';

const suffix=()=>randomBytes(8).toString('hex');
const response=(p,path,method='POST')=>p.waitForResponse(r=>new URL(r.url()).pathname===path&&r.request().method()===method,{timeout:90000});
async function register(p){
 const id=suffix(), email='synthetic-continuation-'+id+'@example.test', password='Synthetic-'+id+'!Safe9';
 await p.goto('/register');
 await p.getByLabel('Full name').fill('Synthetic Farmer '+id);
 await p.getByLabel('Email').fill(email);
 await p.getByLabel('Mobile number').fill('+12025550126');
 await p.getByLabel('Password').fill(password);
 const consent=p.getByRole('checkbox',{name:/synthetic test details only/i});
 if(await consent.count())await consent.check();
 const post=response(p,'/api/auth/register/farmer');
 await p.getByRole('button',{name:'Create account'}).click();
 expect((await post).ok()).toBeTruthy();
 await expect(p).toHaveURL(/\/dashboard$/,{timeout:90000});
 return {email,password};
}
async function logout(p){
 await p.getByRole('button',{name:/^(Sign out|నిష్క్రమించండి)$/}).first().click();
 await expect(p).toHaveURL(/\/login$/);
}
async function login(p,account){
 await p.getByLabel('Email').fill(account.email);
 await p.getByLabel('Password').fill(account.password);
 const post=response(p,'/api/auth/login');
 await p.getByRole('button',{name:'Sign in'}).click();
 expect((await post).ok()).toBeTruthy();
}
test('guest claim, authenticated follow-up and reopened history in English and Telugu',async({page:seed,browser})=>{
 const account=await register(seed);
 await logout(seed);
 const cases=[];
 for(const te of [false,true]){
   const context=await browser.newContext({baseURL:process.env.PLAYWRIGHT_BASE_URL||'http://localhost'});
   const p=await context.newPage();
   await p.goto('/');
   await selectPageLanguage(p,te?'te':'en');
   const initial=te?'ఆవు కొద్దిగా మేత తగ్గించింది. నిన్న గమనించాం.':'Synthetic cow has a mild occasional cough since yesterday.';
   const update=te?'ఈ రోజు కూడా మేత కొంచెం తగ్గింది.':'Synthetic update: the cough is still occasional today.';
   await p.locator('#home-description').fill(initial);
   await p.getByRole('checkbox',{name:/Groq/}).check();
   let posted=response(p,'/api/guest/health-cases');
   await p.getByRole('button',{name:te?'ఆరోగ్య సహాయం పొందండి':'Get Health Assistance'}).click();
   const guest=await posted;expect(guest.status()).toBe(201);
   const guestData=await guest.json();
   await expect(p).toHaveURL(/\/guest-cases\//);
   await expect(p.getByText(initial,{exact:false}).first()).toBeVisible();
   // Sign-in is deliberately performed in English for consistent authentication controls.
   await p.locator('html').evaluate(()=>localStorage.setItem('vetassist-language','en'));
   await p.reload();
   await p.getByRole('link',{name:'Sign in'}).click();
   await login(p,account);
   await expect(p.getByRole('heading',{name:'Continue this health case'})).toBeVisible({timeout:90000});
   if(te)await p.getByLabel('Choose an animal').selectOption('new');
   await p.getByLabel('Animal name or ID').fill('Synthetic '+(te?'Telugu':'English')+' Cow');
   await p.getByRole('checkbox',{name:/confirm that this conversation/i}).check();
   const claim=p.waitForResponse(r=>new URL(r.url()).pathname.endsWith('/claim')&&r.request().method()==='POST');
   await p.getByRole('button',{name:'Continue this health case'}).click();
   const claimed=await claim;expect(claimed.ok()).toBeTruthy();
   const id=(await claimed.json()).assessmentId;
   await expect(p).toHaveURL(new RegExp('/results/'+id+'$'));
   if(te){
     await p.evaluate(()=>localStorage.setItem('vetassist-language','te'));await p.reload();
   }
   await p.getByLabel(te?'కొత్తగా గమనించినది లేదా మార్పు':'Add a new observation or change').fill(update);
   await p.getByRole('checkbox',{name:/Groq/}).check();
   posted=response(p,'/api/health-assessments/'+id+'/messages');
   await p.getByRole('button',{name:te?'వివరాలు జోడించండి':'Add observation'}).click();
   const follow=await posted;expect(follow.ok()).toBeTruthy();
   const body=await follow.json();
   expect(body.messages.some(m=>m.body===update)).toBeTruthy();
   console.log('Verified response mode',te?'Telugu':'English',body.result.latestFollowUp?.serviceMode||body.result.serviceMode);
   await expect(p.getByText(update,{exact:false}).first()).toBeVisible();
   cases.push({id,initial,update,guestId:guestData.id});
   await p.evaluate(()=>localStorage.setItem('vetassist-language','en')); await p.reload();
   await logout(p);
   await login(p,account);
   await expect(p).toHaveURL(new RegExp('/results/'+id+'$'));
   await p.goto('/results/'+id);
   await expect(p.getByText(update,{exact:false}).first()).toBeVisible();
   await expect(p.getByText(initial,{exact:false}).first()).toBeVisible();
   if(te)await expect(p.getByText(cases[0].update,{exact:false})).toHaveCount(0);
   await logout(p); await context.close();
 }
 const other=await browser.newPage({baseURL:process.env.PLAYWRIGHT_BASE_URL||'http://localhost'});
 try{
   await register(other);
   for(const c of cases){
     const status=await other.evaluate(async id=>{
       const r=await fetch('/api/health-assessments/'+id,{headers:{Authorization:'Bearer '+sessionStorage.getItem('vetassist.access')}});return r.status;
     },c.id);
     expect([403,404]).toContain(status);
   }
 }finally{await other.close()}
});

test('guest follow-up can escalate an emergency without signing in',async({page:p})=>{
 await p.goto('/');
 await p.locator('#home-description').fill('Synthetic cow has an occasional mild cough.');
 const created=response(p,'/api/guest/health-cases');
 await p.getByRole('button',{name:'Get Health Assistance'}).click();
 expect((await created).status()).toBe(201);
 await expect(p).toHaveURL(/\/guest-cases\//);
 await p.getByLabel('Add an observation').fill('Synthetic cow is struggling to breathe.');
 const updated=p.waitForResponse(r=>new URL(r.url()).pathname.endsWith('/messages')&&r.request().method()==='POST');
 await p.getByRole('button',{name:'Add observation'}).click();
 const r=await updated;expect(r.ok()).toBeTruthy();
 expect((await r.json()).emergency).toBeTruthy();
 await expect(p.getByRole('alert').first()).toBeVisible();
});
