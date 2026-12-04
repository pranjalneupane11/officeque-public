import { expect, test } from '@playwright/test'
import { BISWAS, PRANJAL, SHREYA, fixture, nextWeekday, signIn, snap } from './helpers'

test('S5 Invalid input and failures are rejected with clear messages', async ({ browser }) => {
  // (a) wrong credentials and a non-YSU address
  const guest = await (await browser.newContext()).newPage()
  await guest.goto('/#/login')
  await guest.locator('#email').fill('oqdemo.student01@student.ysu.edu')
  await guest.locator('#password').fill('not-my-password1')
  await guest.getByRole('button', { name: 'Sign in', exact: true }).click()
  await expect(guest.getByRole('alert')).toHaveText(/Incorrect email or password/)
  await snap(guest, 'S5-01-wrong-password')

  await guest.goto('/#/register')
  await guest.locator('#fullName').fill('Casey Jordan')
  await guest.locator('#regEmail').fill('casey.jordan@gmail.com')
  await guest.locator('#regPassword').fill('Penguin2026')
  await guest.locator('#confirm').fill('Penguin2026')
  await guest.getByRole('button', { name: 'Create account' }).click()
  await expect(guest.getByRole('alert')).toHaveText(/Use your YSU email address/)
  await snap(guest, 'S5-02-register-non-ysu-email')

  // (b) duplicate queue join
  const pranjal = await signIn(browser, PRANJAL)
  await pranjal.goto(`/#/faculty/${BISWAS.facultyId}`)
  await pranjal.locator('#reason').fill('Quick question on the README')
  await pranjal.getByRole('button', { name: 'Join queue' }).click()
  await expect(pranjal.getByTestId('queue-position')).toBeVisible()
  await pranjal.goto(`/#/faculty/${BISWAS.facultyId}`)
  await pranjal.locator('#reason').fill('Trying to join twice')
  await pranjal.getByRole('button', { name: 'Join queue' }).click()
  await expect(pranjal.getByTestId('toast-error').filter({ hasText: 'Student already has an active queue entry' })).toBeVisible()
  await snap(pranjal, 'S5-03-duplicate-queue-join')
  await pranjal.goto('/#/queue')
  await pranjal.getByRole('button', { name: 'Leave queue' }).click()
  await expect(pranjal.getByTestId('toast-success').filter({ hasText: 'You left the queue' })).toBeVisible()

  // (c) disguised executable rejected as an attachment
  await pranjal.goto('/#/messages')
  await pranjal.getByTestId('conversation').first().click()
  await pranjal.getByTestId('chat-file').setInputFiles(fixture('Disguised-Program.pdf'))
  await pranjal.getByTestId('send-message').click()
  await expect(pranjal.getByTestId('toast-error').filter({ hasText: 'The file contents do not match its .pdf extension' })).toBeVisible()
  await snap(pranjal, 'S5-04-disguised-file-rejected')

  // (d) two students race for the same slot: the second request is refused
  const tuesday = nextWeekday(2)
  const shreya = await signIn(browser, SHREYA)
  for (const page of [pranjal, shreya]) {
    await page.goto(`/#/appointments?faculty=${BISWAS.facultyId}`)
    await page.getByTestId(`date-${tuesday}`).click()
    await page.getByTestId('slot').filter({ hasText: '3:00 PM' }).click()
  }
  await shreya.getByTestId('request-appointment').click()
  await expect(shreya.getByTestId('toast-success').filter({ hasText: 'Request sent' })).toBeVisible()
  await pranjal.getByTestId('request-appointment').click()
  await expect(pranjal.getByTestId('toast-error').filter({ hasText: 'This appointment time is no longer available. Please select another time.' })).toBeVisible()
  await snap(pranjal, 'S5-05-slot-taken-conflict')

  // (e) invalid office-hour block
  const biswas = await signIn(browser, BISWAS)
  await biswas.goto('/#/office-hours')
  await biswas.getByRole('button', { name: 'Add office hours' }).first().click()
  await biswas.locator('#start').fill('16:00')
  await biswas.locator('#end').fill('15:00')
  await biswas.getByRole('button', { name: 'Add hours' }).click()
  await expect(biswas.getByTestId('toast-error').filter({ hasText: 'End time must be after the start time' })).toBeVisible()
  await snap(biswas, 'S5-06-invalid-office-hours')
})
