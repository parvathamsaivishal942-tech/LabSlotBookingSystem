# Roadmap

Each phase ends with a working app and a Git commit. Don't start a phase until the one before it is committed.

## Phase 0: Setup (done)

- [x] Install Git and the GitHub CLI, and sign in to GitHub
- [x] `git init` and commit the original code as `baseline: original Lab Slot Booking System`
- [x] Add the Maven Wrapper 3.3.4 (`mvnw`, `mvnw.cmd`, `.mvn/`) for Maven 3.9.9. Version 3.3.2 breaks on paths with spaces.
- [x] Add `.gitattributes` so `mvnw` keeps LF line endings
- [x] Check that `mvnw spring-boot:run` starts the original app (HTTP 200 on `/` and `/login`)
- [x] Push to a private GitHub repository

## Phase 1: Design (done)

- [x] Analyse the current app
- [x] Choose the tech stack
- [x] Propose the architecture
- [x] Choose the UI direction and draw screen previews
- [x] Create the `.planning/` folder
- [x] Review the domain model, routes and UI plan
- [x] Settle the open questions in [STATE.md](STATE.md)

## Phase 2: Foundation (done)

- [x] Update `pom.xml`: Security, Data JPA, Validation, Flyway, WebJars Bootstrap, and test dependencies (no Lombok, D-15)
- [x] Replace `application.properties` with `application.yml`, `application-dev.yml` and `application-test.yml`
- [x] Read the database password from the `LABSLOT_DB_PASSWORD` environment variable
- [x] Create a MySQL user `labslot` with access only to the `labslot` database. Its password is in the Windows user environment variable `LABSLOT_DB_PASSWORD`.
- [x] Add Flyway `V1__create_tables.sql` and `V2__seed_colleges.sql`
- [x] Delete `schema.sql` and the old `WebController` (D-18)
- [x] Create the entities: `College`, `Lab`, `Slot`, `Booking`, `AppUser`, `BookingStatus`, `Role`
- [x] Create the repositories
- [x] Tests: `SlotTest`, `BookingTest`, `RepositoryTest` and a context-load test (25 tests, all passing on H2)
- [x] Start the app against MySQL and confirm Flyway and Hibernate validation pass there too. Both migrations applied and it started in about 12s. Every page returns 401 until Phase 3.

## Phase 3: Security (done)

- [x] `SecurityConfig`: route rules, form login by email, logout as a POST, CSRF
- [x] `AppUserDetailsService` with BCrypt password checks (delegating encoder, `{bcrypt}` prefix)
- [x] Registration with a validated `RegisterForm`
- [x] A dev-only seeder that creates the admin account from environment variables, plus 5 sample labs and 50 slots
- [x] One shared login page for students and admins, which sends each to their own home page
- [x] Shared `layout.html` (Bootstrap navbar by role, logout button) and a flash-message fragment, moved up from Phase 6 (D-19)
- [x] New pages: landing, login, register, plus simple student and admin home pages
- [x] Tests: `SecurityRulesTest` (13) and `RegistrationControllerTest` (7). 45 tests in total, all passing
- [x] Checked by hand on MySQL: the admin logs in and lands on `/admin`

## Phase 4: Student features (done)

- [x] `BookingService` with every rule in [04-domain-model.md](04-domain-model.md) (R1–R6, R9), and `CatalogService` for browsing
- [x] Controllers for home, colleges, labs, slots and bookings
- [x] A confirm step before cancelling (Bootstrap modal)
- [x] View records (`dto/view/`) so templates never touch lazy entities (D-21)
- [x] `GlobalExceptionHandler` and a friendly 404 page, moved up from Phase 6
- [x] Tests: `BookingServiceTest` (14, with a fixed clock) and `StudentPagesTest` (10). 69 tests in total, all passing
- [x] Checked by hand on MySQL: register, book, double-click (only one booking went through), cancel. The test data was removed afterwards.

## Phase 5: Admin features (done)

- [x] Booking requests with a status filter and counts, plus approve and reject (locked like cancel, with a reject confirm dialog)
- [x] Manage colleges, labs and slots, with validated forms (`CollegeForm`, `LabForm`, `SlotForm` with `@EndAfterStart`)
- [x] New rules R10 (no approving after the slot starts) and R11 (no overlapping slots in a lab)
- [x] `FieldRuleException`, so service rules show their message under the right form field
- [x] `/admin` redirects to pending requests. The old `admin.html`, `admin-bookings.html` and `style.css` are removed.
- [x] Tests: `AdminServiceTest` (13), `AdminPagesTest` (11), `EndAfterStartValidatorTest` (3), plus one more `BookingTest`. 96 tests in total, all passing
- [x] Checked by hand on MySQL: approve, reject, deciding twice refused, the student sees the results, add a slot, and slot validation. The test data was removed afterwards.

## Phase 6: UI and errors (done)

- [x] A shared `layout.html` with the navbar and flash messages (done in Phase 3)
- [x] Rebuild every page in Bootstrap 5 (see [06-ui-plan.md](06-ui-plan.md)). Done across Phases 3–5.
- [x] `GlobalExceptionHandler` and friendly error pages for 403, 404, 500 and other 4xx, with no exception details (S10)
- [x] Highlight the current navbar link (`NavigationAdvice` plus `aria-current`)
- [x] Checked every page in Microsoft Edge at phone width (390px) with Playwright. Fixed one overflow bug: a `visually-hidden` table header escaped `.table-responsive`.
- [x] Screenshots in `docs/screenshots/` (12 desktop, 4 phone)

