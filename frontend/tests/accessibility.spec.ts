import { test, expect } from '@playwright/test'
import AxeBuilder from '@axe-core/playwright'
import { mockAuthenticatedSession } from './authenticated-session'

test('workspace metadata initializes without runtime errors', async ({ page }) => {
  const runtimeErrors: string[] = []
  page.on('pageerror', (error) => runtimeErrors.push(error.message))

  await page.goto('/login')
  await expect(page.locator('body')).toBeVisible()
  expect(runtimeErrors).toEqual([])
})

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

test('authenticated academic workspace has no serious accessibility violations', async ({ page }) => {
  await mockAuthenticatedSession(page)
  await page.goto('/academics/institutions')
  await expect(page.getByText('Add campus', { exact: true })).toBeVisible()
  await expect(page.locator('.institution-details')).toContainText('Example U')
  await expect(page.locator('.institution-details')).toContainText('2025/26 · Semester II')

  const results = await new AxeBuilder({ page }).analyze()
  const serious = results.violations.filter((violation) =>
    violation.impact === 'serious' || violation.impact === 'critical')
  expect(serious).toEqual([])
})

test('authenticated workspace skip link moves keyboard focus to main content', async ({ page }) => {
  await mockAuthenticatedSession(page)
  await page.goto('/academics/institutions')
  const skipLink = page.getByRole('link', { name: 'Skip to content' })
  await page.keyboard.press('Tab')
  await expect(skipLink).toBeFocused()
  await page.keyboard.press('Enter')
  await expect(page.locator('#main-content')).toBeFocused()
})
