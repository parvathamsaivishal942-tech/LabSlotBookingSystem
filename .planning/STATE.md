# Current state

**Last updated:** 2026-11-29
**Current phase:** Phase 1 (Design) is complete. Phase 0 (Setup) comes next, see [ROADMAP.md](ROADMAP.md)
**Project goal:** a college or portfolio project, so clean architecture, readable code, tests and docs come before hosting or operations work.

## Done

- The existing app has been analysed. Findings are in [01-current-state.md](01-current-state.md).
- The tech stack is chosen ([02-tech-stack.md](02-tech-stack.md)).
- The layered architecture is proposed ([03-architecture.md](03-architecture.md)).
- A UI direction is chosen: Thymeleaf with Bootstrap 5. Screen previews are in the architecture guide.
- The planning folder is set up.
- `.gitignore` is fixed. It used to contain a literal `\n` instead of line breaks.

- The design is reviewed, and all four open questions are settled (2026-11-29). See D-06 and D-12 to D-14 in [DECISIONS.md](DECISIONS.md).

## Next

1. Install Git, run `git init` and make a first commit of the original code. This is the baseline to roll back to.
2. Finish Phase 0: add the Maven Wrapper and check that the original app starts.
3. Start Phase 2, Foundation.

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
- Maven is not installed. The Maven Wrapper (`mvnw`) will be added so it doesn't need to be.
- Git and Docker are not installed. Git is needed before Phase 2. Docker is not needed.
- The MySQL 8.0.41 service `MySQL80` is running on port 3306.
