import {test,expect} from '@playwright/test';

// The API is explicitly mocked: layout and interactions, not medical/provider validation.
for(const language of ['en','te']){
 test(`workspace layout and guest conversation (${language})`,async({page})=>{
  const te=language==='te';
  let current, sent=0;
  await page.addInitScript(l=>localStorage.setItem('vetassist-language',l),language);
  await page.route('**/api/**',async route=>{
   const path=new URL(route.request().url()).pathname, method=route.request().method();
   const json=(body,status=200)=>route.fulfill({status,json:body,headers:{'Access-Control-Allow-Origin':'*','Access-Control-Allow-Headers':'*','Access-Control-Allow-Methods':'GET,POST,PATCH,OPTIONS'}});
   if(method==='OPTIONS')return json({});
   if(path.endsWith('/health/ready'))return json({status:'UP'});
   if(path.endsWith('/guest/health-cases')&&method==='POST'){
    const a=route.request().postDataJSON().assessment;
    const urgent=a.description.includes('bloated')||a.description.includes('ఉబ్బింది');
    current={id:'12345678-1234-1234-1234-123456789abc',sessionToken:'synthetic-test-only',assessment:a,emergency:urgent,messages:[{sender:'FARMER',body:a.description}],result:{serviceMode:urgent?'EMERGENCY_RULES':'GROQ_OBSERVATIONS',riskLevel:urgent?'EMERGENCY':'MODERATE',summary:urgent?(te?'వెంటనే పశువైద్యుడిని సంప్రదించండి.':'Contact a veterinarian now; do not wait for AI.'):(te?'మీరు తెలిపిన వివరాలు నమోదు అయ్యాయి.':'Your observations were recorded. A veterinarian can assess the cause.'),triggerKeys:urgent?['BLOAT']:[],triggeredObservations:urgent?[te?'పొట్ట ఉబ్బడం':'Abdominal swelling or suspected bloat']:[],observationsToTellVeterinarian:[a.description],followUpQuestions:[te?'ఇది ఎప్పుడు మొదలైంది?':'When did it begin?']}};
    return json(current,201);
   }
   if(path.endsWith('/messages')&&method==='POST'){
    sent++;current.messages.push({sender:'FARMER',body:route.request().postDataJSON().message},{sender:'ASSISTANT',body:te?'మీ కొత్త వివరాలు నమోదు అయ్యాయి.':'Your update was recorded.'});return json(current);
   }
   if(path.endsWith('/reviewed-precautions'))return json({recommendations:[]});
   if(path.includes('/guest/health-cases/'))return json(current);
   return json([]);
  });
  const errors=[];page.on('pageerror',e=>errors.push(e.message));
  const checkWidths=async(label)=>{
   for(const width of [1440,1024,768,390,360]){
    await page.setViewportSize({width,height:900});
    expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),`${language} ${label} overflow at ${width}`).toBeTruthy();
    if(process.env.UI_SCREENSHOTS&&(width===1440||width===390))await page.screenshot({path:`${process.env.UI_SCREENSHOTS}/${label}-${language}-${width}.png`,fullPage:true});
   }
  };
  await page.goto('/');await expect(page.locator('#home-description')).toBeVisible();
  await checkWidths('home');
  await page.getByRole('button',{name:'Open navigation'}).click();
  await expect(page.getByRole('navigation',{name:'Main navigation'})).toBeVisible();
  await page.getByRole('button',{name:'Close navigation'}).click();
  await page.setViewportSize({width:1440,height:900});
  await page.locator('#home-description').fill(te?'పరీక్ష ఆవు పొట్ట ఉబ్బింది':'Synthetic cow has a bloated stomach');
  await expect(page.getByRole('alert')).toBeVisible();
  await page.locator('.composer-send button').click();
  await expect(page.locator('.case-emergency')).toBeVisible();
  await expect(page.locator('.case-emergency')).toHaveCount(1);
  await expect(page.locator('a[href="tel:1962"]')).toHaveCount(1);
  await expect(page.locator('.urgent-guidance')).toContainText(te?'ఆమోదం':'clinically approved');
  await checkWidths('emergency');
  await page.locator('#guest-followup-input').fill(te?'ఇప్పుడు ఎలా ఉంది?':'What should I do?');
  await page.locator('.guest-followup .chat-submit').click();
  const reply=te?'మీ కొత్త వివరాలు నమోదు అయ్యాయి.':'Your update was recorded.';
  await expect(page.getByText(reply,{exact:true})).toBeVisible();
  expect(sent).toBe(1);
  await page.reload();await expect(page.getByText(reply,{exact:true})).toBeVisible();
  await page.goto('/');
  await page.locator('#home-description').fill(te?'పరీక్ష ఆవుకు అప్పుడప్పుడు దగ్గు':'Synthetic cow eating less but breathing normally');
  await page.locator('.composer-send button').click();
  await expect(page.locator('.guest-gate')).toBeVisible();
  await expect(page.locator('.case-details').first()).not.toHaveAttribute('open','');
  await page.locator('.case-details').first().locator('summary').click();
  await expect(page.locator('.case-details').first()).toHaveAttribute('open','');
  await page.locator('.case-details').first().locator('summary').click();
  await checkWidths('routine');
  expect(errors).toEqual([]);
 });
}
