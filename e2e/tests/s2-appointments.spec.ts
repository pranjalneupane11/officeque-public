import { expect, test } from '@playwright/test'
import { BISWAS, PRANJAL, SHREYA, nextWeekday, openBell, signIn, snap } from './helpers'

test('S2 Appointments: student books a slot, slot is blocked for others, faculty confirms', async ({ browser }) => {
  const tuesday = nextWeekday(2) // Dr. Avery: Tuesday 2:00–4:00 PM, Example Hall 322

  const pranjal = await signIn(browser, PRANJAL)
  await pranjal.goto(`/#/appointments?faculty=${BISWAS.facultyId}`)
  await pranjal.getByTestId(`date-${tuesday}`).click()
  await expect(pranjal.getByTestId('slot')).toHaveCount(4)
  await pranjal.getByTestId('slot').filter({ hasText: '2:00 PM' }).click()
  await pranjal.locator('#btopic').fill('Walk through our final report test tables')
  await snap(pranjal, 'S2-01-student-selects-slot')
  await pranjal.getByTestId('request-appointment').click()
  await expect(pranjal.getByTestId('toast-success').filter({ hasText: 'Request sent to Dr. Avery North' })).toBeVisible()
  await expect(pranjal.getByTestId('appointment-row').first()).toContainText('Pending')
  await snap(pranjal, 'S2-02-request-pending')

  // Another student sees the 2:00 PM slot as unavailable
  const shreya = await signIn(browser, SHREYA)
  await shreya.goto(`/#/appointments?faculty=${BISWAS.facultyId}`)
  await shreya.getByTestId(`date-${tuesday}`).click()
  await expect(shreya.getByTestId('slot').filter({ hasText: '2:00 PM' })).toBeDisabled()
  await expect(shreya.getByTestId('slot').filter({ hasText: '2:30 PM' })).toBeEnabled()
  await snap(shreya, 'S2-03-slot-unavailable-for-other-student')

  // Faculty confirms with a note
  const biswas = await signIn(browser, BISWAS)
  await biswas.goto('/#/appointments')
  await expect(biswas.getByText('Requests waiting for you (1)')).toBeVisible()
  await snap(biswas, 'S2-04-faculty-pending-request')
  await biswas.getByRole('button', { name: 'Confirm' }).first().click()
  await biswas.locator('#dnote').fill('Bring the latest draft and your test evidence.')
  await biswas.getByTestId('confirm-decision').click()
  await expect(biswas.getByTestId('toast-success').filter({ hasText: 'Appointment confirmed' })).toBeVisible()
  await expect(biswas.getByText('Confirmed (1)')).toBeVisible()
  await snap(biswas, 'S2-05-faculty-confirmed')

  // Student sees the decision and the note
  await pranjal.reload()
  await expect(pranjal.getByTestId('appointment-row').first()).toContainText('Confirmed')
  await expect(pranjal.getByTestId('appointment-row').first()).toContainText('Bring the latest draft')
  await openBell(pranjal)
  await expect(pranjal.getByText('Appointment confirmed').first()).toBeVisible()
  await snap(pranjal, 'S2-06-student-sees-confirmation')
})
