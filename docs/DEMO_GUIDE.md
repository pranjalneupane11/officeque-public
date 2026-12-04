# Isolated local demo

Follow README.md to launch with the explicit `demo` profile, a fresh in-memory H2 database, OTP disabled, and a loopback-only binding. Never enable demo mode on a hosted/public server. These are fictional test identities, not actual university accounts; do not send email to them.

| Role | Local test login |
|---|---|
| Student one | `oqdemo.student01@student.ysu.edu` |
| Student two | `oqdemo.student02@student.ysu.edu` |
| Student three | `oqdemo.student03@student.ysu.edu` |
| Faculty | `oqdemo.faculty01@ysu.edu` |
| Administrator | `oqdemo.admin@ysu.edu` |

Test-only password for all seeded accounts: `OfficeQue2026`. Never reuse this password in production.

Use the student role to find Dr. Avery North, join the queue, request an appointment and send a message. Use the faculty role to manage the queue, confirm appointments, post announcements and respond to messages. Use the administrator role to manage test accounts. The Playwright suite exercises these workflows and produces new evidence screenshots locally. Historical evidence and academic reports remain private.
