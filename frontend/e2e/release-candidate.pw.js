import { test, expect } from '@playwright/test';
import { createHmac, randomBytes } from 'node:crypto';

const suffix = `${Date.now()}-${randomBytes(4).toString('hex')}`;
const qaPassword = `QA-${randomBytes(24).toString('base64url')}!9Aa`;
const farmer = { name: `QA Farmer ${suffix}`, email: `farmer-${suffix}@example.test`, password: qaPassword };
const veterinarian = { name: `QA Veterinarian ${suffix}`, email: `vet-${suffix}@example.test`, password: qaPassword };
const admin = { email: process.env.E2E_ADMIN_EMAIL, password: process.env.E2E_ADMIN_PASSWORD };
const jwtSecret = process.env.E2E_JWT_SECRET;
if (!admin.email || !admin.password || !jwtSecret) {
  throw new Error('Set E2E_ADMIN_EMAIL, E2E_ADMIN_PASSWORD, and E2E_JWT_SECRET for the disposable browser test stack.');
}
function expiredAccessToken(email) {
  const enc = value => Buffer.from(JSON.stringify(value)).toString('base64url');
  const now = Math.floor(Date.now() / 1000);
  const input = `${enc({ alg: 'HS256', typ: 'JWT' })}.${enc({ sub: email, role: 'FARMER', iat: now - 120, exp: now - 60 })}`;
  return `${input}.${createHmac('sha256', jwtSecret).update(input).digest('base64url')}`;
}

async function register(page, account, route = '/register') {
  await page.goto(route);
  await page.getByLabel('Full name').fill(account.name);
  await page.getByLabel('Email').fill(account.email);
  await page.getByLabel('Mobile number').fill('+15550102');
  await page.getByLabel('Password').fill(account.password);
  const demoConsent = page.getByRole('checkbox', { name: /synthetic test details only/i });
  if (await demoConsent.count()) await demoConsent.check();
  const registration = page.waitForResponse(response => response.url().includes('/api/auth/register/') && response.request().method() === 'POST');
  await page.getByRole('button', { name: 'Create account' }).click();
  const response = await registration;
  expect([200, 201], await response.text()).toContain(response.status());
}

async function login(page, account) {
  await page.goto('/login');
  await page.getByLabel('Email').fill(account.email);
  await page.getByLabel('Password').fill(account.password);
  await page.getByRole('button', { name: 'Sign in' }).click();
}

test('restricted demo shows the synthetic-data notice and rejects direct registration without acknowledgement', async ({ page, request }) => {
  await page.goto('/');
  await expect(page.getByText('Restricted demonstration only.')).toBeVisible();
  await page.goto('/register');
  await expect(page.getByRole('checkbox', { name: /synthetic test details only/i })).toBeVisible();
  const response = await request.post('/api/auth/register/farmer', { data: {
    fullName: 'Unacknowledged synthetic farmer',
    email: `unacknowledged-${Date.now()}@example.test`,
    phone: '+15550103',
    password: qaPassword,
  }});
  expect(response.status()).toBe(400);
  expect(await response.json()).toMatchObject({ message: expect.stringContaining('synthetic test information only') });
});

