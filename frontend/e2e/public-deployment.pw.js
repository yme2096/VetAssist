import {selectPageLanguage} from './language-helper';
import { test, expect } from '@playwright/test';

const base = process.env.PUBLIC_DEMO_URL || 'https://vetassist-rc-web.onrender.com';
const suffix = Date.now();
const account = {
  name: `Synthetic farmer ${suffix}`,
  email: `public-demo-${suffix}@example.test`,
  password: `QArun-${suffix}-VeryLong!9`,
};

test('public demo blocks direct farmer registration without synthetic-data acknowledgement', async ({ page, request }) => {
  await page.goto(base);
  await expect(page.locator('.demo-banner').getByText('Restricted demo')).toBeVisible();
  const response = await request.post(`${base}/api/auth/register/farmer`, { data: {
    fullName: 'Unacknowledged synthetic farmer',
    email: `unacknowledged-${suffix}@example.test`,
    phone: '+15550103',
    password: account.password,
  } });
  expect(response.status()).toBe(400);
  expect(await response.json()).toMatchObject({ message: expect.stringContaining('synthetic test information only') });
});

test('public restricted demo persists synthetic farmer data and keeps emergency escalation available', async ({ page }) => {
  const home = await page.goto(base);
  console.log('PUBLIC: home loaded');
  expect(home.status()).toBe(200);
  await expect(page.locator('.demo-banner').getByText('Restricted demo')).toBeVisible();
  console.log('PUBLIC: restricted notice visible');
  await page.goto(`${base}/register`);
  console.log('PUBLIC: register route loaded');
  await page.getByLabel('Full name').fill(account.name);
  await page.getByLabel('Email').fill(account.email);
  await page.getByLabel('Mobile number').fill('+15550102');
  await page.getByLabel('Password').fill(account.password);
  await page.getByRole('checkbox', { name: /synthetic test details only/i }).check();
  console.log('PUBLIC: registration fields filled');
  const registerResponse = page.waitForResponse(r => r.url().includes('/api/auth/register/farmer') && r.request().method() === 'POST');
  await page.getByRole('button', { name: 'Create account' }).click();
  console.log('PUBLIC: create account clicked');
  expect([200, 201]).toContain((await registerResponse).status());
  console.log('PUBLIC: registration accepted');
  await expect(page.getByRole('heading', { name: 'Care overview' })).toBeVisible();
  await page.getByRole('button', { name: 'Sign out' }).first().click();
  await expect(page).toHaveURL(/\/login$/);

  await page.goto(`${base}/login`);
  await page.getByLabel('Email').fill(account.email);
  await page.getByLabel('Password').fill(account.password);
  const loginResponse = page.waitForResponse(r => r.url().includes('/api/auth/login') && r.request().method() === 'POST');
  await page.getByRole('button', { name: 'Sign in' }).click();
  expect((await loginResponse).status()).toBe(200);
  await expect(page.getByRole('heading', { name: 'Care overview' })).toBeVisible();
  console.log('PUBLIC: farmer login complete');
  await page.getByRole('link', { name: 'My farm' }).first().click();
  await page.getByLabel('Farm name').fill(`Synthetic demo farm ${suffix}`);
  await page.getByLabel('Village').fill('Synthetic village');
  await page.getByLabel('District').fill('Synthetic district');
  await page.getByRole('button', { name: 'Save farm profile' }).click();
  await expect(page.getByText('Farm profile saved.')).toBeVisible();

  await page.getByRole('link', { name: 'My animals', exact: true }).click();
  await page.getByLabel('Name or ID').fill(`Synthetic animal ${suffix}`);
  await page.getByRole('button', { name: 'Add animal' }).click();
  const animal = page.locator('article.record').filter({ hasText: `Synthetic animal ${suffix}` });
  await expect(animal).toBeVisible();
  await page.reload();
  await expect(page.locator('article.record').filter({ hasText: `Synthetic animal ${suffix}` })).toBeVisible();
  console.log('PUBLIC: animal survives page reload');

  // The public demo is synthetic-only. Never send a real dispatch request here.
  for(const language of ['te','en']){
    for(const urgent of [false,true]){
      await page.goto(base);
      await selectPageLanguage(page,language);
      await expect(page.locator('.chat-context select').first()).toBeVisible();
      const observations=language==='te'?(urgent?'ఆవు పొట్ట బాగా ఉబ్బింది. శ్వాస తీసుకోవడంలో ఇబ్బంది ఉంది':'జంతువుకు దగ్గు ఉంది'):(urgent?'Synthetic cow with severe abdominal swelling and difficulty breathing':'Synthetic cow with an occasional cough');
      await page.locator('#home-description').fill(observations);
      await expect(page.locator('.care-inline-urgent')).toHaveCount(urgent?1:0);
      const response=page.waitForResponse(r=>r.url().endsWith('/api/health-assessments')&&r.request().method()==='POST');
      await page.locator('.composer-send button').click();
      const saved=await response;
      expect(saved.status()).toBe(201);
      expect(saved.request().postDataJSON().language).toBe(language);
      const current=await saved.json();
      expect(current.emergency).toBe(urgent);
      await expect(page.locator('.case-conversation')).toContainText(observations);
      if(!urgent){
        expect(['DEMO_RULE_BASED','AI_CONSENT_REQUIRED','AI_NOT_CONFIGURED']).toContain(current.result.serviceMode);
        continue;
      }
      expect(current.result.serviceMode).toBe('EMERGENCY_RULES');
      expect(current.result.triggeredObservations).toContain(language==='te'?'శ్వాసలో ఇబ్బంది లేదా అసాధారణ శ్వాస':'Breathing difficulty or abnormal breathing');
      await expect(page.locator('.emergency.big')).toBeVisible();
      await expect(page.locator('a[href="tel:1962"]').first()).toBeVisible();
      await expect(page.getByRole('button',{name:/Request urgent veterinarian contact|అత్యవసర పశువైద్య సంప్రదింపును కోరండి/})).toBeVisible();
      await page.getByText(language==='te'?'ఐచ్ఛిక AI సహాయం':'Optional AI assistance',{exact:true}).click();
      const optional=page.waitForResponse(r=>r.url().includes('/emergency-explanation')&&r.request().method()==='POST');
      await page.getByRole('button',{name:/Request AI explanation|AI వివరణ కోరండి/}).click();
      const detail=await optional;
      expect(detail.status()).toBe(200);
      const info=await detail.json();
      expect(info.riskLevel).toBe('EMERGENCY');
      if(info.serviceMode==='GROQ_RAG')expect(info.dataSources.length).toBeGreaterThan(0);
      else {
        expect(['RAG_SOURCES_UNAVAILABLE','AI_NOT_CONFIGURED','AI_PROVIDER_UNAVAILABLE']).toContain(info.serviceMode);
        expect(info.additionalExplanation).toBeUndefined();
      }
      console.log(language,'emergency explanation',info.serviceMode);
    }
  }
  const health = await page.request.get(`${base}/api/health`);
  expect(health.status()).toBe(200);
  expect(await health.json()).toMatchObject({ status: 'UP', database: 'UP' });
});

