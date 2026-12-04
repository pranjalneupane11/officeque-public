import { defineConfig } from '@playwright/test'
import os from 'node:os'
import path from 'node:path'

// System tests run a real Chromium browser against the packaged OfficeQue jar.
// The app starts on port 8090 with a fresh in-memory database and the demo seed data,
// so every run begins from the same known state. Build the jar first: cd ../backend && mvn -DskipTests package
const PORT = 8090
const uploads = path.join(os.tmpdir(), `officeque-e2e-${Date.now()}`)

export default defineConfig({
  testDir: './tests',
  fullyParallel: false,
  workers: 1,
  timeout: 90_000,
  expect: { timeout: 10_000 },
  reporter: [['list'], ['json', { outputFile: 'results/results.json' }], ['html', { outputFolder: 'results/html', open: 'never' }]],
  use: {
    baseURL: `http://localhost:${PORT}`,
    timezoneId: 'America/New_York',
    locale: 'en-US',
    viewport: { width: 1440, height: 900 },
    acceptDownloads: true,
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  webServer: {
    command: `java -jar ../backend/target/officeque.jar --spring.profiles.active=demo --server.port=${PORT} --spring.datasource.url=jdbc:h2:mem:e2e;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000 --spring.jpa.hibernate.ddl-auto=create-drop --officeque.files.path=${uploads}`,
    url: `http://localhost:${PORT}/api/auth/config`,
    timeout: 120_000,
    reuseExistingServer: false,
    stdout: 'ignore',
  },
})
