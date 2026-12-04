import { expect, test } from '@playwright/test'
import { BISWAS, PRANJAL, fixture, signIn, snap } from './helpers'

test('S4 Messaging: student sends a question with a PDF, faculty downloads it and replies', async ({ browser }) => {
  const pranjal = await signIn(browser, PRANJAL)
  await pranjal.goto('/#/messages')
  await pranjal.getByLabel('Search people').fill('North')
  await pranjal.getByRole('button', { name: /Dr\. Avery North/ }).click()
  await pranjal.getByLabel('Message', { exact: true }).fill('Hello Dr. North, could you look at our report draft before Thursday? It is attached.')
  await pranjal.getByTestId('chat-file').setInputFiles(fixture('A5-Report-Draft.pdf'))
  await snap(pranjal, 'S4-01-student-composes-with-attachment')
  await pranjal.getByTestId('send-message').click()
  await expect(pranjal.getByTestId('message')).toHaveCount(1)
  await expect(pranjal.getByTestId('message-attachment')).toContainText('A5-Report-Draft.pdf')
  await snap(pranjal, 'S4-02-student-message-sent')

  const biswas = await signIn(browser, BISWAS)
  await expect(biswas.getByRole('link', { name: /Messages/ })).toContainText('1')
  await biswas.goto('/#/messages')
  await expect(biswas.getByTestId('conversation').first()).toContainText(PRANJAL.name)
  await snap(biswas, 'S4-03-faculty-unread-conversation')
  await biswas.getByTestId('conversation').first().click()
  const [download] = await Promise.all([biswas.waitForEvent('download'), biswas.getByTestId('message-attachment').click()])
  expect(download.suggestedFilename()).toBe('A5-Report-Draft.pdf')
  await biswas.getByLabel('Message', { exact: true }).fill('Thanks, Demo Student One. I will review it; please also book a Tuesday slot so we can discuss.')
  await biswas.getByTestId('send-message').click()
  await expect(biswas.getByTestId('message')).toHaveCount(2)
  await snap(biswas, 'S4-04-faculty-downloads-and-replies')

  await pranjal.reload()
  await expect(pranjal.getByTestId('message')).toHaveCount(2)
  await expect(pranjal.getByTestId('message').last()).toContainText('please also book a Tuesday slot')
  await snap(pranjal, 'S4-05-student-sees-reply')
})
