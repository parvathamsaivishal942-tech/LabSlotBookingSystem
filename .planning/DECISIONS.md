# Decisions

Add new entries at the bottom. Never delete an entry. If a decision changes, add a new one and mark the old one "Replaced by D-xx".

---

### D-01: Keep server-rendered pages with Thymeleaf and Bootstrap 5
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** One app and one deploy, with CSRF protection and sessions working out of the box. A React front end would roughly double the work and add token handling and CORS for little gain in a portfolio project.
**Rejected:** a React single-page app with a REST API; Thymeleaf with htmx.

### D-02: Aim at a college or portfolio project, not a real deployment
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** This is how the project will be used. Clean code, tests and docs come before hosting, email notifications and monitoring.

### D-03: Split the code into layers: controller, service, repository
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** Today `WebController` does every job, which makes bugs hard to find and the code impossible to test. Each layer now gets one job, and it may only call the layer directly below it.

### D-04: Use Spring Data JPA instead of JdbcTemplate
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** Typed entities instead of `Map<String,Object>`, query methods named after what they fetch, and business rules that can live on the entity itself (for example `Booking.cancelByStudent()`).

### D-05: Use Flyway to build the database
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** Today `schema.sql` runs on every start. Flyway's numbered migrations run once each, in order, so schema changes are versioned and repeatable.

### D-06: Start from a fresh `labslot` database
**Date:** 2026-11-29 · **Status:** Accepted (Q4)
**Why:** The current `lab_booking_vscode` database holds only seed data. Starting fresh avoids Flyway baselining. The old database is left untouched as a backup.

### D-07: Keep students and admins in one `users` table with a `role` column
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** Spring Security then needs only one login page and one user lookup. `home_college_id` is required for students and empty for admins.

### D-08: Lock the slot row while booking
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** Two students taking the last seat, or a double-clicked cancel, must not corrupt the seat count. `BookingService` loads the slot with a `PESSIMISTIC_WRITE` lock inside a `@Transactional` method. This is easier to explain than optimistic locking with `@Version` and retries, and it is plenty fast at this scale.

### D-09: Allow at most one active booking per student per slot, enforced in the service
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** Today's `UNIQUE(student_id, slot_id)` also blocks rebooking after a cancel. A booking is "active" when it is PENDING or APPROVED. MySQL has no partial unique indexes, so the service checks for an active booking while it holds the slot lock (D-08).

### D-10: Run tests on H2 in MySQL mode, not Testcontainers
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** Docker isn't installed. H2 runs in memory and starts in seconds. The trade-off is that MySQL-specific behaviour, such as locking details, isn't tested exactly.

### D-11: Create the admin account with a dev-only seeder, not a SQL insert
**Date:** 2026-11-29 · **Status:** Accepted, with the variable names amended by D-16
**Why:** A password hash or a default password should never be in a migration file. When the `dev` profile is active, a seeder creates the admin from the `LABSLOT_ADMIN_USERNAME` and `LABSLOT_ADMIN_PASSWORD` environment variables, but only if no admin exists yet.

### D-12: Students can cancel an approved booking until the slot starts
**Date:** 2026-11-29 · **Status:** Accepted (Q1)
**Why:** This is the simplest rule to explain and to test. "Starts" means the slot's date and start time in Asia/Kolkata time. A PENDING booking can also be cancelled until the slot starts.

### D-13: Admins can't cancel bookings in the first version
**Date:** 2026-11-29 · **Status:** Accepted (Q2)
**Why:** Admins only approve or reject PENDING bookings. Cancelling an approved booking for a closed lab would need a reason and a way to tell the student. That's future work, and the README will list it.

### D-14: Admins manage every college
**Date:** 2026-11-29 · **Status:** Replaced by D-23 and D-24
**Why:** This matches today's app and keeps roles simple: there is one ADMIN role with no college attached. Admins tied to a single college are future work.

### D-15: Don't use Lombok
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** Entities are small, and explicit getters make the code easier for reviewers and new contributors to read. There is also no annotation-processor setup to get wrong in VS Code.
**Update (Phase 3):** Form DTOs are plain classes with getters and setters, not records. Thymeleaf's `th:field` and Spring's form binding work most reliably with JavaBean properties.

### D-16: Everyone logs in with their email address
**Date:** 2026-11-29 · **Status:** Accepted (amends D-11)
**Why:** The `users` table has one unique `email` column, so one login field fits both roles. The dev seeder reads `LABSLOT_ADMIN_EMAIL` and `LABSLOT_ADMIN_PASSWORD` instead of a username. Emails are stored trimmed and in lower case.

### D-17: `Booking.pending()` takes the seat itself
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** Taking a seat and creating a booking must always happen together. `Slot.takeSeat()` and `Slot.returnSeat()` are package-private, so only `Booking` can change seats, and only alongside a status change. This makes rules R4 and R5 impossible to break from a service.

### D-18: Remove the old controller and `schema.sql` in Phase 2
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** The old `WebController` queries tables (`students`, `admins`) that no longer exist in the new schema. From Phase 2 until Phases 4–5, the app starts and the tests pass, but it has no working pages. The old code stays in the `baseline` commit for reference. The old templates stay until Phases 4–5 replace them.

### D-19: Build the shared layout in Phase 3, not Phase 6
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** The login and register pages needed a frame, and every page from Phase 4 on would otherwise be written twice. `layout.html` takes each page's `<title>` and `<main>` through a fragment, so it needs no extra layout library. Phase 6 still covers error pages and final polish.

