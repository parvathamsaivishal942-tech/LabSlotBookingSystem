# How the app works today

This is a snapshot of the original code, taken 2026-11-29, before the restructure.

## Overview

- Spring Boot 3.5.7, Java 21, Thymeleaf, `JdbcTemplate`, MySQL 8.
- One controller, `WebController.java`, handles all 20 routes. Most methods are written on a single line.
- `schema.sql` creates 6 tables (`colleges`, `students`, `admins`, `labs`, `slots`, `bookings`) on every start. It seeds 2 colleges and the `admin/admin123` account.
- 11 Thymeleaf templates and a single `style.css`.
- Login is checked by hand through the `studentId` and `adminId` session attributes.
- No tests, and no Git history.

## What's already good

- Every query uses `?` parameters, so there is no SQL injection.
- Every template uses `th:text`, never `th:utext`, so there is no stored XSS.
- `UPDATE ... WHERE available_seats > 0` stops overbooking even without a transaction.
- The schema has sensible foreign keys.

## Bugs

| # | Bug | Where |
|---|---|---|
| B1 | Cancelling a REJECTED booking gives its seat back a second time. The page hides the button, but the server doesn't check. | `cancel`, WebController.java line 24 |
| B2 | No transactions. A double-clicked cancel or a simultaneous reject can return a seat twice. | `book`, `cancel`, `decide` |
| B3 | In `book`, the `catch` block adds a seat back even when taking the seat was the step that failed. | line 22 |
| B4 | A student can never rebook a slot after cancelling, because `UNIQUE(student_id, slot_id)` still matches the cancelled row. | `schema.sql` |
| B5 | Students can book their own college or a slot in the past by typing the URL. Only the pages enforce these rules. | `/college/{id}`, `/book/{id}` |
| B6 | An unknown ID returns a Whitelabel 500 page, because `queryForMap` throws. | lines 20–21 |
| B7 | Adding a slot doesn't check that the end time is after the start time, that seats fit the lab's capacity, or that the lab ID exists. | `addslot`, line 29 |
| B8 | Every registration failure is reported as "Email may already exist." | `reg`, line 15 |
| B9 | The admin booking list has no `ORDER BY`. | line 30 |

## Security issues

| # | Issue |
|---|---|
| S1 | Passwords are stored and compared as plain text. |
| S2 | No CSRF protection on any form. |
| S3 | The session ID isn't changed at login (session fixation). |
| S4 | Logout is a GET request. |
| S5 | The database credentials `root/root` and the seeded admin `admin/admin123` are written in source files. |

## Mismatches between the README and the code

- The README says to replace `CHANGE_ME`, but `application.properties` already contains `root`.
- The README warns about backing up `lab_management`, but the app uses `lab_booking_vscode`.
- `.gitignore` held a literal `\n` instead of line breaks. This is now fixed.

## Score at the start

About 6/10 as a learning project and 3/10 as something deployable. The breakdown is in the architecture guide.
