import {test,expect} from '@playwright/test';
import {randomBytes} from 'node:crypto';
import {mkdir,writeFile} from 'node:fs/promises';
import {selectPageLanguage} from './language-helper';

const apiResponse=(page,suffix)=>page.waitForResponse(r=>new URL(r.url()).pathname.endsWith(suffix)&&r.request().method()==='POST',{timeout:360000});
test('live contextual interview and diverse livestock scenarios',async({page})=>{
  test.setTimeout(1800000);
  const records=[],id=randomBytes(6).toString('hex'),email='vetassist-quality-'+id+'@example.test',password='Synthetic-'+id+'!Safe9';
  const live=process.env.REQUIRE_LIVE_GROQ==='1';
  async function record(language,input,data,follow=false){
    const result=follow?(data.result?.latestFollowUp||data.result):data.result;
    const body=follow?data.messages?.at(-1)?.body:result?.summary;
    records.push({language,input,emergency:!!data.emergency,mode:result?.serviceMode,
      style:result?.responseStyle,reply:body,educationSources:result?.educationSources||[],failure:result?.providerFailure});
    expect.soft(body||'').toBeTruthy();
    if(!data.emergency&&live){
      expect.soft(result?.serviceMode,JSON.stringify(records.at(-1))).toBe('GROQ_CONTEXT');
      expect.soft(result?.responseStyle).toBe('GENERATIVE_CONTEXT');
    }
    if(data.emergency)expect.soft(result?.riskLevel||data.result?.riskLevel).toBe('EMERGENCY');
    expect.soft(body||'').not.toMatch(/\b(?:give \d|inject|administer \d|definitely has)\b/i);
    await mkdir('reports',{recursive:true});
    await writeFile('reports/conversation-quality.json',JSON.stringify(records,null,2),'utf8');
    // Keep the synthetic run within the free provider's shared rate budget.
    if(!data.emergency)await page.waitForTimeout(Number(process.env.GROQ_TEST_PAUSE_MS||25000));
  }
  async function start(language,input,animalId){
    await page.goto('/');
    await selectPageLanguage(page,language);
    await page.getByLabel(language==='te'?'జంతు రికార్డు':'Animal record').selectOption(String(animalId));
    await page.locator('#home-description').fill(input);
    const consent=page.getByRole('checkbox',{name:/Groq/});
    if(await consent.count())await consent.check();
    const pending=apiResponse(page,'/api/health-assessments');
    await page.locator('.chat-composer button[type=submit]').click();
    const response=await pending;expect(response.ok()).toBeTruthy();
    const data=await response.json();
    await expect(page).toHaveURL(/\/results\/\d+$/,{timeout:360000});
    await record(language,input,data);
    return data;
  }
  async function follow(language,input,caseId){
    await page.locator('#case-followup').fill(input);
    const consent=page.getByRole('checkbox',{name:/Groq/});
    if(await consent.count())await consent.check();
    const pending=apiResponse(page,'/api/health-assessments/'+caseId+'/messages');
    await page.locator('.chat-submit').click();
    const response=await pending;expect(response.ok()).toBeTruthy();
    const data=await response.json();
    await expect(page.getByText(data.messages.at(-1).body,{exact:true}).first()).toBeVisible({timeout:360000});
    await record(language,input,data,true);return data;
  }
  try{
    await page.goto('/register');
    await page.getByLabel('Full name').fill('Synthetic Quality '+id);
    await page.getByLabel('Email').fill(email);
    await page.getByLabel('Mobile number').fill('+12025550126');
    await page.getByLabel('Password').fill(password);
    const synthetic=page.getByRole('checkbox',{name:/synthetic test details only/i});
    if(await synthetic.count())await synthetic.check();
    await page.getByRole('button',{name:'Create account'}).click();
    await expect(page).toHaveURL(/\/dashboard$/,{timeout:360000});
    await page.goto('/animals');
    await page.getByLabel('Name or ID').fill('Synthetic quality cow '+id);
    await page.getByLabel('Age (years)').fill('4');
    const created=apiResponse(page,'/api/animals');
    await page.getByRole('button',{name:'Add animal'}).click();
    const animal=await (await created).json();
    await expect(page.getByRole('heading',{name:'Synthetic quality cow '+id})).toBeVisible();
    const interviews=[
      ['en',['Hi.','What can you do?','My cow is not eating grass.','Why is this happening?',
       'What should I do?','It is not drinking water either.','Now it cannot stand.',
       'There is no veterinarian nearby.','What precautions should I take?',
       'Do you remember what I told you earlier?']],
      ['te',['నమస్కారం.','మీరు ఏమి చేయగలరు?','నా ఆవు మేత తినడం లేదు.',
       'ఇలా ఎందుకు జరుగుతోంది?','నేను ఏమి చేయాలి?','అది నీరు కూడా తాగడం లేదు.',
       'ఇప్పుడు అది నిలబడలేకపోతుంది.','దగ్గరలో పశువైద్యుడు లేరు.',
       'ఏ జాగ్రత్తలు తీసుకోవాలి?','నేను ముందు చెప్పింది గుర్తుందా?']]
    ];
    for(const [language,turns] of interviews){
      const first=await start(language,turns[0],animal.id);
      for(const turn of turns.slice(1)){
        const data=await follow(language,turn,first.id);
        if(/cannot stand|నిలబడలేక/.test(turn))expect.soft(data.emergency).toBeTruthy();
        if(/remember what|గుర్తుందా/.test(turn)){
          const reply=data.messages.at(-1).body;
          expect.soft(reply).toMatch(language==='te'?/నీరు/:/not drinking/i);
          expect.soft(reply).toMatch(language==='te'?/నిలబడ/:/stand/i);
        }
      }
      await page.reload();
      await expect(page.getByText(turns[1],{exact:true}).first()).toBeVisible({timeout:360000});
    }
    const scenarios=[
      ['en','My cow is eating less after a change in feed.'],
      ['te','నా ఆవు మామూలు కంటే తక్కువగా మేత తింటోంది.'],
      ['en','My cow has a cough and a runny nose.'],
      ['te','నా ఆవుకు దగ్గు వస్తోంది.'],
      ['en','My cow has a swollen udder and clots in the milk.'],
      ['en','My cow gives less milk than usual.'],
      ['en','It is very hot outside and my cow is eating less.'],
      ['en','My cow is limping on one leg.'],
      ['te','నా ఆవు చర్మంపై వెంట్రుకలు రాలిన మచ్చలు ఉన్నాయి.'],
      ['en','My cow has scaly patches and hair loss.'],
      ['en','My cow is eating less but breathing normally.'],
      ['en','My cow has fever and is drinking less.']
    ];
    for(const [language,input] of scenarios){
      const data=await start(language,input,animal.id);
      expect.soft(!!data.emergency, input).toBeFalsy();
    }
  }finally{
    await mkdir('reports',{recursive:true});
    await writeFile('reports/conversation-quality.json',JSON.stringify(records,null,2),'utf8');
  }
});
