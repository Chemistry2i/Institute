import { test, expect } from '@playwright/test'
import { mockAuthenticatedSession } from './authenticated-session'

for (const route of ['/login', '/admissions/online-application']) {
  test(`${route} has no horizontal page overflow`, async ({ page }) => {
    await page.goto(route)
    await expect(page.locator('body')).toBeVisible()
    const width = await page.evaluate(() => document.documentElement.scrollWidth)
    expect(width).toBeLessThanOrEqual(await page.evaluate(() => window.innerWidth))
  })
}

test('authenticated academic workspace remains usable at narrow width', async ({ page }) => {
  await mockAuthenticatedSession(page)
  await page.setViewportSize({ width: 375, height: 812 })
  await page.goto('/academics/institutions')
  await expect(page.getByText('Add campus', { exact: true })).toBeVisible()
  await expect(page.locator('.institution-details')).toContainText('Example U')

  const menuButton = page.getByRole('button', { name: 'Open navigation' })
  await expect(menuButton).toBeVisible()
  await menuButton.click()
  await expect(page.getByRole('button', { name: 'Close navigation' })).toBeVisible()
  const width = await page.evaluate(() => document.documentElement.scrollWidth)
  expect(width).toBeLessThanOrEqual(await page.evaluate(() => window.innerWidth))
})
