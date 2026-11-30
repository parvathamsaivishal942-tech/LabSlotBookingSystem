# Current state

**Last updated:** 2026-11-29
**Status:** **All phases (0–12) are complete** (2026-11-30). The app has three roles (student, college and main admin), college approvals, college-managed labs and requests, lab archiving, and student reports with blocking. There are 149 tests at 93.2% line coverage. See [ROADMAP.md](ROADMAP.md) and decisions D-01 to D-32.
**Repository:** public on GitHub, `parvathamsaivishal942-tech/LabSlotBookingSystem`, branch `main` (remote `origin`). This is the only repo; the old private copy was deleted on 2026-11-29.
**Project goal:** a college or portfolio project, so clean architecture, readable code, tests and docs come before hosting or operations work (D-02).

## What exists now

- Every feature works for students (browse, book, My bookings, cancel) and admins (requests with approve and reject, plus colleges, labs and slots).
- Spring Security with BCrypt, CSRF, roles, logout as a POST, and secrets in environment variables.
- Layered code: controllers → services → repositories, with view records for pages.
- Rules R1–R11 are enforced on the server. Seat changes are locked so double-clicks are safe (D-22).
- Bootstrap 5 pages that fit at phone width, plus friendly 403, 404, 500 and 4xx pages.
- 101 tests, with 94.4% line coverage and 78% branch coverage ([08-testing.md](08-testing.md)).
- The README has screenshots, diagrams and setup steps.

## Decisions made along the way

There are 22 decisions in [DECISIONS.md](DECISIONS.md). The ones added during the build:

| Decision | Summary |
|---|---|
| D-15 | No Lombok |
| D-16 | Login by email |
| D-17 | Creating a booking takes the seat in the same step |
| D-18 | The old controller was removed early |
| D-19 | The layout was built early |
| D-20 | A `Clock` bean provides "now" |
| D-21 | Services return view records |
| D-22 | Lock first, read second |

Rules R10 (no approving after the slot starts) and R11 (no overlapping slots) were also added.

## How to run

- Open a **new** terminal so it picks up the environment variables, then run `.\mvnw.cmd spring-boot:run` and open http://localhost:8081.
- Easiest start on Windows: `.\run-dev.cmd`. It loads the saved `LABSLOT_*` variables itself.
- Admin login: the email and password saved in the Windows user environment variables `LABSLOT_ADMIN_EMAIL` and `LABSLOT_ADMIN_PASSWORD` (changed by the user on 2026-11-30). Personal details are deliberately not written here, because the repo is public.
- Sample college logins: `labs@cmr.local`, `labs@example.local` and `labs@kmit.local`. The shared password is in `LABSLOT_COLLEGE_PASSWORD` (set 2026-11-29).
- Tests: `.\mvnw.cmd test`. Tests plus coverage: `.\mvnw.cmd verify`.

## Next: Phases 9–11 (approved 2026-11-29)

The user asked for college accounts and lab removal. Their choices:

| Question | Answer | Decision |
|---|---|---|
| Who approves booking requests? | The lab's college | D-24 |
| Do new colleges need approval? | Yes, by the main admin | D-25 |
| Do new labs need review? | No, they go live immediately | D-26 |
| What does deleting a lab with bookings do? | Archives it and cancels upcoming bookings with a reason | D-27 |

New rules R12–R16 are in [04-domain-model.md](04-domain-model.md).

The user also asked for colleges to report misbehaving students, and for the main admin to be able to block them (Phase 12). Their choices:

| Question | Answer | Decision |
|---|---|---|
| What happens to a blocked student's upcoming bookings? | They're cancelled and the seats returned | D-29 |
| How long does a block last? | The admin sets an end date, or leaves it until unblocked | D-30 |
| What does the student see? | Only the admin's reason and the end date | D-31 |
| Can colleges report no-shows? | Yes, as a category | D-28 |

New rules R17–R21 are in [04-domain-model.md](04-domain-model.md).

## Other possible work (not planned)

Email notifications, editing labs and slots, password reset, CI with Testcontainers.

## Environment notes

- Java 22 is installed. The project targets Java 21.
- Maven is not installed. Use `mvnw` / `mvnw.cmd` (wrapper 3.3.4, because 3.3.2 breaks on paths with spaces).
- Git 2.56.1 and GitHub CLI 2.106.0 were installed with winget on 2026-11-29. Git uses the `gh` login (`gh auth setup-git`). Commits use the GitHub noreply email, set in this repo's config only.
- The MySQL 8.0.41 service `MySQL80` runs on port 3306. The `labslot` database and user were created 2026-11-29. Their password is only in `LABSLOT_DB_PASSWORD`. The old `lab_booking_vscode` database is untouched.
- The MySQL `root` password is still `root`. This app doesn't use it, but consider changing it.
- The local `labslot` database holds the admin, 2 colleges, 5 sample labs and 50 sample slots. Every test account and booking created during checks was deleted.
