import { expect, test } from '@playwright/test'
import { ADMIN, PASSWORD, PRANJAL, SHREYA, signIn, snap } from './helpers'

test('S6 Role-based access, administrator deactivation and sign-out', async ({ browser }) => {
  // Student cannot open a faculty-only page
  const pranjal = await signIn(browser, PRANJAL)
  await pranjal.goto('/#/office-hours')
  await expect(pranjal.getByText("This page isn't available for your account")).toBeVisible()
  await expect(pranjal.getByRole('link', { name: 'Accounts' })).toHaveCount(0)
  const adminApi = await pranjal.request.get('/api/admin/users')
  expect(adminApi.status()).toBe(403)
  await snap(pranjal, 'S6-01-student-blocked-from-faculty-page')

  // Administrator deactivates a student
  const shreya = await signIn(browser, SHREYA)
  const admin = await signIn(browser, ADMIN)
  await admin.goto('/#/admin')
  await snap(admin, 'S6-02-admin-accounts')
  await admin.getByTestId(`toggle-${SHREYA.email}`).click()
  await expect(admin.getByTestId('toast-success').filter({ hasText: 'can no longer sign in' })).toBeVisible()
  await expect(admin.getByTestId('account-row').filter({ hasText: SHREYA.email })).toContainText('Deactivated')
  await snap(admin, 'S6-03-admin-deactivated-student')

  // The deactivated student's open session stops working and sign-in is refused
  await shreya.reload()
  await expect(shreya.getByRole('heading', { name: 'Sign in' })).toBeVisible()
  await shreya.locator('#email').fill(SHREYA.email)
  await shreya.locator('#password').fill(PASSWORD)
  await shreya.getByRole('button', { name: 'Sign in', exact: true }).click()
  await expect(shreya.getByRole('alert')).toHaveText(/This account has been deactivated/)
  await snap(shreya, 'S6-04-deactivated-sign-in-refused')

  // Reactivate so the account is usable again
  await admin.getByTestId(`toggle-${SHREYA.email}`).click()
  await expect(admin.getByTestId('account-row').filter({ hasText: SHREYA.email })).toContainText('Active')

  // Sign-out ends the session on the server
  await pranjal.goto('/#/dashboard')
  await pranjal.getByTestId('user-menu').click()
  await pranjal.getByTestId('sign-out').click()
  await expect(pranjal.getByRole('heading', { name: 'Sign in' })).toBeVisible()
  await expect(pranjal.getByTestId('toast-success').filter({ hasText: 'You have signed out' })).toBeVisible()
  const after = await pranjal.request.get('/api/dashboard')
  expect(after.status()).toBe(401)
  await snap(pranjal, 'S6-05-signed-out')
})
