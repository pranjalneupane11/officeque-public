import { expect, test } from '@playwright/test'
import { BISWAS, signIn, snap } from './helpers'

test('S7 New student registers, uses the help assistant, sees faculty status, changes password; mobile layout works', async ({ browser }) => {
  const page = await (await browser.newContext()).newPage()
  await page.goto('/#/register')
  await page.locator('#fullName').fill('Morgan Taylor')
  await page.locator('#regEmail').fill('mtaylor09@student.ysu.edu')
  await page.locator('#program').fill('B.S. Computer Science')
  await page.locator('#regPassword').fill('Penguin2026')
  await page.locator('#confirm').fill('Penguin2026')
  await snap(page, 'S7-01-student-registration')
  await page.getByRole('button', { name: 'Create account' }).click()
  await expect(page.getByRole('heading', { name: /Morgan/ })).toBeVisible()
  await snap(page, 'S7-02-new-student-dashboard')

  // Faculty changes door status; student directory reflects it
  const biswas = await signIn(browser, BISWAS)
  await biswas.goto('/#/queue')
  await biswas.locator('#smsg').fill('In a meeting until 3:30 PM')
  await biswas.getByRole('radio', { name: 'Busy' }).click()
  await expect(biswas.getByTestId('toast-success').filter({ hasText: 'Status updated' })).toBeVisible()
  await page.goto(`/#/faculty/${BISWAS.facultyId}`)
  await expect(page.getByText('In a meeting until 3:30 PM')).toBeVisible()
  await snap(page, 'S7-03-student-sees-busy-status')

  // Help assistant answers from live directory data
  await page.goto('/#/help')
  await page.getByRole('button', { name: "When are Dr. North's office hours?" }).click()
  await expect(page.locator('.qa-item').last()).toContainText('Example Hall 322')
  await page.getByLabel('Question').fill("When are Dr. West's office hours?")
  await page.getByRole('button', { name: 'Ask' }).click()
  await expect(page.locator('.qa-item').last()).toContainText('Example Hall 326')
  await snap(page, 'S7-04-help-assistant')

  // Password change, sign out, sign in with the new password
  await page.goto('/#/settings')
  await page.locator('#cp').fill('Penguin2026')
  await page.locator('#np').fill('Penguin2027')
  await page.locator('#cnp').fill('Penguin2027')
  await page.getByRole('button', { name: 'Change password' }).click()
  await expect(page.getByTestId('toast-success').filter({ hasText: 'Password changed' })).toBeVisible()
  await snap(page, 'S7-05-password-changed')
  await page.getByRole('button', { name: 'Sign out' }).click()
  await page.locator('#email').fill('mtaylor09@student.ysu.edu')
  await page.locator('#password').fill('Penguin2027')
  await page.getByRole('button', { name: 'Sign in', exact: true }).click()
  await expect(page.getByRole('link', { name: 'Home' })).toBeVisible()

  // Responsive layout on a phone-sized screen (NFR-10)
  await page.setViewportSize({ width: 390, height: 844 })
  await page.goto(`/#/faculty/${BISWAS.facultyId}`)
  await expect(page.getByRole('heading', { name: BISWAS.name })).toBeVisible()
  await snap(page, 'S7-06-mobile-faculty-profile')
  await page.getByRole('button', { name: 'Open menu' }).click()
  await expect(page.getByRole('link', { name: 'Appointments' })).toBeVisible()
  await snap(page, 'S7-07-mobile-navigation')
})
