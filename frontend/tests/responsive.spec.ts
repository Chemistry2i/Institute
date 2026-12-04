import { test, expect } from '@playwright/test'

for (const route of ['/login', '/admissions/online-application']) {
  test(`${route} has no horizontal page overflow`, async ({ page }) => {
    await page.goto(route)
    await expect(page.locator('body')).toBeVisible()
    const width = await page.evaluate(() => document.documentElement.scrollWidth)
    expect(width).toBeLessThanOrEqual(await page.evaluate(() => window.innerWidth))
  })
}
