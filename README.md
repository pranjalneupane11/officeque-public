# OfficeQue — Faculty Office Hours, Queue, Appointment & Messaging System

**CSCI 5801 Software Engineering · Youngstown State University · Fall 2026**
**Team:** Pranjal Neupane · Shreya Adhikari · Shreeyan Simkhada  
**Instructor:** Dr. Debojyoti Biswas

OfficeQue puts everything a student needs to reach a professor in one web app: the CSIS faculty directory with real
Fall 2026 office hours and rooms, a live walk-in queue with position and estimated wait, appointment booking with
conflict checking, faculty announcements, private chat with file attachments, course resources and visit history.
Faculty run their queue, approve appointments, post notices and office-hour changes, and reply to students.
An administrator manages accounts.

- **Live application:** [Open OfficeQue](https://officeque-final.onrender.com/)
- **Source repository:** [OfficeQue — GitHub](https://github.com/pranjalneupane11/officeque-final)
- **Final code branch:** [`production`](https://github.com/pranjalneupane11/officeque-final/tree/production)
- **Status:** Academic project; not an official Youngstown State University service.

> The hosted application and the local demo use separate databases and configuration. The hosted service may take time to wake after inactivity. Repository access and demonstration credentials are provided separately to authorized evaluators.

---

## 1. Quick start (Windows)

1. Install **Java 21** (for example [Eclipse Temurin 21](https://adoptium.net)). Maven is *not* required — the project ships the Maven Wrapper.
2. Download or clone the repository.
3. Double-click **`RUN_OFFICEQUE_WINDOWS.bat`**. The first start downloads Maven and the libraries (needs internet, about 1–2 minutes).
4. When the window shows `Started OfficeQueApplication`, open **http://localhost:8080** (the script opens it for you).

### Run from a terminal (Windows PowerShell, macOS, Linux)

```powershell
git clone https://github.com/pranjalneupane11/officeque-final.git
cd officeque-final
git checkout production
cd backend
.\mvnw.cmd spring-boot:run        # Windows
./mvnw spring-boot:run            # macOS / Linux
```

Open **http://localhost:8080**. Stop the server with `Ctrl+C`.

Build and run a standalone JAR:

```powershell
cd backend
.\mvnw.cmd clean package          # runs all 71 tests, then builds target/officeque.jar
java -jar target/officeque.jar
```

The compiled React interface is already inside `backend/src/main/resources/static`, so **only Java is needed** to run the app.
Data is stored in `backend/data/` (H2 database file + uploaded files) and survives restarts. To start over with fresh demo data, stop the app and run **`RESET_DEMO_DATA_WINDOWS.bat`** (or `./reset-demo-data.sh`).

Presenting? See **[docs/DEMO_GUIDE.md](docs/DEMO_GUIDE.md)** for the timed demo script, presenter split and likely questions.

## 2. Account access and demonstration

OfficeQue supports three roles: **Student**, **Faculty**, and **Administrator**.

- **Student:** Use an OfficeQue account to access the faculty directory, queues, appointments and messaging. Hosted student registration uses a university email address and email verification when enabled.
- **Faculty:** Faculty accounts are created by the administrator, who receives a temporary password. The hosted sign-in page provides a **Request an Account** option for contacting the administrator.
- **Administrator:** Manages accounts, activation, deactivation and administrator-assisted password resets.

The local demo profile seeds demonstration accounts; its login page provides demo account shortcuts. Local demo accounts and passwords are not the same as hosted accounts. For authorized evaluation, obtain the appropriate demo credentials privately from the project team.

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

### Unit + component tests (JUnit 5, 71 tests)

```powershell
cd backend
.\mvnw.cmd clean test
```

Recorded baseline: `Tests run: 71, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`. The archived Playwright run records 7 passing system scenarios (78 recorded passing executions in total). Rerun the tests to verify the current checkout.
Reports: `backend/target/surefire-reports/`.

Run one group:

```powershell
.\mvnw.cmd test "-Dtest=*PolicyTest,*ValidatorTest,*CalculatorTest,*TrackerTest,*GeneratorTest"   # 38 unit tests
.\mvnw.cmd test "-Dtest=*ComponentTest"                                                              # 33 component tests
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

### System tests (Playwright, 7 end-to-end scenarios in a real browser)

Requires Node.js 20+.

```powershell
cd backend
.\mvnw.cmd -DskipTests package      # build target/officeque.jar
cd ..\e2e
npm install
npx playwright install chromium
npx playwright test
```

The suite starts the JAR on port 8090 with a fresh in-memory database, drives Chromium through scenarios S1–S7,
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
| PostgreSQL | `OFFICEQUE_PROFILE=postgres,demo` with `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` |
| No demo data | `OFFICEQUE_PROFILE=postgres` (omit `demo`) |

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
  src/test/java/.../component/ 33 component tests
frontend/                    React 19 + TypeScript + Vite source
e2e/                         Playwright system tests, fixtures, evidence screenshots
docs/uml/                    PlantUML sources and PNGs (architecture, use case, class, sequence, state)
RUN_OFFICEQUE_WINDOWS.bat    one-click start on Windows
RESET_DEMO_DATA_WINDOWS.bat  restore fresh demo data
docs/DEMO_GUIDE.md           demo script and Q&A preparation
docs/final/                  final report (PDF/DOCX) and presentation
run-officeque.sh             start on macOS / Linux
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

Errors always return JSON: `{"error": "This appointment time is no longer available. Please select another time.", "status": 409}`.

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
| Want fresh demo data | Stop the app and run `RESET_DEMO_DATA_WINDOWS.bat` |
| Page says “session expired” | Refresh the browser page and sign in again |

## AI assistance disclosure

The team designed OfficeQue, selected the requirements and reviewed every change. Generative AI tools (ChatGPT and Claude) were used
to help write and refactor code, tests and documentation; all output was reviewed, run and verified by the team.
Faculty reference names, rooms and hours come from the CSIS “Office Hours for Fall 2026” signs and are used for demonstration. Reference listings do not imply active faculty participation or university endorsement.
