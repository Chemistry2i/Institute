import { expect, test } from '@playwright/test'

async function submitLogin(page: import('@playwright/test').Page) {
  await page.goto('/login')
  await page.getByLabel('Institutional email').fill('person@example.test')
  await page.getByLabel('Password').fill('incorrect-password')
  await page.getByRole('button', { name: /sign in/i }).click()
}

test('sign-in explains incorrect credentials in plain language', async ({ page }) => {
  await page.route('**/api/v1/auth/login', (route) => route.fulfill({
    status: 400,
    contentType: 'application/json',
    body: JSON.stringify({
      status: 400,
      code: 'BAD_REQUEST',
      message: 'Invalid credentials',
      fields: {},
    }),
  }))

  await submitLogin(page)
  await expect(page.getByText('Email or password is incorrect. Check your details and try again.')).toBeVisible()
})

test('validation errors describe the field that needs attention', async ({ page }) => {
  await page.route('**/api/v1/auth/login', (route) => route.fulfill({
    status: 400,
    contentType: 'application/json',
    body: JSON.stringify({
      status: 400,
      code: 'VALIDATION_ERROR',
      message: 'Request validation failed',
      fields: { emailAddress: 'must be a well-formed email address' },
    }),
  }))

  await submitLogin(page)
  await expect(page.getByText('Please check Email Address must be a valid email address.')).toBeVisible()
})

test('server failures do not expose internal exception details', async ({ page }) => {
  await page.route('**/api/v1/auth/login', (route) => route.fulfill({
    status: 500,
    contentType: 'application/json',
    body: JSON.stringify({
      status: 500,
      code: 'INTERNAL_ERROR',
      message: 'org.springframework.jdbc.BadSqlGrammarException: could not execute statement',
      fields: {},
    }),
  }))

  await submitLogin(page)
  await expect(page.getByText(
    'Something went wrong on our end. Please try again. If it continues, contact support.',
  )).toBeVisible()
  await expect(page.getByText(/BadSqlGrammarException/)).toHaveCount(0)
})
