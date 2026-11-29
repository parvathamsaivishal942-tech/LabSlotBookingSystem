# Current state

**Last updated:** 2026-11-29
**Current phase:** Phases 0–5 are complete. Phase 6 (UI and errors) comes next, see [ROADMAP.md](ROADMAP.md)
**Repository:** private on GitHub, `parvathamsaivishal942-tech/lab-slot-booking-system`, branch `main`
**Project goal:** a college or portfolio project, so clean architecture, readable code, tests and docs come before hosting or operations work.

## Done

- The existing app has been analysed. Findings are in [01-current-state.md](01-current-state.md).
- The tech stack is chosen ([02-tech-stack.md](02-tech-stack.md)).
- The layered architecture is proposed ([03-architecture.md](03-architecture.md)).
- A UI direction is chosen: Thymeleaf with Bootstrap 5. Screen previews are in the architecture guide.
- The planning folder is set up.
- `.gitignore` is fixed. It used to contain a literal `\n` instead of line breaks.

- The design is reviewed, and all four open questions are settled (2026-11-29). See D-06 and D-12 to D-14 in [DECISIONS.md](DECISIONS.md).

- Phase 0 is done: Git, the GitHub CLI, a baseline commit, the Maven Wrapper and a private GitHub repo. The original app starts with `mvnw spring-boot:run`.

- Phase 2 is done: JPA entities with the seat and status rules, Flyway V1 and V2, repositories, yml config with environment-variable secrets, and 25 passing tests. The `labslot` database and user exist on the local MySQL, and the app starts against it.

- Phase 3 is done: Spring Security with email login, BCrypt, CSRF, roles and logout as a POST. Registration works. The dev seeder creates the admin and sample data. There is a shared Bootstrap layout. 45 tests pass.

- Phase 4 is done: students can browse colleges, labs and slots, book (with locking), see My bookings in Upcoming and Past tabs, and cancel with a confirm step. There's a friendly 404 page. 69 tests pass, and the flow, including a double-click, was checked on MySQL.

- Phase 5 is done: admins see booking requests (filter by status, with counts), approve and reject, and add colleges, labs and slots with validation. Rules R10 and R11 were added. 96 tests pass, and the admin flow was checked on MySQL.

## Right now

- **Every feature works.** Student side: `/student`, `/colleges`, `/colleges/{id}/labs`, `/labs/{id}/slots`, `/bookings`. Admin side: `/admin/bookings`, `/admin/labs`, `/admin/labs/new`, `/admin/slots/new`, `/admin/colleges`.
- No old templates are left. Every page uses the shared Bootstrap layout.
- Known gaps for Phase 6: 403 and 500 still show Spring's default pages, and the navbar doesn't highlight the current page.
- To run: open a **new** terminal so it picks up the environment variables, then run `.\mvnw.cmd spring-boot:run` and open http://localhost:8081.
- Admin login: `admin@labslot.local`. The password is in the Windows user environment variable `LABSLOT_ADMIN_PASSWORD`. To see it, run `[Environment]::GetEnvironmentVariable('LABSLOT_ADMIN_PASSWORD','User')`.
- Students: register at `/register`.
- To test: `.\mvnw.cmd test`.

## Next

1. Phase 6, UI and errors: friendly 403 and 500 pages, an active navbar link, a phone-width check of every page, and small polish.
2. Phase 7, Tests: compare against [08-testing.md](08-testing.md). Most are already written.
3. Phase 8, Documentation: rewrite the root README with setup, environment variables and screenshots.

## Open questions

None right now.

## Settled questions

| # | Question | Answer | Decision |
|---|---|---|---|
| Q1 | How long before a slot starts can a student still cancel an approved booking? | Up to the slot's start time | D-12 |
| Q2 | Can an admin cancel an approved booking, for example if a lab closes? | Not in the first version | D-13 |
| Q3 | Do admins belong to one college, or manage every college? | Every college | D-14 |
| Q4 | Should the old database `lab_booking_vscode` be migrated? | No. Start fresh in a new `labslot` database | D-06 |

## Environment notes

- Java 22 is installed. The project targets Java 21, which Java 22 can build.
- Maven is not installed. Use `mvnw` / `mvnw.cmd`, which downloads Maven 3.9.9 into `~/.m2/wrapper`.
- Git 2.56.1 and GitHub CLI 2.106.0 were installed with winget on 2026-11-29. Restart VS Code so they're on PATH.
- Commits use the GitHub noreply email, set in this repo's config only.
- Docker is not installed and isn't needed.
- The MySQL 8.0.41 service `MySQL80` is running on port 3306.
- The `labslot` database and user were created 2026-11-29. The password is a random 24 characters, stored only in the Windows user environment variable `LABSLOT_DB_PASSWORD`. The old `lab_booking_vscode` database is untouched.
- The MySQL `root` password is still `root`. It's no longer used by this app.
- `LABSLOT_ADMIN_EMAIL` (`admin@labslot.local`) and `LABSLOT_ADMIN_PASSWORD` (random, 16 characters) were set as Windows user environment variables on 2026-11-29. The admin account exists in the `labslot` database.
