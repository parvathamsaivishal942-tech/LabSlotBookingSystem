# LabSlot: Lab Slot Booking System

A web app for students to book seats in **other colleges' labs**. Colleges list their labs and approve requests, and a main admin oversees everything. Seats are counted safely, even when two people click at the same moment.

Built with Spring Boot 3.5, Java 21, Spring Security, Spring Data JPA, Flyway, MySQL 8, Thymeleaf and Bootstrap 5.

![A college's booking requests, with approve, reject and report actions](docs/screenshots/10-college-requests.png)

| | |
|---|---|
| **Roles** | Student · College · Main admin |
| **Tests** | 149 passing · 93% line coverage |
| **Security** | BCrypt passwords, CSRF protection, role-based access, approval workflow for colleges |
| **Docs** | Design, 32 decisions and the roadmap in [`.planning/`](.planning/README.md) |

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
- See **My bookings** in Upcoming and Past tabs, with colour-coded status and the reason if the system cancelled a booking.
- Cancel a booking (after a confirm step) until the slot starts, and book again later.

**Colleges**
- **Register the college** and wait for the main admin's approval.
- Add their own **labs and slots**. New labs go live immediately.
- **Approve or reject** students' requests for their own labs.
- **Report a student** after a session (damaged equipment, misbehaviour, a safety rule broken, didn't show up, other).
- Remove one of their own labs.

**Main admin**
- **Approve, reject, suspend or reactivate colleges.** Students only ever see active colleges.
- See **every booking and every lab** across all colleges.
- **Remove a lab.** It's deleted if it never had a booking. Otherwise it's archived, and its upcoming bookings are cancelled with a reason the students can see.
- Review **reports** next to the student's full record across every college. Then dismiss the report, or **block the student**, either until a date or until unblocked. A block cancels their upcoming bookings and stops new ones. The student sees only the admin's reason, never the report.

**For everyone**
- One login page for all three roles, with a badge in the navbar showing whose area you're in.
- Works on phones (every page checked at 390px wide).
- Friendly 403, 404 and 500 pages that never show internal error details.

## Screenshots

| Student | College | Main admin |
|---|---|---|
| ![Student home](docs/screenshots/04-student-home.png) | ![College dashboard](docs/screenshots/09-college-dashboard.png) | ![Colleges awaiting approval](docs/screenshots/13-admin-colleges.png) |
| **Home:** next session and counts | **Dashboard:** labs, slots, waiting requests | **Colleges:** approve new registrations |
| ![Slots for a lab](docs/screenshots/06-slots.png) | ![College labs](docs/screenshots/11-college-labs.png) | ![Reports inbox](docs/screenshots/14-admin-reports.png) |
| **Slots:** seats left, Book, Full, or "You requested this" | **My labs:** add slots, remove a lab | **Reports** from colleges |
| ![Blocked notice](docs/screenshots/16-student-blocked.png) | ![Report form](docs/screenshots/12-report-form.png) | ![Student record](docs/screenshots/15-admin-student-record.png) |
| **Blocked:** only the admin's reason is shown | **Report a student** after a session | **Student record:** bookings, reports, block |

<details>
<summary>More screenshots: landing, login, college registration, lab removal, cancel reasons, validation, phone</summary>

| | |
|---|---|
| ![Landing](docs/screenshots/01-landing.png) | ![Login](docs/screenshots/02-login.png) |
| ![Register your college, with errors](docs/screenshots/03-register-college.png) | ![My bookings](docs/screenshots/07-my-bookings.png) |
| ![Cancel confirmation](docs/screenshots/08-cancel-confirm.png) | ![All labs, with a removed one](docs/screenshots/17-admin-labs.png) |
| ![Remove lab confirmation](docs/screenshots/18-remove-lab-confirm.png) | ![Cancel reason shown to the student](docs/screenshots/19-booking-cancel-reason.png) |
| ![Slot form validation](docs/screenshots/20-add-slot-validation.png) | ![College requests](docs/screenshots/10-college-requests.png) |

| Phone: student home | Phone: slots | Phone: my bookings | Phone: college requests | Phone: admin student record |
|---|---|---|---|---|
| ![](docs/screenshots/phone-student-home.png) | ![](docs/screenshots/phone-slots.png) | ![](docs/screenshots/phone-my-bookings.png) | ![](docs/screenshots/phone-college-requests.png) | ![](docs/screenshots/phone-admin-student.png) |

</details>

---

## How it's built

Each request passes through layers, and each layer has one job. A layer only talks to the layer next to it.

```mermaid
flowchart TB
    B[Browser] --> S["Spring Security<br/>login · 3 roles · CSRF"]
    S --> C["Controllers<br/>read the request, pick the page"]
    C --> SV["Services<br/>business rules, transactions, locking"]
    SV --> R["Repositories<br/>Spring Data JPA"]
    R --> DB[("MySQL<br/>schema built by Flyway")]
    C -. renders .-> V["Thymeleaf + Bootstrap pages"]
    SV -. returns .-> VR["View records<br/>(read-only data for pages)"]
```

| Layer | Package | Examples |
|---|---|---|
| Security | `config`, `security` | `SecurityConfig`, `AppUserDetailsService`, `LoginFailureHandler`, `RoleBasedSuccessHandler` |
| Controllers | `controller`, `controller.college`, `controller.admin` | `BookingController`, `CollegeBookingController`, `AdminStudentController` |
| Services | `service` | `BookingService`, `CollegeService`, `LabRemovalService`, `ReportService`, `StudentBlockService` |
| Domain | `domain` | `Booking`, `Slot`, `Lab`, `College`, `AppUser`, `StudentReport`, `StudentBlock` |
| Repositories | `repository` | `SlotRepository.findByIdForUpdate`, `AppUserRepository.findByIdForUpdate` (row locks) |
| Forms and views | `dto`, `dto.view`, `dto.validation` | `SlotForm` + `@EndAfterStart`, `BookingView`, `StudentRecordView` |

### Data model

```mermaid
erDiagram
    COLLEGES ||--o{ LABS : has
    LABS ||--o{ SLOTS : has
    SLOTS ||--o{ BOOKINGS : has
    USERS ||--o{ BOOKINGS : makes
    COLLEGES ||--o{ USERS : "home college / managed by"
    BOOKINGS ||--o| STUDENT_REPORTS : "reported in"
    USERS ||--o{ STUDENT_BLOCKS : "blocked by"
    COLLEGES {
        string status "PENDING, ACTIVE, REJECTED, SUSPENDED"
    }
    USERS {
        string email "unique, lower case"
        string password_hash "BCrypt"
        string role "STUDENT, COLLEGE or ADMIN"
    }
    LABS {
        string status "ACTIVE or ARCHIVED"
    }
    SLOTS {
        date slot_date
        int available_seats "0..total"
    }
    BOOKINGS {
        string status "PENDING, APPROVED, REJECTED, CANCELLED"
        string cancel_reason "shown to the student"
    }
    STUDENT_REPORTS {
        string category
        string status "OPEN, ACTION_TAKEN, DISMISSED"
    }
    STUDENT_BLOCKS {
        string reason "the only text the student sees"
        timestamp ends_at "empty = until unblocked"
    }
```

### Booking lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING: student books (takes a seat)
    PENDING --> APPROVED: lab's college approves, before start
    PENDING --> REJECTED: lab's college rejects (+1 seat)
    PENDING --> CANCELLED: student cancels (+1 seat)
    APPROVED --> CANCELLED: student cancels before start (+1 seat)
    PENDING --> CANCELLED: lab removed / student blocked (+1 seat, reason shown)
    APPROVED --> CANCELLED: lab removed / student blocked (+1 seat, reason shown)
    REJECTED --> [*]
    CANCELLED --> [*]
```

Only `Booking` can change a slot's seat count, and always together with a status change. That makes it impossible to return a seat twice.

### How concurrent actions are kept safe

Every action that changes seats **locks database rows first, always in the same order**: the student, then the slots (lowest ID first), then the bookings ([D-32](.planning/DECISIONS.md)). Rules are checked only once the locks are held. This means:
- A **double-clicked Book** creates exactly one booking. This was tested on MySQL with two simultaneous requests.
- A student **can't book while being blocked**. Both actions lock the student first.
- **Removing a lab** can't miss a booking that arrives at the same moment.

A bug found during real-MySQL testing: `TIMESTAMP` rounds to whole seconds, which briefly made a new block look as if it hadn't started yet. A block now counts as active from the moment it's created, and a test covers this.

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
| R10 | A request can't be approved once its slot has started, but can still be rejected. |
| R11 | Slots in the same lab can't overlap. |
| R12 | Only active colleges are shown to students, and only their accounts can log in. |
| R13 | A college account sees and changes only its own college's labs, slots, requests and reports. |
| R14 | Requests are approved or rejected by the college that owns the lab. |
| R15 | A removed lab is archived: hidden, unbookable, and its upcoming bookings are cancelled with a reason. |
| R16 | A lab that never had a booking is deleted outright. |
| R17 | A college can report a student only for an approved session at its own lab, once it has started, and only once. |
| R18 | Only the main admin can block or unblock a student. |
| R19 | A blocked student can't book, and blocking cancels their upcoming bookings. |
| R20 | A block lasts until its end date or until it's lifted. |
| R21 | A blocked student sees only the admin's reason and the end date, never the report or which college sent it. |

All rules are enforced on the server and covered by tests. Details are in [`.planning/04-domain-model.md`](.planning/04-domain-model.md).

## Security

| | How |
|---|---|
| Passwords | BCrypt hashes (`{bcrypt}$2a$…`). At least 8 characters. |
| Login | Email and password, with the same message for any failure. A pending college's "waiting for approval" message appears only after its *correct* password, so the login page never reveals which emails exist. |
| Access | `/admin/**` is for ADMIN, `/college/**` for COLLEGE, and student pages for STUDENT. Another college's data returns 404 rather than 403, so nothing leaks. |
| Forms | CSRF token on every form. Logout is a POST. |
| Sessions | A new session ID is issued at login. A college suspended mid-session is locked out of its pages at once. |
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

You don't create any tables yourself. **Flyway** builds them on the first start (migrations `V1` to `V4`).

### 3. Set environment variables

| Variable | Required | Example | Used for |
|---|---|---|---|
| `LABSLOT_DB_PASSWORD` | **yes** | `choose-a-strong-password` | The `labslot` MySQL user's password. The app won't start without it. |
| `LABSLOT_DB_USERNAME` | no | `labslot` (default) | MySQL user |
| `LABSLOT_DB_URL` | no | `jdbc:mysql://localhost:3306/labslot?serverTimezone=Asia/Kolkata` (default) | Database address |
| `LABSLOT_ADMIN_EMAIL` | for an admin | `admin@labslot.local` | The main admin account created on first start |
| `LABSLOT_ADMIN_PASSWORD` | for an admin | `another-strong-password` | That admin's password |
| `LABSLOT_COLLEGE_PASSWORD` | optional | `college-demo-password` | Dev profile only: creates a sample college account, `labs@<first word of college>.local`, for each active college |

Windows (PowerShell). These persist for your user. Open a new terminal afterwards.

```powershell
[Environment]::SetEnvironmentVariable('LABSLOT_DB_PASSWORD', 'choose-a-strong-password', 'User')
[Environment]::SetEnvironmentVariable('LABSLOT_ADMIN_EMAIL', 'admin@labslot.local', 'User')
[Environment]::SetEnvironmentVariable('LABSLOT_ADMIN_PASSWORD', 'another-strong-password', 'User')
[Environment]::SetEnvironmentVariable('LABSLOT_COLLEGE_PASSWORD', 'college-demo-password', 'User')
```

macOS and Linux:

```bash
export LABSLOT_DB_PASSWORD='choose-a-strong-password'
export LABSLOT_ADMIN_EMAIL='admin@labslot.local'
export LABSLOT_ADMIN_PASSWORD='another-strong-password'
export LABSLOT_COLLEGE_PASSWORD='college-demo-password'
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
- the main admin account from `LABSLOT_ADMIN_EMAIL` and `LABSLOT_ADMIN_PASSWORD`
- 2 colleges, 5 sample labs, and 50 slots over the next 5 days
- if `LABSLOT_COLLEGE_PASSWORD` is set, a sample college account for each college, for example `labs@cmr.local` and `labs@example.local`

### Troubleshooting

| What you see | Why | Fix |
|---|---|---|
| `'\mvnw.cmd' is not recognized` | The leading dot is missing | Run `.\mvnw.cmd spring-boot:run`, starting with `.\` |
| `Access denied for user 'labslot'@'localhost'`, then `BUILD FAILURE … exit code: 1` | The terminal doesn't have the environment variables. Terminals inside VS Code keep the environment VS Code started with, so a new terminal isn't enough. | Run `.\run-dev.cmd` instead. Or quit VS Code completely and reopen it, or load the variables with the snippet below. |
| `Could not resolve placeholder 'LABSLOT_DB_PASSWORD'` | The variable isn't set at all | Set it as in step 3 |
| `Port 8081 was already in use` | Another copy of the app is already running | Stop the other one (Ctrl+C in its terminal) |
| Browser shows `ERR_CONNECTION_REFUSED` | The app isn't running, usually because it stopped with one of the errors above | Check the terminal for the first `ERROR` line |

Load the user variables into the current PowerShell terminal without restarting:

```powershell
foreach ($n in 'LABSLOT_DB_PASSWORD','LABSLOT_ADMIN_EMAIL','LABSLOT_ADMIN_PASSWORD','LABSLOT_COLLEGE_PASSWORD') { Set-Item "Env:$n" ([Environment]::GetEnvironmentVariable($n,'User')) }
```

### 5. Try it

1. **Student:** register at `/register` choosing *CMR Engineering College*. Then **Find a lab** → *Example Institute of Technology* → a lab → **Book**.
2. **College:** log in as `labs@example.local`. Under **Requests**, **Approve** the booking. Under **My labs**, add a lab or a slot.
3. **Main admin:** log in as your admin email. Approve new colleges under **Colleges**, see everything under **Bookings** and **Labs & slots**, and handle **Reports**.
4. **New college:** register one at `/register/college`. It can log in once the main admin approves it.

---

## Tests

```powershell
.\mvnw.cmd test       # 149 tests on an in-memory H2 database in MySQL mode
.\mvnw.cmd verify     # tests plus a coverage report in target/site/jacoco/index.html
```

| Level | What's tested |
|---|---|
| Domain | Every status change for bookings, colleges, labs, reports and blocks, and seat counting |
| Services | Every business rule R1–R21, with the clock fixed at a known time |
| Web and security | What each of the three roles can open, login (including pending colleges), CSRF, form errors, error pages |
| Database | Flyway migrations V1–V4, Hibernate schema check, custom and locking queries |

These checks were also run by hand against real MySQL and in Microsoft Edge:
- the full flow for all three roles
- a double-click booking
- blocking and unblocking
- removing a lab with bookings
- every page at phone width

The test accounts were deleted afterwards. The full list is in [`.planning/08-testing.md`](.planning/08-testing.md).

## Project structure

```
src/main/java/com/labslot/
├── config/          SecurityConfig, TimeConfig (Clock), DevDataSeeder
├── security/        AppUserDetails, AppUserDetailsService, LoginFailureHandler, RoleBasedSuccessHandler
├── controller/      Home, Registration, Student, Booking, NavigationAdvice
│   ├── college/     CollegeHome, CollegeBooking, CollegeLab, CollegeReport
│   └── admin/       AdminHome, AdminBooking, AdminLab, AdminSlot, AdminCollege, AdminReport, AdminStudent
├── service/         Booking, Catalog, College, AdminCatalog, LabRemoval, Report, StudentBlock, Registration
├── repository/      Spring Data JPA repositories, including row-locking queries
├── domain/          AppUser, College, Lab, Slot, Booking, StudentReport, StudentBlock (+ status enums)
├── dto/             Forms (RegisterForm, CollegeRegisterForm, SlotForm, ReportForm, BlockForm, …), view records
└── exception/       RuleException, BookingRuleException, FieldRuleException, CollegeInactiveException,
                     NotFoundException, GlobalExceptionHandler

src/main/resources/
├── application.yml, application-dev.yml
├── db/migration/    V1 tables · V2 colleges · V3 college accounts + lab status · V4 reports + blocks
├── templates/       layout.html, fragments/, public/, student/, college/, admin/, error/
└── static/css/      app.css (small additions to Bootstrap)

.planning/           Design docs, decision log, roadmap, testing plan
docs/screenshots/    Images used in this README
run-dev.cmd          Windows start script that loads the saved environment variables
```

## What changed in the restructure

The project began as a working demo: one controller class with every route on a single line, plain-text passwords, and SQL written by hand. It was rebuilt in twelve phases, with a Git commit after each one. The original is the first commit, `baseline`.

| | Before | After |
|---|---|---|
| Structure | 1 controller class did everything | Layers: controllers → services → repositories |
| Roles | Student and one admin | Student, college (self-registered and approved) and main admin |
| Passwords | Plain text, `admin/admin123` in SQL | BCrypt. Accounts created from environment variables. |
| Forms | No CSRF protection, no validation | CSRF on every form, and Bean Validation with messages under each field |
| Seat counting | Could return seats twice, no transactions | Locked rows in one fixed order, transactions, and seats only change with a status change |
| Rules | Enforced only by which buttons a page showed | 21 rules enforced on the server and tested |
| Moderation | None | College reports, then admin review, then a block with an end date, kept as history |
| Schema | `schema.sql` ran on every start | Versioned Flyway migrations V1–V4 |
| Errors | Whitelabel error pages | Friendly 403, 404 and 500 pages |
| UI | Plain HTML | Bootstrap 5, works on phones |
| Tests | None | 149 tests, 93% line coverage |

Every design choice and its reason is logged in [`.planning/DECISIONS.md`](.planning/DECISIONS.md): 32 decisions, from "keep server-rendered pages" (D-01) to "one lock order everywhere" (D-32).

## Future work

- Email notifications for approvals, rejections, blocks and college decisions
- Editing labs and slots, and appealing a block
- Password reset and email verification
- Rate limiting on login
- CI pipeline (GitHub Actions) and Testcontainers to run tests on real MySQL
