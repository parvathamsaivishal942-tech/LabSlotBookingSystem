# Testing

**101 tests, all passing. Coverage is 94.4% of lines and 78% of branches** (JaCoCo, 2026-11-29).

- Run the tests: `.\mvnw.cmd test`
- Run the tests and build a coverage report: `.\mvnw.cmd verify`, then open `target/site/jacoco/index.html`

Tests run on H2 in MySQL mode under the `test` profile (D-10). Flyway runs the same migrations as on MySQL, and Hibernate checks the schema (`ddl-auto=validate`). Tests that depend on "now" use `FixedClockConfig`, which pins the time to 1 Jan 2030, 09:00 Asia/Kolkata (D-20). Each test runs in a transaction that is rolled back, so tests don't affect each other.

## Unit tests (no Spring, milliseconds)

| Class | Tests | What it proves |
|---|---|---|
| `domain/SlotTest` | 6 | Seats never go below 0 or above the total. Time and capacity checks in the constructor. When a slot counts as started. |
| `domain/BookingTest` | 12 | Every allowed status change. Every refused change. A seat is returned exactly once (bugs B1 and B2). R10. D-12. |
| `dto/validation/EndAfterStartValidatorTest` | 3 | End time before or equal to the start time is reported on the `endTime` field (R8). |

## Database tests

| Class | Tests | What it proves |
|---|---|---|
| `repository/RepositoryTest` | 7 | The Flyway seed. Own college excluded (R1). Upcoming slots in date and time order. The locked slot load. The active-booking check ignores cancelled bookings (R3, R9). Ownership lookup (R6). Emails stored in lower case and unique. |

## Service tests (Spring, H2, fixed clock)

| Class | Tests | Rules covered |
|---|---|---|
| `service/BookingServiceTest` | 14 | R1, R2, R3, R4 (full slot), R6, R9. Cancelling twice (B2). The slot list hides started slots and marks requested ones. Home page counts. Booking order. |
| `service/AdminServiceTest` | 13 | Approve and reject, including who decided and when. B1 end to end. R10. Request filter and counts. R7, R11, no slots in the past, unique lab and college names, labs grouped by college. |
| `config/DevDataSeederTest` | 1 | The admin is created from settings with a BCrypt password, 5 labs and 50 slots are added, and running it again adds nothing (D-11). |

## Web and security tests (Spring, MockMvc)

| Class | Tests | What it proves |
|---|---|---|
| `security/SecurityRulesTest` | 13 | Public, student and admin access. Login by email (case-insensitive), with the same error for a wrong email or password (S12). CSRF is required (S5). Logout is a POST (S7). Passwords stored as BCrypt (S1). |
| `controller/RegistrationControllerTest` | 7 | Valid registration. Duplicate email. Password rules. Every field's validation. Unknown college. Can't register as an admin (S11). |
| `controller/StudentPagesTest` | 10 | Every student page renders real data. Book, refuse and cancel through the web. A friendly 404. CSRF on booking. |
| `controller/AdminPagesTest` | 11 | The requests list, approve and reject, deciding twice, the status filter fallback, add lab, slot and college forms with errors under each field. |
| `controller/ErrorAndNavigationTest` | 4 | Friendly 403 and 500 pages with no exception details (S10). R6 through the web. The current navbar link is highlighted. |
| `LabSlotBookingApplicationTests` | 1 | The whole app starts. |

## Checked by hand (scripts in the session scratchpad, not in the repo)

These checks need a real browser or real MySQL. They were run on 2026-11-29 against the local `labslot` database, and every test account and booking was deleted afterwards.

| Check | Result |
|---|---|
| Student flow on MySQL: register, browse, book, cancel | Passed |
| **Double-click booking on MySQL**: two simultaneous requests for one slot | Exactly one booking was saved and the seats dropped by 1. The second request waited for the lock, then was refused (D-22). |
| Admin flow on MySQL: approve, reject, decide twice, add a slot, slot validation | Passed |
| Every page at phone width (390px) in Microsoft Edge, using Playwright | All 16 pages fit after fixing one overflow bug (a `visually-hidden` table header). The phone menu opens. |

## Not covered

- MySQL-specific locking in automated tests. H2 locks differently, so the double-click check above was done by hand on MySQL.
- Automated visual regression. Screenshots in `docs/screenshots/` were checked by eye.
