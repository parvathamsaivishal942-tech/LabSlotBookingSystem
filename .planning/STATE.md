# Current state

**Last updated:** 2026-11-29
**Current phase:** Phases 0 (Setup) and 1 (Design) are complete. Phase 2 (Foundation) comes next, see [ROADMAP.md](ROADMAP.md)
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

## Next

1. Start Phase 2, Foundation: update `pom.xml`, add profiles and environment variables, create the `labslot` MySQL user, add the Flyway migrations, entities and repositories.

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
