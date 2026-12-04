import { expect, type Browser, type Page } from '@playwright/test'
import fs from 'node:fs'
import path from 'node:path'

export const PASSWORD = 'OfficeQue2026'
export const PRANJAL = { email: 'oqdemo.student01@student.ysu.edu', name: 'Demo Student One' }
export const SHREYA = { email: 'oqdemo.student02@student.ysu.edu', name: 'Demo Student Two' }
export const BISWAS = { email: 'oqdemo.faculty01@ysu.edu', name: 'Dr. Avery North', facultyId: 1 }
export const ADMIN = { email: 'oqdemo.admin@ysu.edu', name: 'OfficeQue Administrator' }
export const fixture = (name: string) => path.join(__dirname, '..', 'fixtures', name)

const evidenceDir = path.join(__dirname, '..', 'evidence')
fs.mkdirSync(evidenceDir, { recursive: true })

/** Save a named screenshot as evidence for the final report. */
export async function snap(page: Page, name: string, fullPage = false) {
  await page.waitForTimeout(350)
  await page.screenshot({ path: path.join(evidenceDir, `${name}.png`), fullPage })
}

/** Open a fresh browser context (own cookies/session) and sign in. */
export async function signIn(browser: Browser, who: { email: string }, password = PASSWORD): Promise<Page> {
  const context = await browser.newContext()
  const page = await context.newPage()
  await page.goto('/#/login')
  await page.locator('#email').fill(who.email)
  await page.locator('#password').fill(password)
  await page.getByRole('button', { name: 'Sign in', exact: true }).click()
  await expect(page.getByRole('link', { name: 'Home' })).toBeVisible()
  return page
}

/** Next calendar date (YYYY-MM-DD, campus time) that falls on the given weekday (1 = Monday). */
export function nextWeekday(isoWeekday: number): string {
  const ny = new Date(new Date().toLocaleString('en-US', { timeZone: 'America/New_York' }))
  const d = new Date(ny)
  do { d.setDate(d.getDate() + 1) } while (((d.getDay() + 6) % 7) + 1 !== isoWeekday)
  const local = new Date(d.getTime() - d.getTimezoneOffset() * 60000)
  return local.toISOString().slice(0, 10)
}

export async function openBell(page: Page) {
  await page.getByTestId('bell').click()
  await expect(page.getByRole('dialog', { name: 'Notifications' })).toBeVisible()
}
