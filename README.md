# OfficeQue

**Faculty Office Hours, Queue, Appointment & Messaging System**

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white) ![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?logo=springboot&logoColor=white) ![React](https://img.shields.io/badge/React-19-087EA4?logo=react&logoColor=white) ![TypeScript](https://img.shields.io/badge/TypeScript-5.9-3178C6?logo=typescript&logoColor=white) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Database-4169E1?logo=postgresql&logoColor=white) ![Docker](https://img.shields.io/badge/Docker-Container-2496ED?logo=docker&logoColor=white)

**CSCI 5801 — Software Engineering | Youngstown State University | Fall 2026**  
**Team:** Pranjal Neupane · Shreya Adhikari · Shreeyan Simkhada  
**Instructor:** Debojyoti Biswas

[Live application](https://officeque-final.onrender.com/) · [Public source code](https://github.com/pranjalneupane11/officeque-public/tree/production) · [Local demo guide](docs/DEMO_GUIDE.md) · [UML diagrams](docs/uml/) · [Public release notes](PUBLIC_RELEASE_NOTES.md)

## Overview

OfficeQue is a full-stack academic web application that helps students find faculty, view office hours, join a virtual waiting queue, request appointments and communicate with professors. It gives faculty a single workspace for organizing visits, bookings, announcements, messages and shared resources. Administrators manage user accounts and access.

The project addresses common coordination problems: scattered office-hour information, uncertain faculty availability, invisible waiting lines and fragmented scheduling and communication.

| Student | Faculty | Administrator |
|---|---|---|
| Search the directory, join queues, book appointments, exchange messages and view history | Manage availability, office hours, queue visits, bookings, announcements and resources | Create and manage accounts, control account access and reset passwords |

**Release:** Sanitized public source snapshot on the `production` branch. Fictional demo identities replace the original personal information. The live Render application is maintained separately in the private academic repository; this public copy is not the live deployment repository. OfficeQue is an academic project, not an official YSU service. The hosted service may take time to start after inactivity.

## Contents

- [System architecture](#system-architecture)
- [Quick start for evaluation](#quick-start-for-evaluation)
  - [Demo accounts for evaluation](#demo-accounts-for-evaluation)
- [Deployment and evaluation](#deployment-and-evaluation)
- [Installation and startup](#installation-and-startup)
- [Account access and demonstration](#account-access-and-demonstration)
- [Features](#features)
- [Testing](#testing)
- [Frontend development](#frontend-development)
- [Configuration](#configuration)
- [Project structure](#project-structure)
- [REST API summary](#rest-api-summary)
- [Known limitations](#known-limitations)
- [Troubleshooting](#troubleshooting)
- [Security, privacy and AI assistance](#security-privacy-and-ai-assistance)

## System architecture

OfficeQue uses a three-tier client–server architecture with layered backend services. The React and TypeScript interface communicates with Spring Boot REST controllers; services enforce business rules and Spring Data JPA repositories persist records. PostgreSQL is used for production, while H2 supports isolated demo and automated test environments. Spring Security handles session-based authentication, role authorization and CSRF protection. Brevo delivers email verification codes when configured.

![OfficeQue system architecture](docs/uml/01-architecture.png)

| Layer | Technologies |
|---|---|
| Presentation | React 19, TypeScript, Vite |
| Application | Java 21, Spring Boot 3.5, REST APIs, Spring Security |
| Persistence | Spring Data JPA, PostgreSQL (production), H2 (demo/tests) |
| Delivery | Maven, Docker, Render, Brevo (email verification) |
| Quality assurance | JUnit 5, Spring Boot component tests, Playwright |

Additional diagrams: [Use cases](docs/uml/02-use-case.png) · [Class model](docs/uml/03-class.png) · [Queue sequence](docs/uml/04-seq-join-queue.png) · [Appointment sequence](docs/uml/05-seq-appointment.png) · [Messaging sequence](docs/uml/06-seq-message.png) · [Queue states](docs/uml/07-state-queue.png) · [Appointment states](docs/uml/08-state-appointment.png).

## Quick start for evaluation

The fastest way to explore the application is to open the [live Render site](https://officeque-final.onrender.com/). Access requires an OfficeQue account. To explore all three roles without real credentials, PostgreSQL or an email provider, use the isolated local demo instead.

In a fresh PowerShell terminal with Java 21 and Git installed (no production environment variables):

```powershell
git clone --branch production https://github.com/pranjalneupane11/officeque-public.git
cd officeque-public\backend
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=demo --server.address=127.0.0.1 --spring.datasource.url=jdbc:h2:mem:officeque_demo;DB_CLOSE_DELAY=-1 --spring.jpa.hibernate.ddl-auto=create-drop --OFFICEQUE_OTP_ENABLED=false"
```

Open [http://127.0.0.1:8080](http://127.0.0.1:8080/) and sign in using one of the fictional accounts below. Stop the server with Ctrl+C. The database is temporary and will be recreated on restart. On Linux/macOS, run `sh ./mvnw` in place of `.\mvnw.cmd`, keeping the same Maven arguments.

> Demo mode is for local evaluation only. Never expose the seeded accounts to the public internet. Normal application startup defaults to production mode.

### Demo accounts for evaluation

These accounts are automatically seeded in the isolated local demo. Use them to evaluate all three roles without registering an account or configuring email verification.

| Role | Username | Test-only password |
|---|---|---|
| Student | `oqdemo.student01@student.ysu.edu` | `OfficeQue2026` |
| Faculty | `oqdemo.faculty01@ysu.edu` | `OfficeQue2026` |
| Administrator | `oqdemo.admin@ysu.edu` | `OfficeQue2026` |
| Additional student | `oqdemo.student02@student.ysu.edu` | `OfficeQue2026` |
| Additional student | `oqdemo.student03@student.ysu.edu` | `OfficeQue2026` |

For a queue or messaging demonstration, use a student and faculty account in separate browser profiles, or sign out between roles. See the [demo guide](docs/DEMO_GUIDE.md) for the full walkthrough.

> **Local demo only:** These are deliberately public, fictional test credentials, not university or hosted production credentials. Do not use them on the live Render site, reuse the password in production, send email to these example accounts, or expose a demo instance to the internet. Dedicated hosted evaluation credentials, if needed, must be supplied privately by the team to authorized evaluators.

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

## Installation and startup

### Prerequisites

- Java JDK 21; the Maven Wrapper is included.
- PostgreSQL for production-style local operation.
- Internet access for the initial dependency download; Node.js 20+ for browser tests. For frontend development, use Node.js 20.19+ within the 20.x line, or 22.12+ (as required by the locked Vite dependency).
- A Brevo API key and verified sender address for real email verification (optional for administrator-only local evaluation).

Clone the public repository (skip this if you already cloned it for the quick start):

```powershell
git clone --branch production https://github.com/pranjalneupane11/officeque-public.git
cd officeque-public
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

Open http://127.0.0.1:8080 after startup. Check `/api/auth/config`: `demoMode` must be `false`, and `otpEnabled` should reflect your chosen configuration. Stop using Ctrl+C. Reconfigure the environment when starting in a new terminal. For macOS/Linux, export the equivalent environment variables (use secure prompts or a private secret store for passwords), then run `chmod +x backend/mvnw run-officeque.sh` and `./run-officeque.sh` from the repository root.

### Build a standalone JAR

In a fresh terminal without production secrets or local runtime overrides, run:

```powershell
cd backend
.\mvnw.cmd clean package
```

This runs the backend tests and builds `target/officeque.jar`. To launch the JAR in production mode, first configure the runtime environment as above, then run `java -jar target/officeque.jar` from `backend/`.

The compiled React app is included in `backend/src/main/resources/static`; Node.js is not required for the packaged app runtime.

### Optional isolated demo

Follow the [quick start](#quick-start-for-evaluation) in a fresh terminal. It uses the explicit `demo` profile, a loopback-only HTTP binding and a temporary H2 database. The [demo guide](docs/DEMO_GUIDE.md) provides fictional test accounts for all three roles. The reset scripts are intended only for local demo data; never use them against a production data directory.

## Account access and demonstration

OfficeQue supports three roles: **Student**, **Faculty**, and **Administrator**.

- **Student:** Use an OfficeQue account to access the faculty directory, queues, appointments and messaging. Self-registration is available in isolated demo mode or when email verification (OTP) is enabled in production. Hosted student registration uses a university email address.
- **Faculty:** Faculty accounts are provisioned by the administrator, who provides a temporary password. The **Request an Account** contact link appears only outside demo mode. It is intentionally hidden in isolated demo mode, where fictional faculty accounts are already seeded for evaluation. In this public source snapshot, the contact link uses a non-deliverable example address; a deployment maintainer must configure a valid support address before it can be used for real account requests. The link opens an email client rather than creating an account automatically.
- **Administrator:** Manages accounts, activation, deactivation and administrator-assisted password resets.

The local demo profile seeds demonstration accounts; its login page provides demo account shortcuts. Local demo accounts and passwords are not the same as hosted accounts. Use only the fictional local credentials listed in [Demo accounts for evaluation](#demo-accounts-for-evaluation).

> Use OfficeQue credentials, not your actual YSU password. Never publish real account credentials. The local demo seeding configuration must not be enabled in a public-facing production deployment.

## Features

| Area | Students | Faculty | Admin |
|---|---|---|---|
| Sign-in | OfficeQue email/password, student registration, verification when enabled, sign out, change password, login attempt limits | OfficeQue account, administrator-provisioned access, request-account contact link (non-demo only), sign out, change password | OfficeQue account, sign out, change password |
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

## Testing

### Unit + component tests (JUnit 5, 86 tests)

```powershell
cd backend
.\mvnw.cmd clean test
```

### Verification status

| Check | Scope | Recorded outcome |
|---|---|---|
| Maven backend suite | Original production release, December 3, 2026 | 86 passed; 0 failures, 0 errors, 0 skipped; build successful |
| Playwright browser suite | Original final presentation | 8 passing scenarios |
| Maven backend suite | Fresh clone of public `production` branch (`bc7885e`) | 86/86 passed; build successful (maintainer-reported) |
| Playwright browser suite | Same fresh public checkout | 8/8 passed (maintainer-reported) |
| Local startup and manual smoke test | Same fresh public checkout, isolated demo mode | Application started, authentication configuration verified, sign-in and functionality checked (maintainer-reported) |
| Gitleaks directory scan | Sanitized source snapshot before publication | No leaks reported by the maintainer |

The original project includes 38 unit tests and 48 component tests. The maintainer reported **94/94 passing automated tests (100% of the executed suite)** on December 3, 2026, after cloning the public repository, in addition to successful manual evaluation. This result does not imply complete test coverage or absence of defects. Historical logs and screenshots remain in the private academic repository; the fresh public checkout generates its own local reports. Re-run the suites below in a fresh terminal with no production credentials or runtime overrides to obtain results for the current public checkout. The Gitleaks result is a point-in-time scan, not a guarantee that the repository has no security or privacy issues.

JUnit reports are generated in `backend/target/surefire-reports/`.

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

Use a fresh terminal for tests, not the terminal containing production/OTP environment variables. On macOS/Linux use `sh ./mvnw` instead of `.\mvnw.cmd`, and `npm` and `npx` instead of `.cmd` commands. The suite starts the JAR on port 8090 with a fresh in-memory database, drives Chromium through scenarios S1–S8,
and saves screenshots to `e2e/evidence/` plus an HTML report in `e2e/results/html`.

| Scenario | Workflow covered |
|---|---|
| S1 Live queue | Two students join, faculty starts/completes, positions update, history saved |
| S2 Appointments | Slot booking, taken slot disabled for others, faculty confirms with a note |
| S3 Announcements, hours, resources | Urgent notice + PDF, new Friday hours, shared slides reach students |
| S4 Messaging | Student sends PDF, faculty downloads it and replies |
| S5 Invalid input & failures | Wrong password, non-YSU email, duplicate join, disguised file, slot race, invalid hours |
| S6 Access, admin, sign-out | Role-blocked page, admin deactivates a student, sign-out kills the session |
| S7 Registration, settings, help, mobile | Register, availability change, assistant, password change, phone layout |
| S8 Profile photos | Upload, privacy and removal |

## Frontend development

Start a backend on port 8080 first. Use Node.js 20.19+ (20.x) or 22.12+.

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev        # http://localhost:5173 (proxies /api to Spring Boot on :8080 — start the backend first)
npm.cmd run build  # type-checks and writes the production build into backend/src/main/resources/static
```

## Configuration

| Setting | How |
|---|---|
| Port | `PORT` environment variable (default `8080`) |
| Upload folder | `OFFICEQUE_UPLOAD_DIR` |
| Campus time zone | `OFFICEQUE_ZONE` (default `America/New_York`) |
| PostgreSQL | `OFFICEQUE_PROFILE=production` (default) with `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` |
| First local administrator | `OFFICEQUE_ADMIN_EMAIL`, `OFFICEQUE_ADMIN_PASSWORD` |
| Email verification | `OFFICEQUE_OTP_ENABLED`, `OFFICEQUE_OTP_SECRET`, `BREVO_API_KEY`, `OFFICEQUE_OTP_SENDER` |
| Explicit test/demo | `OFFICEQUE_PROFILE=demo` only in isolated testing |
| Local HTTP only | `SERVER_ADDRESS=127.0.0.1`, `SERVER_SERVLET_SESSION_COOKIE_SECURE=false` |

### YSU Microsoft 365 sign-in (experimental)

The app contains an OpenID Connect integration for Microsoft Entra ID (profile `sso`). It needs an app registration
approved by YSU IT, so it is **off by default**. The integration uses `YSU_ENTRA_TENANT_ID`, `YSU_ENTRA_CLIENT_ID` and `YSU_ENTRA_CLIENT_SECRET`. The local callback URI is `http://localhost:8080/login/oauth2/code/ysu`. Keep SSO disabled for normal evaluation; do not combine the demo profile with a public-facing deployment. Only Microsoft users who already have an active OfficeQue account are
let in, and their role always comes from OfficeQue's account table, never from the email domain alone.
This path has not been tested against the real YSU tenant.

## Project structure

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
docs/DEMO_GUIDE.md           isolated demo walkthrough
run-officeque.sh             production launcher after environment setup
```

## REST API summary

| Method | Path | Who |
|---|---|---|
| GET / POST | `/api/auth/config`, `/api/auth/otp/send`, `/api/auth/login`, `/api/auth/register` | public (registration rules apply) |
| POST | `/api/auth/logout`, `/api/auth/password` | signed in |
| GET | `/api/auth/me`, `/api/dashboard`, `/api/notifications`, `/api/history` | signed in |
| GET | `/api/faculty?search=&availability=`, `/api/faculty/{id}`, `/api/faculty/{id}/slots?date=&minutes=` | signed in |
| PUT/PATCH/POST/DELETE | `/api/faculty/me/profile`, `/me/availability`, `/me/hours[/{id}]` | faculty |
| POST / GET / PATCH | `/api/queue`, `/api/queue/mine`, `/api/queue/console`, `/api/queue/session`, `/api/queue/{id}/status` | student / faculty |
| POST / GET / PATCH | `/api/appointments`, `/api/appointments/{id}/status` | student / faculty |
| GET / POST / PUT / DELETE | `/api/announcements[/{id}]` | read: all · write: faculty |
| GET / POST | `/api/messages/contacts`, `/conversations`, `/thread/{peerId}`, `/unread-count`, `/api/messages` | student / faculty |
| GET / POST / DELETE | `/api/files/materials[/{id}]`, `/api/files/{id}` | read: all · write: faculty |
| GET / POST / DELETE | `/api/profile-photos/me`, `/api/profile-photos/{userId}` | role and ownership checks |
| GET / POST / PATCH | `/api/admin/users`, `/api/admin/users/{id}/active`, `/api/admin/users/{id}/reset-password`, `/api/admin/students`, `/api/admin/faculty`, `/api/admin/stats` | admin |

An example conflict response is: `{"error": "This appointment time is no longer available. Please select another time.", "status": 409}`.

## Known limitations

- Live updates use polling (every 4–15 seconds), not WebSockets.
- General notifications are in-app only (no email or push); registration verification email is a separate feature.
- Self-service forgotten-password recovery is not implemented; administrators can reset passwords.
- Individual message deletion is not implemented; it is a possible future enhancement.
- Account requests use an email contact link, not an automated approval workflow. The link is hidden in demo mode; the public snapshot requires a valid support email to be configured for real requests.
- Concurrent bookings and queue joins are serialized with a database row lock per professor (tested with 8 simultaneous requests); a multi-server deployment should also add a PostgreSQL exclusion constraint.
- Uploaded files are checked for type, size and file signature but are not virus-scanned.
- YSU Microsoft 365 sign-in is implemented but not tested against the real YSU tenant.
- The help assistant is rule-based (no external AI service is used or called).

## Troubleshooting

| Problem | Fix |
|---|---|
| `java` not found | Install JDK 21 and reopen the terminal |
| Port 8080 in use | `set PORT=9090` (PowerShell: `$env:PORT=9090`) then start again, or stop the other program |
| Want fresh demo data | Use the explicit in-memory demo startup above; it starts with fresh data |
| Production startup fails | Check local PostgreSQL, required environment variables and administrator password policy |
| Local login session fails | Verify loopback HTTP cookie override; do not weaken Render HTTPS settings |
| Page says “session expired” | Refresh the browser page and sign in again |

## Security, privacy and AI assistance

The team designed OfficeQue and selected the requirements. Generative AI tools (ChatGPT and Claude) assisted with verifying , checking and documentation. The original project was generated reviewed and tested by the team; the public snapshot was tested separately from a fresh GitHub clone as reported in the testing section.
Public-copy faculty and student identities, contact addresses, rooms and schedules are illustrative demo data. They do not imply active faculty participation or university endorsement. Test addresses use university-shaped domains only to exercise validation; never send mail to them. The contact link uses a non-deliverable example address; configure a verified sender for OTP and a support contact for your own deployment. Original reports, raw logs and screenshots are intentionally omitted from this public copy.

**Security and publication:** Keep runtime credentials in environment variables or a private secret store. Do not commit local databases, tokens, real account information or private test evidence. This repository contains the team’s academic work; publication does not grant rights to third-party assets. See [public release notes](PUBLIC_RELEASE_NOTES.md) for the scope of the sanitization.