for (const language of ['en', 'te']) {
  test(`guest ${language} emergency assessment remains available without registration and fits mobile layouts`, async ({ page }) => {
    await page.goto(base);
    if (language === 'te') await page.locator('header select').selectOption('te');
    await page.getByRole('link', { name: language === 'te' ? 'జంతు ఆరోగ్య తనిఖీ' : 'Check animal health' }).first().click();
    const next = page.getByRole('button', { name: /Continue|కొనసాగించ/ });
    await next.click();
    await page.getByLabel(/Difficulty breathing|శ్వాస తీసుకోవడంలో ఇబ్బంది/).check();
    await next.click();
    await next.click();
    await next.click();
    const responsePromise = page.waitForResponse(r => r.url().includes('/api/guest/health-cases') && r.request().method() === 'POST');
    await page.getByRole('button', { name: /Get safe guidance|సురక్షిత సూచనలు పొందండి/ }).click();
    const response = await responsePromise;
    expect(response.status()).toBe(201);
    const result = await response.json();
    expect(result.emergency).toBe(true);
    expect(result.result.serviceMode).toBe('EMERGENCY_RULES');
    expect(result.messages[0].body).toContain(language === 'te' ? 'శ్వాస తీసుకోవడంలో ఇబ్బంది' : 'Difficulty breathing');
    await expect(page.getByRole('alert')).toContainText(/Emergency warning|అత్యవసర/);
    await expect(page.getByRole('heading', { name: /Emergency warning|అత్యవసర సూచన/ })).toHaveCount(1);
    await expect.poll(() => page.evaluate(() => window.scrollY)).toBe(0);
    await expect(page.getByText(/do not wait for this chat|ఈ చాట్ కోసం వేచి ఉండకుండా/).first()).toBeVisible();

    for (const width of [360, 390, 768, 1024, 1440]) {
      await page.setViewportSize({ width, height: 900 });
      await page.waitForTimeout(100);
      await page.evaluate(() => window.scrollTo(0, 0));
      const dimensions = await page.evaluate(() => ({ viewport: document.documentElement.clientWidth, content: document.documentElement.scrollWidth }));
      expect(dimensions.content, `horizontal overflow at ${width}px`).toBeLessThanOrEqual(dimensions.viewport + 1);
      await page.screenshot({ path: `test-results/guest-${language}-${width}.png`, fullPage: true });
    }
    await page.getByLabel(/Add a new observation|కొత్తగా గమనించినది/).fill(language === 'te' ? 'ఇంకా శ్వాసలో ఇబ్బంది ఉంది' : 'Breathing is still difficult');
    await page.getByRole('button', { name: /Add observation|వివరాలు జోడించండి/ }).click();
    await expect(page.getByText(/Your additional observation is noted|మీ అదనపు వివరాలను నమోదు చేశాం/)).toBeVisible();
  });
}

