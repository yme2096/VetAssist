import {test,expect} from '@playwright/test';
import {selectPageLanguage} from './language-helper';
import {randomBytes} from 'node:crypto';

const endpoint=(page,suffix,method='POST')=>page.waitForResponse(r=>
  new URL(r.url()).pathname.endsWith(suffix)&&r.request().method()===method,{timeout:330000});
async function start(page,text,language='en',consent=false,afterRetry=false){
  await page.goto('/');
  await selectPageLanguage(page,language);
  await page.locator('#home-description').fill(text);
  if(consent)await page.getByRole('checkbox',{name:/Groq/}).check();
  const request=afterRetry?page.waitForResponse(r=>new URL(r.url()).pathname.endsWith('/api/guest/health-cases')&&r.request().method()==='POST'&&r.status()===201,{timeout:330000}):endpoint(page,'/api/guest/health-cases');
  await page.locator('.chat-composer button[type=submit]').click();
  const response=await request;expect(response.status()).toBe(201);
  const data=await response.json();
  await expect(page).toHaveURL(/\/guest-cases\//,{timeout:330000});
  return data;
}
async function follow(page,text,language='en'){
  await page.locator('#guest-followup-input').fill(text);
  const request=endpoint(page,'/messages');
  await page.locator('form.guest-followup button[type=submit], form.guest-followup button:not([type])').last().click();
  const response=await request;expect(response.ok()).toBeTruthy();
  const data=await response.json();
  expect(data.messages.at(-1).sender).toBe('ASSISTANT');
  await expect(page.getByText(data.messages.at(-1).body,{exact:false}).first()).toBeVisible();
  return data;
}
test.describe('Contextual health conversations',()=>{
  test.setTimeout(900000);
  test('progressive deterioration escalates before login',async({page})=>{
    let data=await start(page,'My cow is not eating grass.');
    expect(data.emergency).toBe(false);
    data=await follow(page,'What should I do?');
    expect(data.result.conversationIntent).toBe('ACTION');
    expect(data.messages.at(-1).body).not.toBe(data.messages[1].body);
    data=await follow(page,'It is not drinking and cannot stand.');
    expect(data.emergency).toBe(true);expect(data.result.triggerKeys).toContain('STANDING');
    data=await follow(page,'No veterinarian is nearby.');
    expect(data.result.conversationIntent).toBe('NO_VET');
    data=await follow(page,'What precautions should I take?');
    expect(data.result.conversationIntent).toBe('PRECAUTIONS');
    console.log('Deterioration',JSON.stringify(data.messages));
  });
  test('bloat conversation remains emergency',async({page})=>{
    let data=await start(page,"My cow's stomach is swollen.");
    expect(data.emergency).toBe(true);
    for(const message of ['It is struggling to breathe.','The doctor will take time to arrive.','What can I safely do now?']){
      data=await follow(page,message);expect(data.emergency).toBe(true);
    }
    expect(data.result.triggerKeys).toContain('BREATHING');
    console.log('Bloat',JSON.stringify(data.messages));
  });
  test('Telugu emergency and questions',async({page})=>{
    let data=await start(page,'నా ఆవు పొట్ట ఉబ్బింది.','te');
    expect(data.emergency).toBe(true);
    for(const message of ['అది ఊపిరి తీసుకోవడం లేదు.','నేను ఏమి చేయాలి?','ఏ జాగ్రత్తలు తీసుకోవాలి?']){
      data=await follow(page,message,'te');expect(data.emergency).toBe(true);
    }
    expect(data.result.triggerKeys).toContain('BREATHING');
    console.log('Telugu',JSON.stringify(data.messages));
  });
  test('romanized Telugu shows an immediate emergency warning',async({page})=>{
    await page.goto('/');await selectPageLanguage(page,'te');
    await page.locator('#home-description').fill('naa aavu oopiri adatledu');
    await expect(page.getByRole('alert').filter({hasText:'అత్యవసర హెచ్చరిక'})).toBeVisible();
  });
  test('a temporary network failure retries an emergency without losing the message',async({page})=>{
    let attempts=0;
    await page.route('**/api/guest/health-cases',async route=>{
      if(route.request().method()==='POST'&&++attempts===1){
        await route.fulfill({status:503,contentType:'application/json',body:'{"message":"synthetic temporary outage"}'});
      } else await route.continue();
    });
    const data=await start(page,'My cow is not breathing.','en',false,true);
    expect(data.emergency).toBe(true);expect(attempts).toBe(2);
    expect(data.messages[0].body).toContain('My cow is not breathing.');
  });
  test('reported death has no routine questions',async({page})=>{
    await start(page,'My cow is not eating grass.');
    const data=await follow(page,'My cow has died.');
    expect(data.result.conversationIntent).toBe('DEATH_REPORTED');
    expect(data.result.followUpQuestions||[]).toHaveLength(0);
    expect(data.messages.at(-1).body).toMatch(/sorry/i);
  });
  test('consented synthetic English and Telugu AI responses',async({browser})=>{
    for(const [language,text] of [
      ['en','Synthetic cow is eating less but drinking normally.'],
      ['te','పరీక్ష కోసం ఆవు మేత తక్కువగా తింటోంది, నీరు మామూలుగా తాగుతోంది.']
    ]){
      const page=await browser.newPage({baseURL:process.env.PLAYWRIGHT_BASE_URL||'http://localhost'});
      const data=await start(page,text,language,true);
      expect(data.emergency).toBe(false);
      console.log('Consented response',language,JSON.stringify(data.result));
      if(process.env.REQUIRE_LIVE_GROQ==='1')expect.soft(data.result.serviceMode,JSON.stringify(data.result.providerFailure||'')).toBe('GROQ_CONTEXT');
      expect(data.result.summary.length).toBeGreaterThan(10);
      await page.close();
    }
  });
  test('linked routine history and live mode when authorized',async({page})=>{
    const id=randomBytes(6).toString('hex'),email='vetassist-qa-'+id+'@example.test',password='Synthetic-'+id+'!Safe9';
    await page.goto('/register');
    await page.getByLabel('Full name').fill('Synthetic Farmer '+id);
    await page.getByLabel('Email').fill(email);
    await page.getByLabel('Mobile number').fill('+12025550126');
    await page.getByLabel('Password').fill(password);
    const consent=page.getByRole('checkbox',{name:/synthetic test details only/i});
    if(await consent.count())await consent.check();
    await page.getByRole('button',{name:'Create account'}).click();
    await expect(page).toHaveURL(/\/dashboard$/,{timeout:330000});
    await page.getByRole('button',{name:/^Sign out$/}).first().click();
    await expect(page.getByRole('button',{name:/^Sign out$/})).toHaveCount(0,{timeout:90000});
    let data=await start(page,'My cow is eating less but drinking normally.');
    await page.getByRole('link',{name:'Sign in'}).click();
    await page.getByLabel('Email').fill(email);await page.getByLabel('Password').fill(password);
    await page.getByRole('button',{name:'Sign in'}).click();
    await expect(page.getByRole('heading',{name:'Continue this health case'})).toBeVisible({timeout:330000});
    const select=page.getByLabel('Choose an animal');if(await select.count())await select.selectOption('new');
    await page.getByLabel('Animal name or ID').fill('Synthetic Cow '+id);
    await page.getByRole('checkbox',{name:/confirm that this conversation/i}).check();
    const claimed=endpoint(page,'/claim');await page.getByRole('button',{name:'Continue this health case'}).click();
    const assessmentId=(await (await claimed).json()).assessmentId;
    await expect(page).toHaveURL(new RegExp('/results/'+assessmentId+'$'));
    for(const message of ['It started yesterday.','Today it is eating normally again.']){
      await page.getByLabel('Add a new observation or change').fill(message);
      const ai=page.getByRole('checkbox',{name:/Groq/});if(await ai.count())await ai.check();
      const request=endpoint(page,'/api/health-assessments/'+assessmentId+'/messages');
      await page.getByRole('button',{name:'Add observation'}).click();
      const response=await request;expect(response.ok()).toBeTruthy();
      data=await response.json();expect(data.emergency).toBe(false);
      expect(data.messages.some(m=>m.body===message)).toBeTruthy();
      console.log('Routine mode',data.result.latestFollowUp?.serviceMode);
      if(process.env.REQUIRE_LIVE_GROQ==='1')expect(data.result.latestFollowUp?.serviceMode).toBe('GROQ_CONTEXT');
    }
    await page.reload();
    await expect(page.getByText('Today it is eating normally again.',{exact:true}).first()).toBeVisible({timeout:330000});
  });
});