## Phase 7: Tests (done)

- [x] Every test listed in [08-testing.md](08-testing.md): 101 tests, all passing
- [x] JaCoCo coverage report (`mvnw verify`): 94.4% of lines and 78% of branches
- [x] `DevDataSeederTest` on its own H2 database, so seed data can't leak into other tests

## Phase 9: College accounts (done, D-23, D-25)

- [x] Flyway `V3`: `colleges.status`, role `COLLEGE`, `labs.status` with archive fields, `bookings.cancel_reason`. Runs on both MySQL and H2.
- [x] "Register your college" page: college name, location, contact name, email, password. The college and its account start PENDING.
- [x] Login: a pending, rejected or suspended college can't log in. The "not active" message appears only after a correct password (the enabled check was moved after the password check, S12). Links to both registration pages on the login page.
- [x] Main admin: a Colleges page with status tabs and counts, plus Approve, Reject, Suspend and Reactivate. The navbar badge shows pending colleges.
- [x] Students only see and choose ACTIVE colleges, and can't book at an inactive one (R12)
- [x] College dashboard at `/college` (labs, upcoming slots, pending requests), and security rules for `/college/**`. A college suspended mid-session sees a "not active" page.
- [x] Dev seeder: a sample college account `labs@<first word>.local` for each active college, using `LABSLOT_COLLEGE_PASSWORD`
- [x] Tests: `CollegeTest` (4), `CollegeAccountsTest` (12), plus updated `DevDataSeederTest`. 117 tests in total, all passing
- [x] Checked on MySQL: V3 migration, seeded college login, register, pending login (right and wrong password), admin approval, then login. The test college was removed afterwards.

## Phase 10: Colleges manage their labs and approve bookings (done, D-24, D-26)

- [x] College pages: My labs, Add lab, Add slot (only for their own college, R13). New labs go live immediately.
- [x] College booking requests at `/college/bookings`: filter, approve and reject for their own labs only (R14). Another college's request returns 404. The navbar badge shows waiting requests.
- [x] Main admin: booking requests become a read-only "All bookings" overview. The admin approve and reject endpoints are removed.
- [x] `CollegeInactiveException`: any college page shows "not active" (403) if the college is suspended mid-session
- [x] One lock order everywhere (D-32): cancel, approve and reject now lock the slot, then the booking
- [x] Tests: `CollegePagesTest` (11), plus updated domain, service and admin tests. 129 tests in total, all passing
- [x] MySQL check done together with Phases 11–12 (see Phase 12)

## Phase 11: Main admin lab oversight and archiving (done, D-27)

- [x] Main admin: all labs across colleges, with upcoming slots and active bookings. Removed labs stay listed with a "Removed" badge and date.
- [x] `LabRemovalService`: locks the lab's slots, then bookings (D-32). Deleted if it never had a booking (R16), otherwise archived with upcoming bookings cancelled with a reason and seats returned. Past bookings are kept (R15).
- [x] The lab's college can remove its own labs. Another college gets a 404 (R13).
- [x] A shared confirm dialog explains delete versus archive and how many bookings will be cancelled
- [x] Archived labs: hidden from students and from college lists, can't be booked, and can't get new slots. Students see the cancel reason, with no "Book again" link.
- [x] Tests: `LabRemovalTest` (7), plus a domain test for `cancelWithReason`. 136 tests in total, all passing
- [x] Browser, phone and MySQL checks, plus screenshots and README, done together with Phase 12

## Phase 12: Student reports and blocking (done, D-28 to D-31)

- [x] Flyway `V4`: `student_reports` (one per booking) and `student_blocks` (history kept)
- [x] College: a **Report student** button on approved bookings whose session has started, a report form (category and description), and a "Reports" list with the admin's decision (R17)
- [x] Main admin: a Reports inbox (Open first, with a navbar badge). The student record shows every booking, report and block across colleges.
- [x] Main admin: Dismiss a report (optional note), Block a student (reason plus an optional last day), Unblock (R18, R20)
- [x] Blocking locks the student, then their slots, then their bookings (D-32). It cancels upcoming bookings with a reason and returns seats (R19, D-29).
- [x] Booking locks the student first, so a student can't book while being blocked
- [x] Student: a red notice on every page with only the admin's reason and the end date. Book buttons show "Blocked", and the server refuses bookings (R19, R21).
- [x] Bug found on MySQL and fixed: `TIMESTAMP` rounds to whole seconds, so a fresh block briefly looked inactive. A block now counts as active from creation, and a regression test covers it.
- [x] Tests: `ReportsAndBlocksTest` (14). 149 tests in total, 93.2% line coverage
- [x] Full check on MySQL (port 8082) for Phases 9–12: 19 of 19 checks pass, including a double-click giving 1 booking. All 19 pages fit at 390px. 25 new screenshots. The test data was removed and the counts verified against a snapshot taken beforehand.
- [x] README rewritten for three roles and 21 rules

## Phase 8: Documentation (done)

- [x] Rewrite the root `README.md`: features, screenshots, architecture and data-model diagrams (Mermaid), business rules, security, setup with environment variables, tests, project structure, before and after, future work
- [x] Update the architecture guide: lock-first booking code, `Booking.pending` takes the seat, and approve only before the slot starts
