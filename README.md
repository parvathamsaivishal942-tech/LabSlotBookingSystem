# LabSlot: Lab Slot Booking System

A web app for students to book seats in **other colleges' labs**. Students find a free slot and send a request. An admin approves or rejects it. Seats are counted safely, even when two people click at the same moment.

Built with Spring Boot 3.5, Java 21, Spring Security, Spring Data JPA, Flyway, MySQL 8, Thymeleaf and Bootstrap 5.

![Student's "My bookings" page with approved, rejected and pending requests](docs/screenshots/07-my-bookings.png)

| | |
|---|---|
| **Tests** | 101 passing · 94% line coverage |
| **Security** | BCrypt passwords, CSRF protection, role-based access |
| **Docs** | Design, decisions and roadmap in [`.planning/`](.planning/README.md) |

---

## Contents

- [Features](#features)
- [Screenshots](#screenshots)
- [How it's built](#how-its-built)
- [Business rules](#business-rules)
- [Security](#security)
- [Run it locally](#run-it-locally)
- [Tests](#tests)
- [Project structure](#project-structure)
- [What changed in the restructure](#what-changed-in-the-restructure)
- [Future work](#future-work)

---

## Features

**Students**
- Register with their home college and log in with their email.
- Browse other colleges, their labs, and upcoming slots with a "seats left" bar.
- Request a seat. The seat is held while the request is pending.
- See **My bookings** in Upcoming and Past tabs, with colour-coded status.
- Cancel a booking (after a confirm step) until the slot starts, and book again later.

**Admins**
- See booking requests filtered by status, with counts for each status.
- Approve or reject a request. Rejecting frees the seat.
- Add colleges, labs and slots. Mistakes are explained under the field that caused them.

**For everyone**
- Works on phones (checked at 390px wide).
- Friendly 403, 404 and 500 pages that never show internal error details.

## Screenshots

| Student | Admin |
|---|---|
| ![Student home](docs/screenshots/04-student-home.png) | ![Booking requests](docs/screenshots/09-admin-requests.png) |
| **Home:** next session and counts | **Requests:** filter by status, approve or reject |
| ![Slots for a lab](docs/screenshots/06-slots.png) | ![Labs grouped by college](docs/screenshots/10-admin-labs.png) |
| **Slots:** seats left, Book, Full, or "You requested this" | **Labs & slots:** grouped by college |
| ![Cancel confirmation](docs/screenshots/08-cancel-confirm.png) | ![Slot form validation](docs/screenshots/11-add-slot-validation.png) |
| **Cancel** asks before doing anything | **Validation** shows each error under its field |

<details>
<summary>More screenshots: landing, login, registration, error page, phone</summary>

| | |
|---|---|
| ![Landing](docs/screenshots/01-landing.png) | ![Login](docs/screenshots/02-login.png) |
| ![Registration errors](docs/screenshots/03-register-validation.png) | ![403 page](docs/screenshots/12-forbidden.png) |

| Phone: home | Phone: slots | Phone: my bookings | Phone: admin requests |
|---|---|---|---|
| ![](docs/screenshots/phone-student-home.png) | ![](docs/screenshots/phone-slots.png) | ![](docs/screenshots/phone-my-bookings.png) | ![](docs/screenshots/phone-admin-requests.png) |

</details>

---

## How it's built

Each request passes through layers, and each layer has one job. A layer only talks to the layer next to it.

```mermaid
flowchart TB
    B[Browser] --> S["Spring Security<br/>login · roles · CSRF"]
    S --> C["Controllers<br/>read the request, pick the page"]
    C --> SV["Services<br/>business rules, transactions, locking"]
    SV --> R["Repositories<br/>Spring Data JPA"]
    R --> DB[("MySQL<br/>schema built by Flyway")]
    C -. renders .-> V["Thymeleaf + Bootstrap pages"]
    SV -. returns .-> VR["View records<br/>(read-only data for pages)"]
```

| Layer | Package | Examples |
|---|---|---|
| Security | `config`, `security` | `SecurityConfig`, `AppUserDetailsService`, `RoleBasedSuccessHandler` |
| Controllers | `controller`, `controller.admin` | `BookingController`, `AdminBookingController` |
| Services | `service` | `BookingService`, `CatalogService`, `AdminCatalogService`, `RegistrationService` |
| Domain | `domain` | `Booking`, `Slot`, `Lab`, `College`, `AppUser` |
| Repositories | `repository` | `SlotRepository.findByIdForUpdate` (row lock) |
| Forms and views | `dto`, `dto.view`, `dto.validation` | `SlotForm` + `@EndAfterStart`, `BookingView` |

### Data model

```mermaid
erDiagram
    COLLEGES ||--o{ LABS : has
    LABS ||--o{ SLOTS : has
    SLOTS ||--o{ BOOKINGS : has
    USERS ||--o{ BOOKINGS : makes
    COLLEGES ||--o{ USERS : "is home college of"
    USERS {
        bigint id
        string email "unique, lower case"
        string password_hash "BCrypt"
        string role "STUDENT or ADMIN"
    }
    SLOTS {
        date slot_date
        time start_time
        time end_time
        int total_seats
        int available_seats "0..total"
    }
    BOOKINGS {
        string status "PENDING, APPROVED, REJECTED, CANCELLED"
        timestamp decided_at
    }
```

### Booking lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING: student books (takes a seat)
    PENDING --> APPROVED: admin approves, before start
    PENDING --> REJECTED: admin rejects (+1 seat)
    PENDING --> CANCELLED: student cancels (+1 seat)
    APPROVED --> CANCELLED: student cancels before start (+1 seat)
    REJECTED --> [*]
    CANCELLED --> [*]
```

Only `Booking` can change a slot's seat count, and always together with a status change. That makes it impossible to return a seat twice.

### How double-clicks are handled

`BookingService.book()` **locks the slot's database row first** (`SELECT … FOR UPDATE`), then checks the rules, then saves. A second click on the same slot waits for the lock, then sees the first booking and is refused. This was tested on MySQL: two simultaneous requests produced exactly one booking. The reason for locking *first* is explained in [decision D-22](.planning/DECISIONS.md).

## Business rules

| # | Rule |
|---|---|
| R1 | Students can only book labs at colleges other than their own, even by typing a URL. |
| R2 | A slot can't be booked once it has started (Asia/Kolkata time). |
| R3 | A student holds at most one active (pending or approved) booking per slot. |
| R4 | Free seats always stay between 0 and the slot's total. |
| R5 | A seat is returned exactly once per booking. |
| R6 | Students can only see and cancel their own bookings. |
| R7 | A slot's seats can't exceed its lab's capacity. |
| R8 | A slot's end time is after its start time. |
| R9 | After cancelling, a student can book the same slot again. |
| R10 | Admins can't approve a request once its slot has started, but can still reject it. |
| R11 | Slots in the same lab can't overlap. |

All rules are enforced on the server and covered by tests. Details are in [`.planning/04-domain-model.md`](.planning/04-domain-model.md).

## Security

| | How |
|---|---|
| Passwords | BCrypt hashes (`{bcrypt}$2a$…`). At least 8 characters. |
| Login | Email and password. The same message for any failure, so the page doesn't reveal which emails have accounts. |
| Access | `/admin/**` is for ADMIN. Student pages are for STUDENT. Everything else is public. |
| Forms | CSRF token on every form. Logout is a POST. |
| Sessions | A new session ID is issued at login. |
| Input | Bean Validation on every form. Forms never bind to entities, so nobody can set their own role. |
| Secrets | No passwords in the code. Database and admin credentials come from environment variables. |
| Database | A dedicated MySQL user that can only access the app's database. |
| Errors | Custom error pages. Stack traces are never shown. |

---

## Run it locally

### 1. Prerequisites

- **Java 21 or newer**
- **MySQL 8**, running
- Maven is **not** needed, because the project includes the Maven Wrapper (`mvnw`)

### 2. Create the database and user (once)

In the MySQL command line or MySQL Workbench, logged in as an admin user:

```sql
CREATE DATABASE labslot CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'labslot'@'localhost' IDENTIFIED BY 'choose-a-strong-password';
GRANT ALL PRIVILEGES ON labslot.* TO 'labslot'@'localhost';
FLUSH PRIVILEGES;
```

You don't create any tables yourself. **Flyway** builds them on the first start.

### 3. Set environment variables

| Variable | Required | Example | Used for |
|---|---|---|---|
| `LABSLOT_DB_PASSWORD` | **yes** | `choose-a-strong-password` | The `labslot` MySQL user's password. The app won't start without it. |
| `LABSLOT_DB_USERNAME` | no | `labslot` (default) | MySQL user |
| `LABSLOT_DB_URL` | no | `jdbc:mysql://localhost:3306/labslot?serverTimezone=Asia/Kolkata` (default) | Database address |
| `LABSLOT_ADMIN_EMAIL` | for an admin | `admin@labslot.local` | The admin account created on first start |
| `LABSLOT_ADMIN_PASSWORD` | for an admin | `another-strong-password` | That admin's password |
| `LABSLOT_COLLEGE_PASSWORD` | optional | `college-demo-password` | Dev profile only: creates a sample college account, `labs@<first word of college>.local`, for each active college |

Windows (PowerShell). These persist for your user. Open a new terminal afterwards.

```powershell
[Environment]::SetEnvironmentVariable('LABSLOT_DB_PASSWORD', 'choose-a-strong-password', 'User')
[Environment]::SetEnvironmentVariable('LABSLOT_ADMIN_EMAIL', 'admin@labslot.local', 'User')
[Environment]::SetEnvironmentVariable('LABSLOT_ADMIN_PASSWORD', 'another-strong-password', 'User')
```

macOS and Linux:

```bash
export LABSLOT_DB_PASSWORD='choose-a-strong-password'
export LABSLOT_ADMIN_EMAIL='admin@labslot.local'
export LABSLOT_ADMIN_PASSWORD='another-strong-password'
```

### 4. Start the app

On Windows, the simplest way is the helper script. It loads your saved `LABSLOT_*` variables itself, so it works in any terminal, including VS Code terminals opened before you set them:

```powershell
.\run-dev.cmd
```

Or call Maven directly:

```powershell
.\mvnw.cmd spring-boot:run      # Windows
```
```bash
./mvnw spring-boot:run          # macOS and Linux
```

Open **http://localhost:8081**. The first run downloads dependencies, so it needs internet.

On first start in the `dev` profile (the default), the app creates:
- the admin account from `LABSLOT_ADMIN_EMAIL` and `LABSLOT_ADMIN_PASSWORD`
- 2 colleges, 5 sample labs, and 50 slots over the next 5 days

### Troubleshooting

| What you see | Why | Fix |
|---|---|---|
| `'\mvnw.cmd' is not recognized` | The leading dot is missing | Run `.\mvnw.cmd spring-boot:run`, starting with `.\` |
| `Access denied for user 'labslot'@'localhost'`, then `BUILD FAILURE … exit code: 1` | The terminal doesn't have the environment variables. Terminals inside VS Code keep the environment VS Code started with, so a new terminal isn't enough. | Run `.\run-dev.cmd` instead. Or quit VS Code completely and reopen it, or load the variables with the snippet below. |
| `Could not resolve placeholder 'LABSLOT_DB_PASSWORD'` | The variable isn't set at all | Set it as in step 3 |
| Browser shows `ERR_CONNECTION_REFUSED` | The app isn't running, usually because it stopped with one of the errors above | Check the terminal for the first `ERROR` line |

Load the user variables into the current PowerShell terminal without restarting:

```powershell
foreach ($n in 'LABSLOT_DB_PASSWORD','LABSLOT_ADMIN_EMAIL','LABSLOT_ADMIN_PASSWORD') { Set-Item "Env:$n" ([Environment]::GetEnvironmentVariable($n,'User')) }
```

### 5. Try it

1. **Register** a student at `/register`, choosing *CMR Engineering College*.
2. **Find a lab** → *Example Institute of Technology* → a lab → **Book**.
3. **Log out**, then log in as the admin. You land on pending **Requests**.
4. **Approve** or **Reject**, then log back in as the student to see the result.

---

## Tests

```powershell
.\mvnw.cmd test       # 101 tests on an in-memory H2 database in MySQL mode
.\mvnw.cmd verify     # tests plus a coverage report in target/site/jacoco/index.html
```

| Level | What's tested |
|---|---|
| Domain | Every status change, and seat counting (no seat is ever returned twice) |
| Services | Every business rule R1–R11, with the clock fixed at a known time |
| Web and security | Who can open what, login and logout, CSRF, form errors, friendly error pages |
| Database | Flyway migrations, Hibernate schema check, custom queries |

The full list is in [`.planning/08-testing.md`](.planning/08-testing.md), including the manual MySQL double-click check and the phone-width browser check.

## Project structure

```
src/main/java/com/labslot/
├── config/          SecurityConfig, TimeConfig (Clock), DevDataSeeder
├── security/        AppUserDetails, AppUserDetailsService, RoleBasedSuccessHandler
├── controller/      Home, Registration, Student, Booking, NavigationAdvice
│   └── admin/       AdminHome, AdminBooking, AdminLab, AdminSlot, AdminCollege
├── service/         BookingService, CatalogService, AdminCatalogService, RegistrationService
├── repository/      Spring Data JPA repositories
├── domain/          Entities: AppUser, College, Lab, Slot, Booking (+ Role, BookingStatus)
├── dto/             Forms (RegisterForm, SlotForm, …), view records, @EndAfterStart
└── exception/       BookingRuleException, FieldRuleException, NotFoundException, GlobalExceptionHandler

src/main/resources/
├── application.yml, application-dev.yml
├── db/migration/    V1__create_tables.sql, V2__seed_colleges.sql
├── templates/       layout.html, fragments/, public/, student/, admin/, error/
└── static/css/      app.css (small additions to Bootstrap)

.planning/           Design docs, decision log, roadmap, testing plan
docs/screenshots/    Images used in this README
```

## What changed in the restructure

The project began as a working demo: one controller class with every route on a single line, plain-text passwords, and SQL written by hand. It was rebuilt in phases, with a Git commit after each one. The original is the first commit, `baseline`.

| | Before | After |
|---|---|---|
| Structure | 1 controller class did everything | Layers: controllers → services → repositories |
| Passwords | Plain text, `admin/admin123` in SQL | BCrypt. Admin created from environment variables. |
| Forms | No CSRF protection, no validation | CSRF on every form, and Bean Validation with messages under each field |
| Seat counting | Could return seats twice, no transactions | Locked rows, transactions, and seats only change with a status change |
| Rules | Enforced only by which buttons a page showed | Enforced on the server and tested |
| Schema | `schema.sql` ran on every start | Versioned Flyway migrations |
| Errors | Whitelabel error pages | Friendly 403, 404 and 500 pages |
| UI | Plain HTML | Bootstrap 5, works on phones |
| Tests | None | 101 tests, 94% line coverage |

Every design choice and its reason is logged in [`.planning/DECISIONS.md`](.planning/DECISIONS.md). There are 22 decisions, from "keep server-rendered pages" (D-01) to "lock first, read second" (D-22).

## Future work

- Email notifications when a request is approved or rejected
- Admins tied to one college, so each college manages its own labs
- Admin cancellation of approved bookings (for example when a lab closes), with a reason shown to the student
- Editing and deleting labs and slots
- Password reset and email verification
- Rate limiting on login
- CI pipeline (GitHub Actions) and Testcontainers to run tests on real MySQL
