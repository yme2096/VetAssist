import {selectPageLanguage} from './language-helper';
import {test,expect} from '@playwright/test';

for(const sample of [
 {name:'reported English phrase',text:'my cow is not takign breathing',language:'en',width:1440},
 {name:'Telugu',text:'నా ఆవు ఊపిరి తీసుకోవడం లేదు',language:'te',width:390},
 {name:'romanized Telugu',text:'Oopiri adatledu',language:'en',width:360},
 {name:'mixed language',text:'My cow కి శ్వాస తీసుకోవడం లేదు',language:'te',width:390}
]){
 test('guest emergency: '+sample.name,async({page})=>{
   await page.setViewportSize({width:sample.width,height:850});
   await page.goto('/');
   await selectPageLanguage(page,sample.language);
   await page.locator('#home-description').fill(sample.text);
   await expect(page.getByRole('alert').first()).toBeVisible();
   const response=page.waitForResponse(r=>new URL(r.url()).pathname==='/api/guest/health-cases'&&r.request().method()==='POST',{timeout:90000});
   await page.getByRole('button',{name:sample.language==='te'?'ఆరోగ్య సహాయం పొందండి':'Get Health Assistance'}).click();
   const r=await response;
   expect(r.request().postDataJSON().allowAiProcessing).toBe(false);
   const body=await r.json();
   expect(body.emergency).toBe(true);
   expect(body.result.riskLevel).toBe('EMERGENCY');
   expect(body.result.serviceMode).toBe('EMERGENCY_RULES');
   expect(body.result.triggerKeys).toContain('BREATHING');
   console.log(sample.name,body.result.riskLevel,body.result.serviceMode,body.result.triggerKeys.join(','));
   await expect(page.getByRole('heading',{name:sample.language==='te'?'అత్యవసర సూచన':'Emergency warning'})).toBeVisible();
   await expect(page.getByRole('heading',{name:sample.language==='te'?'అత్యవసర సహాయం ఏర్పాటు చేయండి':'Arrange urgent help'})).toBeVisible();
   await expect(page.locator('a[href="tel:1962"]')).toBeVisible();
   await expect(page.locator('.guest-gate')).toHaveCount(0);
   if(sample.language==='en'&&sample.width===1440){
     await page.getByLabel('Add a new observation').fill('She is also unable to stand.');
     const update=page.waitForResponse(x=>new URL(x.url()).pathname.endsWith('/messages')&&x.request().method()==='POST');
     await page.getByRole('button',{name:'Add observation'}).click();
     const updated=await (await update).json();
     expect(updated.emergency).toBe(true);
     expect(updated.result.triggerKeys).toContain('STANDING');
     await expect(page.getByText('She is also unable to stand.',{exact:false}).first()).toBeVisible();
   }
 });
}
test('ordinary cough remains non-emergency',async({page})=>{
 await page.goto('/');
 await page.locator('#home-description').fill('Synthetic cow has an occasional mild cough and is breathing normally.');
 await expect(page.getByRole('alert')).toHaveCount(0);
 const response=page.waitForResponse(r=>new URL(r.url()).pathname==='/api/guest/health-cases'&&r.request().method()==='POST',{timeout:90000});
 await page.getByRole('button',{name:'Get Health Assistance'}).click();
 const body=await (await response).json();
 expect(body.emergency).toBe(false);
 expect(body.result.riskLevel).not.toBe('EMERGENCY');
 await expect(page.getByText('Keep this case and continue')).toBeVisible();
});