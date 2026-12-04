# OfficeQue — Faculty Office Hours, Queue, Appointment & Messaging System

**CSCI 5801 Software Engineering · Youngstown State University · Fall 2026**
**Team:** Pranjal Neupane · Shreya Adhikari · Shreeyan Simkhada  
**Release:** Sanitized source-only evaluation copy

OfficeQue puts everything a student needs to reach a professor in one web app: a faculty directory with illustrative
office hours and rooms, a live walk-in queue with position and estimated wait, appointment booking with
conflict checking, faculty announcements, private chat with file attachments, course resources and visit history.
Faculty run their queue, approve appointments, post notices and office-hour changes, and reply to students.
An administrator manages accounts.

- **Live application:** [Open OfficeQue](https://officeque-final.onrender.com/)
- **Source repository:** this sanitized public-release copy, based on the production snapshot.
- **Intended branch:** `production`
- **Status:** Academic project; not an official Youngstown State University service.

> This copy contains fictional demo identities and no original private Git history. The hosted application is separate; do not deploy this public copy over it. The hosted service may take time to wake after inactivity.

## Deployment and evaluation

The hosted Render deployment is the primary evaluation environment. Normal local startup now uses the `production` Spring profile and a separate PostgreSQL database. Demo mode is available only when explicitly selected for isolated evaluation or automated testing.

| Area | Render | Local production-style run | Explicit demo |
|---|---|---|---|
| Profile | `production` | `production` | `demo` |
| Database | Hosted PostgreSQL | Separate local PostgreSQL | Separate H2 database |
| Accounts | Hosted accounts | Locally initialized admin and local accounts | Seeded test accounts |
| Student registration | Email OTP when configured | Email OTP when configured | Test registration without email |
| Session cookie | Secure (HTTPS) | HTTP-only; secure flag disabled for loopback HTTP only | Local testing |

A fresh production database contains no seeded faculty or student accounts; the administrator must provision faculty accounts. Local records and credentials are independent of Render. Do not point a local development instance at the hosted database. Do not use university account passwords as OfficeQue passwords.

## 1. Installation and startup

### Prerequisites

- Java JDK 21; the Maven Wrapper is included.
- PostgreSQL for production-style local operation.
- Internet access for the initial dependency download; Node.js 20+ for browser tests (frontend development also requires a Node version supported by the project's Vite version).
- A Brevo API key and verified sender address for real email verification (optional for administrator-only local evaluation).

Clone the repository from a terminal with authorized access:

```powershell
# Extract the public-release ZIP, then open a terminal in officeque-public.
```

### Local production-style setup (Windows PowerShell)

In PostgreSQL, connect as a local administrator, then create a dedicated role and database once:

```sql
CREATE USER officeque_local;
\password officeque_local
CREATE DATABASE officeque_local OWNER officeque_local;
```

Exit `psql` with `\q`. From the repository root in PowerShell, set the following values. Password prompts do not echo the input. Do not commit credentials or use the hosted database credentials.

```powershell
$env:OFFICEQUE_PROFILE = "production"
$env:DATABASE_URL = "jdbc:postgresql://127.0.0.1:5432/officeque_local"
$env:DATABASE_USER = "officeque_local"
$env:DATABASE_PASSWORD = (New-Object PSCredential "officeque_local",(Read-Host "Local database password" -AsSecureString)).GetNetworkCredential().Password
$env:OFFICEQUE_UPLOAD_DIR = "$PWD\backend\data\local-uploads"
$env:SERVER_ADDRESS = "127.0.0.1"
$env:SERVER_SERVLET_SESSION_COOKIE_SECURE = "false"
$env:PORT = "8080"
$env:OFFICEQUE_ADMIN_EMAIL = Read-Host "Local administrator email"
$env:OFFICEQUE_ADMIN_PASSWORD = (New-Object PSCredential "admin",(Read-Host "Local administrator password" -AsSecureString)).GetNetworkCredential().Password
$env:OFFICEQUE_OTP_ENABLED = "false"
```

For initial administrator creation use a fresh database, a valid email address and a unique password of at least 16 characters, with a letter and number, no email username (when it is at least four characters), and at most 72 UTF-8 bytes. Existing administrators are not reset by changing these environment variables. The loopback binding and non-secure cookie override are for local HTTP only; never use that cookie override on Render.

To enable student email verification, additionally configure the following in the same PowerShell session (skip this block for local administrator-only evaluation):

```powershell
$env:BREVO_API_KEY = (New-Object PSCredential "brevo",(Read-Host "Brevo API key" -AsSecureString)).GetNetworkCredential().Password
$env:OFFICEQUE_OTP_SENDER = Read-Host "Verified Brevo sender email"
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:OFFICEQUE_OTP_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
$env:OFFICEQUE_OTP_ENABLED = "true"
```

For repeated OTP-enabled starts, keep the same secret securely outside source control; changing it invalidates outstanding codes. Real email delivery requires valid Brevo credentials. With OTP disabled, public student registration is unavailable in production mode.

Start from the **same configured terminal**:

```powershell
.\RUN_OFFICEQUE_WINDOWS.bat
```

Or run directly:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Open http://127.0.0.1:8080 after startup. Check `/api/auth/config`: `demoMode` must be `false`, and `otpEnabled` should reflect your chosen configuration. Stop using Ctrl+C. Reconfigure the environment when starting in a new terminal. For macOS/Linux, export the equivalent environment variables (use secure prompts or a private secret store for passwords), then run `./run-officeque.sh` from the repository root.

### Build a standalone JAR

In a fresh terminal without production secrets or local runtime overrides, run:

```powershell
cd backend
.\mvnw.cmd clean package
```

This runs the backend tests and builds `target/officeque.jar`. To launch the JAR in production mode, first configure the runtime environment as above, then run `java -jar target/officeque.jar` from `backend/`.

The compiled React app is included in `backend/src/main/resources/static`; Node.js is not required for the packaged app runtime.

### Optional isolated demo (not the normal startup)

For authorized source-code evaluation without PostgreSQL or Brevo, open a **fresh terminal without production environment variables** and use the explicit demo profile. The following command runs in a separate in-memory H2 database:

```powershell
cd backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=demo --server.address=127.0.0.1 --spring.datasource.url=jdbc:h2:mem:officeque_demo;DB_CLOSE_DELAY=-1 --spring.jpa.hibernate.ddl-auto=create-drop --OFFICEQUE_OTP_ENABLED=false"
```

Demo mode contains test accounts and must never be exposed publicly. Fictional local-only test credentials are documented in the demo guide. See [docs/DEMO_GUIDE.md](docs/DEMO_GUIDE.md) for the presentation walkthrough; its seeded-account instructions apply only to explicit demo mode. The reset scripts remove local demo data; do not run them against a production data directory.

## 2. Account access and demonstration

OfficeQue supports three roles: **Student**, **Faculty**, and **Administrator**.

- **Student:** Use an OfficeQue account to access the faculty directory, queues, appointments and messaging. Hosted student registration uses a university email address and email verification when enabled.
- **Faculty:** Faculty accounts are created by the administrator, who receives a temporary password. The hosted sign-in page provides a **Request an Account** option for contacting the administrator.
- **Administrator:** Manages accounts, activation, deactivation and administrator-assisted password resets.

The local demo profile seeds demonstration accounts; its login page provides demo account shortcuts. Local demo accounts and passwords are not the same as hosted accounts. Use only the fictional local credentials listed in the demo guide.

> Use OfficeQue credentials, not your actual YSU password. Never publish real account credentials. The local demo seeding configuration must not be enabled in a public-facing production deployment.

## 3. Features

| Area | Students | Faculty | Admin |
|---|---|---|---|
| Sign-in | OfficeQue email/password, student registration, verification when enabled, sign out, change password, 5-try lockout | OfficeQue account, request account, sign out, change password | OfficeQue account, sign out, change password |
| Directory | Search by name, room, course or email; filter by availability | — | — |
| Door sign / profile | Room, hours (in person / virtual / by appointment), courses, live status, notices, files | Edit profile, courses, average visit length | — |
| Live queue | Join with a reason, see position and wait, leave, “It's your turn” alert | Open/close queue, start, complete, no-show, availability + status message | — |
| Appointments | Slot picker from posted hours, taken slots disabled, cancel | Confirm / decline with note, complete, cancel | — |
| Announcements | Read, filter by professor/category/search, download attachments | Post (category, priority, course, pin, attachment), edit, delete | Read |
| Office hours | See changes immediately + notification | Add / edit / remove weekly blocks | — |
| Messages | Private chat with any professor, attach files (PDF, Office, text, images ≤ 10 MB) | Chat with any student, attachments | — |
| Resources | Download course files | Share / delete files | — |
| Notifications | Bell with unread count for every event | same | — |
| History | Completed visits and appointments | Same, per faculty | — |
| Help assistant | Rule-based, answers from live directory data | same | same |
| Accounts | — | — | List, create faculty, deactivate/reactivate, reset password, usage counts |

## 4. Tests

### Unit + component tests (JUnit 5, 86 tests)

```powershell
cd backend
.\mvnw.cmd clean test
```

The final presentation records `Tests run: 86, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`, plus eight passing Playwright scenarios. Original archived logs and screenshots remain in the private academic repository. Rerun both suites in a fresh terminal without production credentials or runtime overrides to verify the current checkout. These are results from the original project; the sanitized copy has not been independently executed. Rerun both suites before relying on the counts.
Reports: `backend/target/surefire-reports/`.

Run one group:

```powershell
.\mvnw.cmd test "-Dtest=*PolicyTest,*ValidatorTest,*CalculatorTest,*TrackerTest,*GeneratorTest"   # 38 unit tests
.\mvnw.cmd test "-Dtest=*ComponentTest"                                                              # 48 component tests
```

| Component (test class) | Parts exercised together | Tests |
|---|---|---|
| C1 Authentication (`AuthenticationComponentTest`) | Security filter chain, CSRF, AuthController, AccountService, BCrypt, LoginAttemptTracker, repository, session | 5 |
| C2 Live queue (`QueueComponentTest`) | QueueController, QueueService, transition + position policies, repositories, notifications, history | 6 |
| C3 Appointments (`AppointmentComponentTest`) | AppointmentController, AppointmentService, time/conflict/transition policies, slot finder, notifications | 6 |
| C4 Announcements (`AnnouncementComponentTest`) | AnnouncementController, AnnouncementService, FileStorageService, notifications, ownership | 3 |
| C5 Messaging + files (`MessagingComponentTest`) | MessageController, MessagingService, FileStorageService, FileTypePolicy, access checks | 3 |
| C6 Office hours + directory (`OfficeHoursComponentTest`) | DirectoryController, DirectoryService, OfficeHourRepository, notifications | 4 |
| C7 Administration (`AdministrationComponentTest`) | AdminController, AccountService, URL role rules, login active-flag check | 3 |
| C8 Reliability (`ReliabilityComponentTest`) | Concurrent bookings and queue joins with real commits and row locks; data surviving a full restart | 3 |
| C9 Email verification (`EmailVerificationComponentTest`) | Production-profile registration, OTP handling and mocked email delivery | 10 |
| C10 Production security (`ProductionSecurityComponentTest`) | Production-profile administrator initialization and security checks | 5 |

### System tests (Playwright, 8 end-to-end scenarios in a real browser)

Requires Node.js 20+.

```powershell
cd backend
.\mvnw.cmd -DskipTests package      # build target/officeque.jar
cd ..\e2e
npm.cmd ci
npx.cmd playwright install chromium
npm.cmd test
```

Use a fresh terminal for tests, not the terminal containing production/OTP environment variables. On macOS/Linux use `npm` and `npx` instead of `.cmd` commands. The suite starts the JAR on port 8090 with a fresh in-memory database, drives Chromium through scenarios S1–S8,
and saves screenshots to `e2e/evidence/` plus an HTML report in `e2e/results/html`.

| Scenario | What it proves |
|---|---|
| S1 Live queue | Two students join, faculty starts/completes, positions update, history saved |
| S2 Appointments | Slot booking, taken slot disabled for others, faculty confirms with a note |
| S3 Announcements, hours, resources | Urgent notice + PDF, new Friday hours, shared slides reach students |
| S4 Messaging | Student sends PDF, faculty downloads it and replies |
| S5 Invalid input & failures | Wrong password, non-YSU email, duplicate join, disguised file, slot race, invalid hours |
| S6 Access, admin, sign-out | Role-blocked page, admin deactivates a student, sign-out kills the session |
| S7 Registration, settings, help, mobile | Register, availability change, assistant, password change, phone layout |
| S8 Profile photos | Upload, privacy and removal |

## 5. Develop the frontend

```powershell
cd frontend
npm install
npm run dev        # http://localhost:5173 (proxies /api to Spring Boot on :8080 — start the backend first)
npm run build      # type-checks and writes the production build into backend/src/main/resources/static
```

## 6. Configuration

| Setting | How |
|---|---|
| Port | `PORT=9090` environment variable |
| Upload folder | `OFFICEQUE_UPLOAD_DIR` |
| Campus time zone | `OFFICEQUE_ZONE` (default `America/New_York`) |
| PostgreSQL | `OFFICEQUE_PROFILE=production` (default) with `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` |
| First local administrator | `OFFICEQUE_ADMIN_EMAIL`, `OFFICEQUE_ADMIN_PASSWORD` |
| Email verification | `OFFICEQUE_OTP_ENABLED`, `OFFICEQUE_OTP_SECRET`, `BREVO_API_KEY`, `OFFICEQUE_OTP_SENDER` |
| Explicit test/demo | `OFFICEQUE_PROFILE=demo` only in isolated testing |
| Local HTTP only | `SERVER_ADDRESS=127.0.0.1`, `SERVER_SERVLET_SESSION_COOKIE_SECURE=false` |

### YSU Microsoft 365 sign-in (optional)

The app contains an OpenID Connect integration for Microsoft Entra ID (profile `sso`). It needs an app registration
approved by YSU IT, so it is **off by default**. To enable it, set
`OFFICEQUE_PROFILE=sso,demo`, `YSU_ENTRA_TENANT_ID`, `YSU_ENTRA_CLIENT_ID` and `YSU_ENTRA_CLIENT_SECRET`, with the redirect URI
`http://localhost:8080/login/oauth2/code/ysu`. Only Microsoft users who already have an active OfficeQue account are
let in, and their role always comes from OfficeQue's account table, never from the email domain alone.
This path has not been tested against the real YSU tenant.

## 7. Project structure

```text
backend/                     Spring Boot 3.5 · Java 21
  src/main/java/edu/ysu/officeque/
    domain/                  JPA entities and enums
    policy/                  pure business rules (unit tested)
    repository/              Spring Data JPA repositories
    service/                 business services + demo DataSeeder
    security/                Spring Security, CSRF, user details, clock/encoder beans
    web/                     REST controllers + JSON error handler
  src/main/resources/static/ compiled React app
  src/test/java/.../unit/      38 unit tests
  src/test/java/.../component/ 48 component tests
frontend/                    React 19 + TypeScript + Vite source
e2e/                         Playwright system tests and synthetic fixtures
docs/uml/                    PlantUML sources and PNGs (architecture, use case, class, sequence, state)
RUN_OFFICEQUE_WINDOWS.bat    production launcher after environment setup
RESET_DEMO_DATA_WINDOWS.bat  restore fresh demo data
docs/DEMO_GUIDE.md           demo script and Q&A preparation
run-officeque.sh             production launcher after environment setup
```

## 8. REST API summary

| Method | Path | Who |
|---|---|---|
| POST | `/api/auth/login`, `/api/auth/register`, `/api/auth/logout`, `/api/auth/password` | public / signed in |
| GET | `/api/auth/me`, `/api/dashboard`, `/api/notifications`, `/api/history` | signed in |
| GET | `/api/faculty?search=&availability=`, `/api/faculty/{id}`, `/api/faculty/{id}/slots?date=&minutes=` | signed in |
| PUT/PATCH/POST/DELETE | `/api/faculty/me/profile`, `/me/availability`, `/me/hours[/{id}]` | faculty |
| POST / GET / PATCH | `/api/queue`, `/api/queue/mine`, `/api/queue/console`, `/api/queue/session`, `/api/queue/{id}/status` | student / faculty |
| POST / GET / PATCH | `/api/appointments`, `/api/appointments/{id}/status` | student / faculty |
| GET / POST / PUT / DELETE | `/api/announcements[/{id}]` | read: all · write: faculty |
| GET / POST | `/api/messages/contacts`, `/conversations`, `/thread/{peerId}`, `/unread-count`, `/api/messages` | student / faculty |
| GET / POST / DELETE | `/api/files/materials[/{id}]`, `/api/files/{id}` | read: all · write: faculty |
| GET / POST / PATCH | `/api/admin/users`, `/users/{id}/active`, `/users/{id}/reset-password`, `/api/admin/faculty`, `/api/admin/stats` | admin |

An example conflict response is: `{"error": "This appointment time is no longer available. Please select another time.", "status": 409}`.

## 9. Known limitations

- Live updates use polling (every 4–15 seconds), not WebSockets.
- General notifications are in-app only (no email or push); registration verification email is a separate feature.
- Self-service forgotten-password recovery is not implemented; administrators can reset passwords.
- Individual message deletion is not implemented; it is a possible future enhancement.
- Concurrent bookings and queue joins are serialized with a database row lock per professor (tested with 8 simultaneous requests); a multi-server deployment should also add a PostgreSQL exclusion constraint.
- Uploaded files are checked for type, size and file signature but are not virus-scanned.
- YSU Microsoft 365 sign-in is implemented but not tested against the real YSU tenant.
- The help assistant is rule-based (no external AI service is used or called).

## 10. Troubleshooting

| Problem | Fix |
|---|---|
| `java` not found | Install JDK 21 and reopen the terminal |
| Port 8080 in use | `set PORT=9090` (PowerShell: `$env:PORT=9090`) then start again, or stop the other program |
| Want fresh demo data | Use the explicit in-memory demo startup above; it starts with fresh data |
| Production startup fails | Check local PostgreSQL, required environment variables and administrator password policy |
| Local login session fails | Verify loopback HTTP cookie override; do not weaken Render HTTPS settings |
| Page says “session expired” | Refresh the browser page and sign in again |

## AI assistance disclosure

The team designed OfficeQue, selected the requirements and reviewed every change. Generative AI tools (ChatGPT and Claude) were used
to help write and refactor code, tests and documentation; the original project was reviewed and tested by the team. The public-copy sanitization requires a separate test run.
Public-copy faculty and student identities, contact addresses, rooms and schedules are illustrative demo data. They do not imply active faculty participation or university endorsement. Test addresses use university-shaped domains only to exercise validation; never send mail to them. The contact link uses a non-deliverable example address; configure a verified sender for OTP and a support contact for your own deployment. Original reports, raw logs and screenshots are intentionally omitted from this public copy.
