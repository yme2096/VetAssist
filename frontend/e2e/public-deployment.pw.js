import { test, expect } from '@playwright/test';

const base = process.env.PUBLIC_DEMO_URL || 'https://vetassist-rc-site.onrender.com';
const suffix = Date.now();
const account = {
  name: `Synthetic farmer ${suffix}`,
  email: `public-demo-${suffix}@example.test`,
  password: `QArun-${suffix}-VeryLong!9`,
};

test('public demo blocks direct farmer registration without synthetic-data acknowledgement', async ({ page, request }) => {
  await page.goto(base);
  await expect(page.getByText('Restricted demonstration only.')).toBeVisible();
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
  page.on('request', r => { if (r.url().includes('/api/')) console.log('PUBLIC request', r.method(), r.url()); });
  page.on('response', r => { if (r.url().includes('/api/')) console.log('PUBLIC response', r.status(), r.url()); });
  const home = await page.goto(base);
  console.log('PUBLIC: home loaded');
  expect(home.status()).toBe(200);
  await expect(page.getByText('Restricted demonstration only.')).toBeVisible();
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

  await page.goto(`${base}/login`);
  await page.getByLabel('Email').fill(account.email);
  await page.getByLabel('Password').fill(account.password);
  await page.getByRole('button', { name: 'Sign in' }).click();
  await expect(page.getByRole('heading', { name: 'Care overview' })).toBeVisible();
  console.log('PUBLIC: farmer login complete');
  await page.getByRole('link', { name: 'My farm' }).click();
  await page.getByLabel('Farm name').fill(`Synthetic demo farm ${suffix}`);
  await page.getByLabel('Village').fill('Synthetic village');
  await page.getByLabel('District').fill('Synthetic district');
  await page.getByRole('button', { name: 'Save farm profile' }).click();
  await expect(page.getByText('Farm profile saved.')).toBeVisible();

  await page.getByRole('link', { name: 'Animals', exact: true }).click();
  await page.getByLabel('Name or ID').fill(`Synthetic animal ${suffix}`);
  await page.getByRole('button', { name: 'Add animal' }).click();
  const animal = page.locator('article.record').filter({ hasText: `Synthetic animal ${suffix}` });
  await expect(animal).toBeVisible();
  await page.reload();
  await expect(page.locator('article.record').filter({ hasText: `Synthetic animal ${suffix}` })).toBeVisible();
  console.log('PUBLIC: animal survives page reload');

  await page.getByRole('link', { name: 'Check Animal Health', exact: true }).click();
  await page.locator('header select').selectOption('te');
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByLabel('Describe anything else you notice').fill('జంతువుకు దగ్గు ఉంది');
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  const teluguAssessment = page.waitForResponse(r => r.url().includes('/api/health-assessments') && r.request().method() === 'POST');
  await page.getByRole('button', { name: 'Get guidance' }).click();
  const assessment = await teluguAssessment;
  expect([200, 201]).toContain(assessment.status());
  expect(assessment.request().postDataJSON().language).toBe('te');
  await expect(page.getByText('Demo guidance only.')).toBeVisible();

  await page.locator('header select').selectOption('en');
  await page.getByRole('link', { name: 'Start another check' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByLabel('Difficulty breathing').check();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByLabel('Is breathing normal?').uncheck();
  await page.getByRole('button', { name: 'Get guidance' }).click();
  await expect(page.getByRole('heading', { name: /Emergency warning signs were detected/ })).toBeVisible();
  await page.getByRole('button', { name: 'Request urgent veterinarian contact' }).click();
  await expect(page.getByRole('button', { name: 'Urgent request sent' })).toBeVisible();

  const health = await page.request.get(`${base}/api/health`);
  expect(health.status()).toBe(200);
  expect(await health.json()).toMatchObject({ status: 'UP', database: 'UP' });
});
