import { expect, test } from '@playwright/test'
import { BISWAS, PRANJAL, SHREYA, openBell, signIn, snap } from './helpers'

test('S1 Live queue: students join, faculty serves, history and positions update', async ({ browser }) => {
  // Step 1 — student finds the professor through search
  const pranjal = await signIn(browser, PRANJAL)
  await snap(pranjal, 'S1-01-student-dashboard')
  await pranjal.goto('/#/faculty')
  await pranjal.getByLabel('Search faculty').last().fill('North')
  await expect(pranjal.getByTestId('faculty-card')).toHaveCount(1)
  await snap(pranjal, 'S1-02-directory-search')
  await pranjal.getByTestId('faculty-card').click()
  await expect(pranjal.getByRole('heading', { name: BISWAS.name })).toBeVisible()
  await expect(pranjal.getByText('Queue open')).toBeVisible()

  // Step 2 — join with a reason; ticket shows position 1
  await pranjal.locator('#reason').fill('Questions about the Assignment 5 component-test tables')
  await snap(pranjal, 'S1-03-faculty-profile-join', true)
  await pranjal.getByRole('button', { name: 'Join queue' }).click()
  await expect(pranjal.getByTestId('queue-position')).toHaveText('#1')
  await snap(pranjal, 'S1-04-student-ticket-position-1')

  // Step 3 — second student joins and sees position 2 with a 10-minute estimate
  const shreya = await signIn(browser, SHREYA)
  await shreya.goto(`/#/faculty/${BISWAS.facultyId}`)
  await shreya.locator('#reason').fill('Review my sequence diagram')
  await shreya.getByRole('button', { name: 'Join queue' }).click()
  await expect(shreya.getByTestId('queue-position')).toHaveText('#2')
  await expect(shreya.getByTestId('queue-wait')).toHaveText('~10 min')
  await snap(shreya, 'S1-05-second-student-position-2')

  // Step 4 — faculty sees both students in order and starts the first visit
  const biswas = await signIn(browser, BISWAS)
  await biswas.goto('/#/queue')
  await expect(biswas.getByTestId('console-row')).toHaveCount(2)
  await expect(biswas.getByTestId('console-row').first()).toContainText(PRANJAL.name)
  await snap(biswas, 'S1-06-faculty-console-two-waiting')
  await biswas.getByTestId('console-row').first().getByRole('button', { name: 'Start visit' }).click()
  await expect(biswas.getByText('In meeting (1)')).toBeVisible()
  await snap(biswas, 'S1-07-faculty-visit-started')

  // Step 5 — student is told it is their turn (page refresh + notification)
  await pranjal.reload()
  await expect(pranjal.getByTestId('queue-position')).toHaveText('Your turn')
  await openBell(pranjal)
  await expect(pranjal.getByText("It's your turn")).toBeVisible()
  await snap(pranjal, 'S1-08-student-your-turn-notification')

  // Step 6 — faculty completes the visit; the record appears in the student's history
  await biswas.getByRole('button', { name: 'Complete visit' }).click()
  await expect(biswas.getByTestId('toast-success').filter({ hasText: 'completed and saved to history' })).toBeVisible()
  await snap(biswas, 'S1-09-faculty-visit-completed')
  await pranjal.goto('/#/history')
  await expect(pranjal.getByTestId('history-row')).toHaveCount(1)
  await expect(pranjal.getByTestId('history-row')).toContainText('Walk-in queue')
  await snap(pranjal, 'S1-10-student-visit-history')

  // Step 7 — the remaining student moves up to position 1
  await shreya.reload()
  await expect(shreya.getByTestId('queue-position')).toHaveText('#1')
  await expect(shreya.getByTestId('queue-wait')).toHaveText('~0 min')
  await snap(shreya, 'S1-11-second-student-now-first')
})
