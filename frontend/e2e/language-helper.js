export async function selectPageLanguage(page,language){
  const select=page.locator('.language-select select');
  const toggle=page.locator('.menu-toggle');
  const opened=!(await select.isVisible())&&await toggle.isVisible();
  if(opened)await toggle.click();
  await select.selectOption(language);
  if(opened)await toggle.click();
}