test('farmer, verified veterinarian and admin release-candidate journey', async ({ browser }) => {
  const farmerContext = await browser.newContext({ viewport: { width: 1440, height: 1000 } });
  const vetContext = await browser.newContext({ viewport: { width: 1440, height: 1000 } });
  const adminContext = await browser.newContext({ viewport: { width: 1440, height: 1000 } });
  const farmerPage = await farmerContext.newPage();
  const vetPage = await vetContext.newPage();
  const adminPage = await adminContext.newPage();

  try {
    await register(vetPage, veterinarian, '/register/veterinarian');
    await expect(vetPage.getByRole('heading', { name: 'Professional verification' })).toBeVisible();
    await vetPage.getByLabel('Professional license number').fill(`RC-${suffix}`);
    await vetPage.getByLabel('Practice address').fill('Release Candidate Clinic, Vijayawada');
    await vetPage.locator('input[type=file]').setInputFiles({
      name: 'credential.pdf', mimeType: 'application/pdf', buffer: Buffer.from('%PDF-1.4\nVetAssist RC test credential\n'),
    });
    const credentialSubmission = vetPage.waitForResponse(response => response.url().includes('/api/veterinarian/credentials') && response.request().method() === 'POST');
    await vetPage.getByRole('button', { name: 'Submit for review' }).click();
    expect((await credentialSubmission).status()).toBe(200);
    await expect(vetPage.getByText('Current status:')).toContainText('PENDING');
    await vetPage.reload();
    await expect(vetPage.getByRole('heading', { name: 'Professional verification' })).toBeVisible();

    await login(adminPage, admin);
    await expect(adminPage.getByRole('heading', { name: 'Veterinarian credential review' })).toBeVisible();
    await adminPage.reload();
    await expect(adminPage.getByRole('heading', { name: 'Veterinarian credential review' })).toBeVisible();
    const vetCard = adminPage.locator('article.card').filter({ hasText: veterinarian.email });
    await expect(vetCard).toBeVisible();
    await vetCard.getByRole('button', { name: 'Approve' }).click();
    await expect(vetCard).toContainText('VERIFIED');

    await register(farmerPage, farmer);
    await expect(farmerPage.getByRole('heading', { name: 'Care overview' })).toBeVisible();
    await farmerPage.reload();
    await expect(farmerPage.getByRole('heading', { name: 'Care overview' })).toBeVisible();
    const farmerTokens = await farmerPage.evaluate(() => ({ access: sessionStorage.getItem('vetassist.access'), refresh: sessionStorage.getItem('vetassist.refresh') }));
    const secondFarmerTab = await farmerContext.newPage();
    await secondFarmerTab.addInitScript(tokens => { sessionStorage.setItem('vetassist.access', tokens.access); sessionStorage.setItem('vetassist.refresh', tokens.refresh); }, farmerTokens);
    const tabRefreshResponses = [];
    for (const page of [farmerPage, secondFarmerTab]) page.on('response', response => { if (response.url().includes('/auth/refresh')) tabRefreshResponses.push({ status: response.status(), url: response.url() }); });
    await Promise.all([farmerPage.reload(), secondFarmerTab.goto('/dashboard')]);
    await expect(farmerPage.getByRole('heading', { name: 'Care overview' })).toBeVisible();
    await expect(secondFarmerTab.getByRole('heading', { name: 'Care overview' })).toBeVisible();
    expect(tabRefreshResponses.filter(response => response.status === 200)).toHaveLength(1);
    await farmerPage.evaluate(token => sessionStorage.setItem('vetassist.access', token), expiredAccessToken(farmer.email));
    await farmerPage.reload();
    await expect(farmerPage.getByRole('heading', { name: 'Care overview' })).toBeVisible();
    await farmerPage.getByRole('button', { name: 'Sign out' }).first().click();
    await expect(farmerPage).toHaveURL(/login/);
    await login(farmerPage, farmer);
    await expect(farmerPage.getByRole('heading', { name: 'Care overview' })).toBeVisible();
    await farmerPage.getByRole('link', { name: 'My farm' }).click();
    await farmerPage.getByLabel('Farm name').fill(`RC Farm ${suffix}`);
    await farmerPage.getByLabel('Village').fill('Test Village');
    await farmerPage.getByLabel('District').fill('Krishna');
    await farmerPage.getByRole('button', { name: 'Save farm profile' }).click();
    await expect(farmerPage.getByText('Farm profile saved.')).toBeVisible();
    await farmerPage.getByRole('link', { name: 'Animals', exact: true }).click();
    await farmerPage.getByLabel('Name or ID').fill(`Lakshmi-${suffix}`);
    await farmerPage.getByRole('button', { name: 'Add animal' }).click();
    const animalCard = farmerPage.locator('article.record').filter({ hasText: `Lakshmi-${suffix}` });
    await expect(animalCard).toBeVisible();
    await farmerPage.evaluate(token => sessionStorage.setItem('vetassist.access', token), expiredAccessToken(farmer.email));
    const apiRefreshStatuses = [];
    farmerPage.on('response', response => { if (response.url().includes('/auth/refresh')) apiRefreshStatuses.push(response.status()); });
    await farmerPage.getByRole('link', { name: 'Dashboard', exact: true }).click();
    await expect(farmerPage.getByRole('heading', { name: 'Care overview' })).toBeVisible();
    await expect.poll(() => apiRefreshStatuses.length).toBe(1);
    expect(apiRefreshStatuses).toEqual([200]);

    await farmerPage.getByRole('link', { name: 'Check Animal Health', exact: true }).click();
    await expect(farmerPage.getByRole('heading', { name: 'Tell us what you observe' })).toBeVisible();
    const animalSelect = farmerPage.getByLabel('Link an existing animal record (optional)');
    await expect(animalSelect).toContainText(`Lakshmi-${suffix}`);
    await animalSelect.selectOption({ label: `Lakshmi-${suffix}` });
    await farmerPage.getByRole('button', { name: 'Continue' }).click();
    await farmerPage.getByLabel('Cough').check();
    await farmerPage.getByRole('button', { name: 'Continue' }).click();
    await farmerPage.getByRole('button', { name: 'Continue' }).click();
    const englishAssessment = farmerPage.waitForResponse(r => r.url().includes('/api/health-assessments') && r.request().method() === 'POST');
    await farmerPage.getByRole('button', { name: 'Get guidance' }).click();
    expect((await (await englishAssessment).request().postDataJSON()).language).toBe('en');
    await expect(farmerPage.getByText(/Risk level/i)).toBeVisible();
    await expect(farmerPage.getByText('Demo guidance only.')).toBeVisible();

    await farmerPage.getByRole('link', { name: 'Start another check' }).click();
    await farmerPage.locator('header select').selectOption('te');
    await farmerPage.getByRole('button', { name: 'Continue' }).click();
    await farmerPage.getByLabel('Describe anything else you notice').fill('జంతువుకు దగ్గు ఉంది');
    await farmerPage.getByRole('button', { name: 'Continue' }).click();
    await farmerPage.getByRole('button', { name: 'Continue' }).click();
    const teluguAssessment = farmerPage.waitForResponse(r => r.url().includes('/api/health-assessments') && r.request().method() === 'POST');
    await farmerPage.getByRole('button', { name: 'Get guidance' }).click();
    expect((await (await teluguAssessment).request().postDataJSON()).language).toBe('te');
    await farmerPage.locator('header select').selectOption('en');

    await farmerPage.getByRole('link', { name: 'Start another check' }).click();
    await farmerPage.getByRole('button', { name: 'Continue' }).click();
    await farmerPage.getByLabel('Difficulty breathing').check();
    await farmerPage.getByRole('button', { name: 'Continue' }).click();
    await farmerPage.getByRole('button', { name: 'Continue' }).click();
    await farmerPage.getByLabel('Is breathing normal?').uncheck();
    await farmerPage.getByRole('button', { name: 'Get guidance' }).click();
    await expect(farmerPage.getByRole('heading', { name: /Emergency warning signs were detected/ })).toBeVisible();
    await farmerPage.getByRole('button', { name: 'Request urgent veterinarian contact' }).click();
    await expect(farmerPage.getByRole('button', { name: 'Urgent request sent' })).toBeVisible();

    await farmerPage.getByRole('link', { name: 'Open reviewed veterinarian directory' }).click();
    await farmerPage.context().grantPermissions(['geolocation']);
    await farmerPage.context().setGeolocation({ latitude: 17.385, longitude: 78.4867 });
    await farmerPage.getByRole('button', { name: 'Use my location' }).click();
    await expect.poll(async () =>
      (await farmerPage.locator('.vet-list article').count()) > 0 ||
      (await farmerPage.getByRole('status').count()) > 0,
    ).toBe(true);

    await farmerPage.getByRole('link', { name: 'Consultations', exact: true }).click();
    await farmerPage.getByLabel('Animal').selectOption({ label: `Lakshmi-${suffix}` });
    await farmerPage.getByLabel('Subject').fill(`RC consult ${suffix}`);
    await farmerPage.getByLabel('What do you need help with?').fill('Please review the recorded cough observations.');
    await farmerPage.getByRole('button', { name: 'Send request' }).click();
    await expect(farmerPage.getByText(`RC consult ${suffix} · REQUESTED`)).toBeVisible();
    await vetPage.getByRole('button', { name: 'Sign out' }).first().click();
    await expect(vetPage).toHaveURL(/login/);
    await login(vetPage, veterinarian);
    await vetPage.getByRole('link', { name: 'Consultations', exact: true }).click();
    await expect(vetPage.getByRole('heading', { name: 'Consultation requests' })).toBeVisible();
    let requestCard = vetPage.locator('article.card').filter({ hasText: `RC consult ${suffix}` });
    await requestCard.getByRole('button', { name: 'Accept' }).click();
    await expect(vetPage.getByText(`RC consult ${suffix} · ACCEPTED`)).toBeVisible();
    await farmerPage.getByRole('link', { name: 'Dashboard', exact: true }).click();
    await farmerPage.getByRole('link', { name: 'Consultations', exact: true }).click();
    let farmerConsult = farmerPage.locator('article.card').filter({ hasText: `RC consult ${suffix}` });
    await farmerConsult.getByRole('button', { name: new RegExp(`RC consult ${suffix}`) }).click();
    await expect(farmerPage.getByRole('heading', { name: 'Audio and video consultation' })).toHaveCount(0);
    await farmerPage.getByLabel('Message').fill(`Farmer note ${suffix}`);
    await farmerPage.getByRole('button', { name: 'Send', exact: true }).click();
    await expect(farmerPage.getByText(`Farmer note ${suffix}`)).toBeVisible();
    await farmerPage.getByRole('link', { name: 'Dashboard', exact: true }).click();
    await farmerPage.getByRole('link', { name: 'Consultations', exact: true }).click();
    await expect(farmerPage.getByText(`Farmer note ${suffix}`)).toBeVisible();

    requestCard = vetPage.locator('article.card').filter({ hasText: `RC consult ${suffix}` });
    await requestCard.getByRole('button', { name: new RegExp(`RC consult ${suffix}`) }).click();
    await vetPage.getByLabel('Medicine name').fill('Veterinarian supplied label');
    await vetPage.getByLabel('Dose instruction').fill('As directed by the attending veterinarian');
    await vetPage.getByLabel('Route').fill('As directed');
    await vetPage.getByLabel('Frequency').fill('As directed');
    await vetPage.getByLabel('Duration').fill('As directed');
    await vetPage.getByLabel('Milk withdrawal (days)').fill('7');
    await vetPage.getByLabel('Meat withdrawal (days)').fill('21');
    await vetPage.getByRole('button', { name: 'Issue prescription' }).click();
    await expect(vetPage.getByText(/Withdrawal: milk 7 days; meat 21 days/)).toBeVisible();
    await expect(vetPage.getByRole('button', { name: 'Download prescription PDF' })).toBeVisible();
    const [prescriptionDownload] = await Promise.all([
      vetPage.waitForEvent('download'),
      vetPage.getByRole('button', { name: 'Download prescription PDF' }).click(),
    ]);
    expect(prescriptionDownload.suggestedFilename()).toMatch(/\.pdf$/i);
    await farmerPage.getByRole('link', { name: 'Animals', exact: true }).click();
    await farmerPage.locator('article.record').filter({ hasText: `Lakshmi-${suffix}` }).getByRole('link', { name: 'Medical timeline' }).click();
    await expect(farmerPage.getByText('Veterinarian prescription')).toBeVisible();
    await expect(farmerPage.getByText('Health assessment')).toBeVisible();

    await farmerPage.getByRole('link', { name: 'Dashboard', exact: true }).click();
    await farmerPage.getByRole('link', { name: 'Preventive Care' }).click();
    const careForm = farmerPage.locator('form').filter({ has: farmerPage.getByRole('heading', { name: 'Schedule care' }) });
    await careForm.getByLabel('Animal').selectOption({ label: `Lakshmi-${suffix}` });
    const futureDate = new Date(Date.now() + 86400000).toISOString().slice(0, 16);
    await careForm.getByLabel('Care name').fill(`RC vaccination ${suffix}`);
    await careForm.getByLabel('Date and time').fill(futureDate);
    await careForm.getByRole('button', { name: 'Save care reminder' }).click();
    await expect(farmerPage.getByText(`RC vaccination ${suffix}`)).toBeVisible();
    await careForm.getByLabel('Animal').selectOption({ label: `Lakshmi-${suffix}` });
    await careForm.getByLabel('Type').selectOption('DEWORMING');
    await careForm.getByLabel('Care name').fill(`RC deworming ${suffix}`);
    await careForm.getByLabel('Date and time').fill(futureDate);
    await careForm.getByRole('button', { name: 'Save care reminder' }).click();
    await expect(farmerPage.getByText(`RC deworming ${suffix}`)).toBeVisible();

    await adminPage.getByRole('link', { name: /Open platform management/ }).click();
    // Email is also present in the account-action outbox card after registration.
    // Anchor the account controls to its exact user-name heading.
    const userCard = adminPage.locator('article.card').filter({
      has: adminPage.getByRole('heading', { name: farmer.name, exact: true }),
    });
    await expect(userCard).toBeVisible();
    adminPage.once('dialog', dialog => dialog.accept());
    await userCard.getByRole('button', { name: 'Suspend account' }).click();
    await expect(userCard).toContainText('Suspended');
    adminPage.once('dialog', dialog => dialog.accept());
    await userCard.getByRole('button', { name: 'Activate account' }).click();
    await expect(userCard).toContainText('Active');

    await farmerPage.setViewportSize({ width: 390, height: 844 });
    await farmerPage.getByRole('link', { name: 'Dashboard', exact: true }).click();
    await expect(farmerPage.getByRole('heading', { name: 'Care overview' })).toBeVisible();
    expect(await farmerPage.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
  } finally {
    await Promise.all([farmerContext.close(), vetContext.close(), adminContext.close()]);
  }
});

test('non-admin is redirected from admin UI and location denial is handled on mobile', async ({ browser }) => {
  const context = await browser.newContext({ viewport: { width: 390, height: 844 } });
  const page = await context.newPage();
  try {
    await page.addInitScript(() => {
      Object.defineProperty(navigator, 'geolocation', {
        configurable: true,
        value: { getCurrentPosition: (_success, failure) => failure({ code: 1, message: 'Permission denied' }) },
      });
    });
    await page.goto('/admin/management');
    await expect(page).toHaveURL(/login/);
    await page.goto('/vets');
    await page.getByRole('button', { name: 'Use my location' }).click();
    await expect(page.getByText(/Location permission was denied|Location is not supported/)).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
  } finally {
    await context.close();
  }
});

test('farmer-entered XSS and SQL-like values remain inert data', async ({ browser }) => {
  const context = await browser.newContext({ viewport: { width: 1280, height: 900 } });
  const page = await context.newPage();
  const account = { name: `Injection QA ${suffix}`, email: `injection-${suffix}@example.test`, password: qaPassword };
  const injectedName = `<img src=x onerror="window.__vetassistXss=1">`;
  try {
    await register(page, account);
    await page.getByRole('link', { name: 'Animals', exact: true }).click();
    await page.getByLabel('Name or ID').fill(injectedName);
    await page.getByLabel('Notes').fill("'); DROP TABLE animal;--");
    await page.getByRole('button', { name: 'Add animal' }).click();
    await expect(page.getByText(injectedName, { exact: true })).toBeVisible();
    expect(await page.locator('img[src="x"]').count()).toBe(0);
    expect(await page.evaluate(() => window.__vetassistXss || false)).toBe(false);
    await page.getByLabel('Name or ID').fill(`Safe follow-up ${suffix}`);
    await page.getByRole('button', { name: 'Add animal' }).click();
    await expect(page.getByText(`Safe follow-up ${suffix}`, { exact: true })).toBeVisible();
  } finally {
    await context.close();
  }
});
