import type { Page } from '@playwright/test'

export async function mockAuthenticatedSession(page: Page) {
  await page.addInitScript(() => {
    localStorage.setItem('tims-auth-access-token', 'playwright-staff-token')
  })

  await page.route('**/api/v1/**', async (route) => {
    const path = new URL(route.request().url()).pathname
    const responses: Record<string, unknown> = {
      '/api/v1/auth/me': {
        id: 'staff-1',
        email: 'admin@example.test',
        firstName: 'Test',
        lastName: 'Administrator',
        roles: ['SUPER_ADMINISTRATOR'],
        institutionId: 'institution-1',
      },
      '/api/v1/institutions/current': {
        id: 'institution-1',
        name: 'Example University',
        code: 'EXU',
        shortName: 'Example U',
        timezone: 'UTC',
        currency: 'USD',
        active: true,
        location: null,
        email: null,
        phone: null,
        address: null,
        locale: null,
      },
      '/api/v1/academics/periods': [{
        id: 'period-1',
        academicYear: '2025/26',
        semester: 'SEMESTER_TWO',
        startsOn: '2026-01-01',
        endsOn: '2026-06-30',
        active: true,
        registrationOpensOn: null,
        registrationClosesOn: null,
      }],
      '/api/v1/institutions/campuses': [],
    }

    const response = responses[path]
    if (response === undefined) {
      await route.fulfill({ status: 404, json: { message: `No test response configured for ${path}` } })
      return
    }
    await route.fulfill({ json: response })
  })
}
