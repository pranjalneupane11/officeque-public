import { expect, test } from '@playwright/test'
import { BISWAS, SHREYA, fixture, openBell, signIn, snap } from './helpers'

test('S3 Announcements, office-hour changes and course resources reach students', async ({ browser }) => {
  const biswas = await signIn(browser, BISWAS)

  // Urgent, pinned announcement with a PDF attachment
  await biswas.goto('/#/announcements')
  await biswas.getByTestId('new-announcement').click()
  await biswas.locator('#atitle').fill('Final project checklist posted')
  await biswas.locator('#abody').fill('The checklist for slides (due Nov 30) and the report + code release (due Dec 4) is attached. Bring questions to office hours.')
  await biswas.locator('#acat').selectOption('ASSIGNMENT')
  await biswas.locator('#acourse').fill('CSIS 5801')
  await biswas.getByRole('radio', { name: 'Urgent' }).click()
  await biswas.getByLabel('Pin to the top of the list').check()
  await biswas.locator('#afile').setInputFiles(fixture('Final-Project-Checklist.pdf'))
  await snap(biswas, 'S3-01-faculty-composes-announcement')
  await biswas.getByTestId('publish-announcement').click()
  await expect(biswas.getByTestId('toast-success').filter({ hasText: 'Announcement published' })).toBeVisible()

  // New Friday virtual office hours
  await biswas.goto('/#/office-hours')
  await biswas.getByRole('button', { name: 'Add office hours' }).first().click()
  await biswas.locator('#day').selectOption('FRIDAY')
  await biswas.locator('#start').fill('10:00')
  await biswas.locator('#end').fill('11:00')
  await biswas.getByRole('radio', { name: 'Virtual' }).click()
  await biswas.locator('#loc').fill('Webex')
  await biswas.getByRole('button', { name: 'Add hours' }).click()
  await expect(biswas.getByTestId('toast-success').filter({ hasText: 'Office hours added' })).toBeVisible()
  await snap(biswas, 'S3-02-faculty-adds-friday-hours')

  // Course resource
  await biswas.goto('/#/resources')
  await biswas.getByRole('button', { name: 'Share a file' }).click()
  await biswas.locator('#mfile').setInputFiles(fixture('Week13-Testing-Slides.pdf'))
  await biswas.locator('#mtitle').fill('Week 13 system-testing slides')
  await biswas.locator('#mcourse').fill('CSIS 5801')
  await biswas.getByRole('button', { name: 'Share file' }).click()
  await expect(biswas.getByTestId('resource-row')).toHaveCount(1)
  await snap(biswas, 'S3-03-faculty-shares-resource')

  // Student side
  const shreya = await signIn(browser, SHREYA)
  await openBell(shreya)
  await expect(shreya.getByText('Urgent: New announcement from Dr. Avery North')).toBeVisible()
  await expect(shreya.getByText('Office hours changed')).toBeVisible()
  await snap(shreya, 'S3-04-student-notifications')
  await shreya.keyboard.press('Escape')
  await shreya.goto('/#/announcements')
  const first = shreya.getByTestId('announcement').first()
  await expect(first).toContainText('Final project checklist posted')
  await expect(first).toContainText('Urgent')
  const [download] = await Promise.all([shreya.waitForEvent('download'), first.getByRole('button', { name: /Final-Project-Checklist\.pdf/ }).click()])
  expect(download.suggestedFilename()).toBe('Final-Project-Checklist.pdf')
  await snap(shreya, 'S3-05-student-reads-urgent-announcement')

  await shreya.goto(`/#/faculty/${BISWAS.facultyId}`)
  await expect(shreya.getByText('10 AM – 11 AM')).toBeVisible()
  await snap(shreya, 'S3-06-student-sees-new-friday-hours')

  await shreya.goto('/#/resources')
  const [slides] = await Promise.all([shreya.waitForEvent('download'), shreya.getByRole('button', { name: 'Download' }).first().click()])
  expect(slides.suggestedFilename()).toBe('Week13-Testing-Slides.pdf')
  await snap(shreya, 'S3-07-student-downloads-resource')
})