test('repeated guest check is gated but worsening signs bypass the gate',async({page})=>{
 await page.goto(base);
 await page.locator('#home-description').fill('Synthetic goat with lower appetite');
 await page.locator('.chat-context select').last().selectOption('Goat');
 await page.locator('.care-home-form input[type=checkbox]').check();
 const first=page.waitForResponse(r=>r.url().endsWith('/api/guest/health-cases')&&r.request().method()==='POST');
 await page.locator('.composer-send button').click();
 const created=await first;
 expect(created.status()).toBe(201);
 const data=await created.json();
 expect(data.emergency).toBe(false);
 expect(data.registrationRequired).toBe(true);
 console.log('Consented guest check',data.result.serviceMode);
 await expect(page.locator('.guest-gate')).toBeVisible();
 const path=page.url();
 await page.locator('#guest-followup-input').fill('Synthetic update, still eating less');
 await page.locator('.guest-followup button').click();
 await expect(page.getByText(/Sign in or create an account to continue this non-emergency case/)).toBeVisible();
 await page.goto(base);
 await page.locator('#home-description').fill('Synthetic animal with occasional cough');
 const gate=page.waitForResponse(r=>r.url().endsWith('/api/guest/health-cases')&&r.request().method()==='POST');
 await page.locator('.composer-send button').click();
 expect((await gate).status()).toBe(428);
 await expect(page.getByText('Sign in for another routine check')).toBeVisible();
 await page.locator('#home-description').fill('Synthetic severe abdominal swelling and difficulty breathing');
 await expect(page.getByRole('alert')).toContainText('Contact a veterinarian now');
 await page.locator('.composer-send button').click();
 await expect(page.locator('.guest-emergency-title')).toBeVisible();
 await page.goto(path);
 await page.locator('#guest-followup-input').fill('The goat has collapsed');
 await expect(page.locator('.care-inline-urgent')).toBeVisible();
 await page.locator('.guest-followup button').click();
 await expect(page.locator('.guest-emergency-title')).toBeVisible();
 await expect(page.locator('.guest-messages')).toContainText('The goat has collapsed');
});
test('immediate bloat warning and contact link survive an interrupted network',async({page})=>{
 await page.goto(base);
 await page.locator('#home-description').waitFor();
 await page.context().setOffline(true);
 try{
   for(const language of ['en','te']){
     await selectPageLanguage(page,language);
     await page.locator('#home-description').fill(language==='te'?'ఆవు పొట్ట బాగా ఉబ్బింది':'Synthetic swollen left flank');
     await expect(page.locator('.care-inline-urgent')).toBeVisible();
     await expect(page.locator('.care-inline-urgent a[href="tel:1962"]')).toBeVisible();
   }
 }finally{await page.context().setOffline(false)}
});
