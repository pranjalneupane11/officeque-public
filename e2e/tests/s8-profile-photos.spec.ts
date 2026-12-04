
import { expect, test } from '@playwright/test'
import { PRANJAL, SHREYA, signIn } from './helpers'

test('S8 Profile photos: upload, privacy and removal', async ({ browser }) => {
  const student = await signIn(browser, PRANJAL)
  const other = await signIn(browser, SHREYA)

  const me = await (await student.request.get('/api/auth/me')).json()
  const photoUrl = `/api/profile-photos/${me.id}`

  // No picture uploaded initially
  expect((await student.request.get(photoUrl)).status()).toBe(204)

  await student.goto('/#/settings')

  // Generate a valid test image
  const image = await student.evaluate(() => {
    const canvas = document.createElement('canvas')
    canvas.width = 100
    canvas.height = 100
    const ctx = canvas.getContext('2d')!
    ctx.fillStyle = '#8c2039'
    ctx.fillRect(0, 0, 100, 100)
    return canvas.toDataURL('image/png').split(',')[1]
  })

  await student.getByLabel('Upload profile picture').setInputFiles({
    name: 'test-photo.png',
    mimeType: 'image/png',
    buffer: Buffer.from(image, 'base64')
  })

  await expect(student.getByText(
    'Profile picture updated', { exact: true }
  )).toBeVisible()

  // Confirm image is stored
  expect((await student.request.get(photoUrl)).status()).toBe(200)

  // Another student cannot view this private photo
  expect((await other.request.get(photoUrl)).status()).toBe(403)

  // Confirm persistence after refresh
  await student.reload()
  await expect(student.locator('.panel .avatar img')).toHaveCSS('opacity', '1')

  // Remove the image
  await student.getByRole('button', {
    name: 'Remove profile picture'
  }).click()

  await expect(student.getByText(
    'Profile picture removed', { exact: true }
  )).toBeVisible()

  expect((await student.request.get(photoUrl)).status()).toBe(204)

  // Reject an invalid image
  await student.getByLabel('Upload profile picture').setInputFiles({
    name: 'invalid.png',
    mimeType: 'image/png',
    buffer: Buffer.from('This is not an image')
  })

  await expect(student.getByTestId('toast-error')).toBeVisible()
  expect((await student.request.get(photoUrl)).status()).toBe(204)

  await student.context().close()
  await other.context().close()
})