### D-21: Services return view records, not entities
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** `open-in-view` is off, so a template that reads a lazy relation such as `booking.slot.lab.name` after the transaction ends would crash. Services build small read-only records in `dto/view/` (`BookingView`, `SlotView` and others) inside the transaction. Templates read only those records. Rule-derived flags like `cancellable` and `rebookable` are worked out once, in Java, so pages never re-implement rules.

### D-22: Lock first, read second
**Date:** 2026-11-29 · **Status:** Accepted (extends D-08)
**Why:** MySQL's default isolation (REPEATABLE READ) fixes a transaction's snapshot at its first normal read. If `book()` read the student before locking the slot, a double-click's second request could miss the booking the first one just committed. So every changing method makes a locking read as its first database call: `book()` locks the slot, `cancel()` locks the booking and then its slot. The lock covers only the slot row (no join fetch), so other slots in the same lab aren't blocked. Checked on MySQL: two simultaneous requests produced exactly one booking.

### D-23: Add a third role, COLLEGE, with one account per college
**Date:** 2026-11-29 · **Status:** Accepted (replaces D-14)
**Why:** The user wants colleges to manage their own labs. There are now three roles: STUDENT, COLLEGE (a college's lab coordinator, tied to one college) and ADMIN (the main admin, who oversees everything). COLLEGE accounts reuse the `users.home_college_id` column, which means "the college this account belongs to" for both students and college accounts, so no new column is needed.

### D-24: The lab's college approves or rejects booking requests
**Date:** 2026-11-29 · **Status:** Accepted (user's choice)
**Why:** The college that owns a lab knows whether it's really free. The main admin can still see every booking, read-only, but no longer approves them. This becomes rule R14.

### D-25: Colleges register themselves and wait for the main admin's approval
**Date:** 2026-11-29 · **Status:** Accepted (user's choice)
**Why:** This stops fake or duplicate colleges. A new college and its account start as PENDING. Until the main admin approves the college, the account can't log in (it sees "waiting for approval") and students can't see or choose the college. The main admin can also reject or suspend a college. Login stays on the single shared page (D-16), with a "Register your college" link added.

### D-26: A college's new labs go live immediately
**Date:** 2026-11-29 · **Status:** Accepted (user's choice)
**Why:** The college itself was already approved (D-25), so a second review step per lab would add clicks without adding safety. The main admin can archive any lab afterwards (D-27).

### D-27: "Delete a lab" archives it, and only labs that never had a booking are truly deleted
**Date:** 2026-11-29 · **Status:** Accepted (user's choice)
**Why:** A real delete would erase booking history, and the database's foreign keys block it anyway while bookings point at the lab. Archiving hides the lab from students, cancels its upcoming PENDING and APPROVED bookings with a reason the student can see, returns their seats, and keeps past bookings for the record. A lab that never had a booking is deleted outright, along with its slots. Both the main admin and the lab's own college can archive a lab.

### D-28: Colleges report students through a booking, and only the main admin can block
**Date:** 2026-11-29 · **Status:** Accepted (user's request and choices)
**Why:** A report is filed from a specific booking at the reporting college's lab, once the slot has started. Colleges can't report students they never hosted, and every report points to a real session. Categories are: damaged equipment, misbehaviour, safety rule broken, didn't show up (no-shows included at the user's request), and other. Only the main admin can block, which gives one fair decision-maker who sees the student's whole record across colleges.

### D-29: Blocking cancels the student's upcoming bookings
**Date:** 2026-11-29 · **Status:** Accepted (user's choice)
**Why:** A blocked student shouldn't keep seats others could use. Upcoming PENDING and APPROVED bookings are cancelled with the reason "Account blocked by admin", and their seats are returned. This uses the same lock order as the rest of the app (D-22). The student can still log in to see their bookings and the block notice.

### D-30: The admin chooses how long a block lasts
**Date:** 2026-11-29 · **Status:** Accepted (user's choice)
**Why:** The admin either sets an end date, after which the block lifts automatically, or leaves it open until they unblock manually. Blocks are kept in their own `student_blocks` table rather than as a flag on `users`, so the full history stays visible to the admin. A block is active when it hasn't been lifted and its end date hasn't passed. This is checked against the `Clock` when booking, so no scheduled job is needed.

### D-31: Blocked students see only the admin's reason
**Date:** 2026-11-29 · **Status:** Accepted (user's choice)
**Why:** The student sees the reason the admin wrote and the end date, if any. They never see the college's report text or which college reported them. This protects colleges from retaliation and keeps the admin's wording as the official decision.

### D-32: One lock order everywhere: student → slots (lowest id first) → bookings
**Date:** 2026-11-30 · **Status:** Accepted (refines D-22)
**Why:** From Phase 10 on, several actions change seats on many rows at once: cancel, approve and reject, archiving a lab (all its slots and bookings), and blocking a student (all their upcoming bookings). If two actions locked the same rows in different orders, each could wait for the other forever, which MySQL would end by failing one request. Using one order everywhere prevents that. Cancel, approve and reject now read the booking's slot id first (that read finds an id and decides nothing), then lock the slot, then the booking. Every rule is checked only after the locks are held, so D-22's guarantee still applies.

### D-20: Use a `Clock` bean for "now"
**Date:** 2026-11-29 · **Status:** Accepted
**Why:** Rules R2 and D-12 depend on the current time in Asia/Kolkata. Services read `LocalDateTime.now(clock)` instead of the system time, so tests can set a fixed time and the time zone comes from one setting (`labslot.time-zone`).
