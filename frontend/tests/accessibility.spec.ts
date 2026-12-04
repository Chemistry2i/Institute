import { test, expect } from '@playwright/test'
import AxeBuilder from '@axe-core/playwright'

test('login page has no serious accessibility violations', async ({ page }) => {
  await page.goto('/login')
  await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
  const results = await new AxeBuilder({ page }).analyze()
  const serious = results.violations.filter((violation) =>
    violation.impact === 'serious' || violation.impact === 'critical')
  expect(serious).toEqual([])
})
