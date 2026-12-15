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
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByLabel('Describe anything else you notice').fill('జంతువుకు దగ్గు ఉంది');
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  const teluguAssessment = page.waitForResponse(r => r.url().includes('/api/health-assessments') && r.request().method() === 'POST');
  await page.getByRole('button', { name: /Get safe guidance|సురక్షిత సూచనలు పొందండి/ }).click();
  const assessment = await teluguAssessment;
  expect([200, 201]).toContain(assessment.status());
  expect(assessment.request().postDataJSON().language).toBe('te');
  const teluguResult = await assessment.json();
  expect(teluguResult.emergency).toBe(false);
  expect(teluguResult.result.serviceMode).toBe('DEMO_RULE_BASED');
  await expect(page.getByText('Restricted demonstration guidance.')).toBeVisible();

  await page.locator('header select').selectOption('en');
  await page.getByRole('link', { name: 'Start another check' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByLabel('Cough').check();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  const englishAssessment = page.waitForResponse(r => r.url().includes('/api/health-assessments') && r.request().method() === 'POST');
  await page.getByRole('button', { name: /Get safe guidance|సురక్షిత సూచనలు పొందండి/ }).click();
  const english = await englishAssessment;
  expect([200, 201]).toContain(english.status());
  expect((await english.json()).result.serviceMode).toBe('DEMO_RULE_BASED');
  await page.getByRole('link', { name: 'Start another check' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByLabel('Difficulty breathing').check();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByLabel('Is breathing normal?').uncheck();
  await page.getByRole('button', { name: 'Continue' }).click();
  const emergencyAssessment = page.waitForResponse(r => r.url().includes('/api/health-assessments') && r.request().method() === 'POST');
  const optionalGuidance = page.waitForResponse(r => r.url().includes('/emergency-explanation') && r.request().method() === 'POST');
  await page.getByRole('button', { name: /Get safe guidance|సురక్షిత సూచనలు పొందండి/ }).click();
  const emergency = await emergencyAssessment;
  expect(emergency.status()).toBe(201);
  const emergencyData = await emergency.json();
  expect(emergencyData.emergency).toBe(true);
  expect(emergencyData.result.serviceMode).toBe('EMERGENCY_RULES');
  expect(emergencyData.result.triggeredObservations).toContain('Breathing difficulty or abnormal breathing');
  await expect(page.getByRole('alert')).toContainText('Emergency warning signs were detected');
  await expect(page.getByText('What triggered this warning')).toBeVisible();
  const optional = await optionalGuidance;
  expect(optional.status()).toBe(200);
  const optionalData = await optional.json();
  expect(optionalData.riskLevel).toBe('EMERGENCY');
  expect(optionalData.serviceMode).toBe('AI_NOT_CONFIGURED');
  expect(optionalData.additionalExplanation).toBeUndefined();
  await page.getByRole('button', { name: 'Request urgent veterinarian contact' }).click();
  await expect(page.getByRole('button', { name: 'Urgent request sent' })).toBeVisible();

  await page.locator('header select').selectOption('te');
  await page.getByRole('link', { name: 'Start another check' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByLabel('Describe anything else you notice').fill('శ్వాస తీసుకోవడం కష్టం');
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('button', { name: 'Continue' }).click();
  const teluguEmergencyResponse = page.waitForResponse(r => r.url().includes('/api/health-assessments') && r.request().method() === 'POST');
  await page.getByRole('button', { name: /Get safe guidance|సురక్షిత సూచనలు పొందండి/ }).click();
  const teluguEmergency = await teluguEmergencyResponse;
  expect(teluguEmergency.status()).toBe(201);
  const teEmergencyData = await teluguEmergency.json();
  expect(teEmergencyData.emergency).toBe(true);
  expect(teEmergencyData.result.language).toBe('te');
  expect(teEmergencyData.result.triggeredObservations).toContain('శ్వాసలో ఇబ్బంది లేదా అసాధారణ శ్వాస');

  const health = await page.request.get(`${base}/api/health`);
  expect(health.status()).toBe(200);
  expect(await health.json()).toMatchObject({ status: 'UP', database: 'UP' });
});

for (const language of ['en', 'te']) {
  test(`guest ${language} emergency assessment remains available without registration and fits mobile layouts`, async ({ page }) => {
    await page.goto(base);
    if (language === 'te') await page.locator('header select').selectOption('te');
    await page.getByRole('link', { name: language === 'te' ? 'జంతు ఆరోగ్యాన్ని తనిఖీ చేయండి' : 'Check Animal Health' }).first().click();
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
