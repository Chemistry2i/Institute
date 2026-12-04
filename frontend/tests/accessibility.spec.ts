import { test, expect } from '@playwright/test'
import AxeBuilder from '@axe-core/playwright'

for (const route of ['/login', '/admissions/online-application']) {
  test(`${route} has no serious accessibility violations`, async ({ page }) => {
    await page.goto(route)
    await expect(page.locator('body')).toBeVisible()
    const results = await new AxeBuilder({ page }).analyze()
    const serious = results.violations.filter((violation) =>
      violation.impact === 'serious' || violation.impact === 'critical')
    expect(serious).toEqual([])
  })
}

test('login form can be reached and operated by keyboard', async ({ page }) => {
  await page.goto('/login')
  const email = page.getByLabel('Institutional email')
  await email.focus()
  await expect(email).toBeFocused()
  await page.keyboard.press('Tab')
  await expect(page.getByLabel('Password')).toBeFocused()
  await page.keyboard.press('Tab')
  await expect(page.getByRole('button', { name: 'Show password' })).toBeFocused()
})
