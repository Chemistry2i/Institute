import { test, expect } from '@playwright/test'

test('login layout is responsive', async ({ page }) => {
  await page.goto('/login')
  await expect(page.locator('body')).toBeVisible()
  const width = await page.evaluate(() => document.documentElement.scrollWidth)
  expect(width).toBeLessThanOrEqual(await page.evaluate(() => window.innerWidth))
})
