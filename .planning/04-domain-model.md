# Domain model and business rules

## Entities and relationships

```
College 1 ──── * Lab 1 ──── * Slot 1 ──── * Booking * ──── 1 AppUser
   1                                                             │
   └──────────────────── * AppUser (home college, students only) ┘
```

| Entity | Fields | Notes |
|---|---|---|
| `College` | id, name, location | `name` is unique |
| `AppUser` | id, name, email, passwordHash, role, homeCollege, createdAt | `email` is unique and stored in lower case. `homeCollege` is required for STUDENT and empty for ADMIN. |
| `Role` (enum) | STUDENT, ADMIN | |
| `Lab` | id, college, name, capacity | `(college, name)` is unique. `capacity ≥ 1`. |
| `Slot` | id, lab, date, startTime, endTime, totalSeats, availableSeats | `endTime > startTime`, `1 ≤ totalSeats ≤ lab.capacity`, `0 ≤ availableSeats ≤ totalSeats` |
| `Booking` | id, student, slot, status, createdAt, decidedAt, decidedBy | |
| `BookingStatus` (enum) | PENDING, APPROVED, REJECTED, CANCELLED | |

## Draft schema (`V1__create_tables.sql`)

```sql
CREATE TABLE colleges (
  id        BIGINT AUTO_INCREMENT PRIMARY KEY,
  name      VARCHAR(150) NOT NULL UNIQUE,
  location  VARCHAR(150) NOT NULL
);

CREATE TABLE users (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  name             VARCHAR(100) NOT NULL,
  email            VARCHAR(150) NOT NULL UNIQUE,
  password_hash    VARCHAR(100) NOT NULL,
  role             VARCHAR(20)  NOT NULL,
  home_college_id  BIGINT NULL,
  created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_users_college FOREIGN KEY (home_college_id) REFERENCES colleges(id),
  CONSTRAINT chk_users_role CHECK (role IN ('STUDENT','ADMIN'))
);

CREATE TABLE labs (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  college_id  BIGINT NOT NULL,
  name        VARCHAR(120) NOT NULL,
  capacity    INT NOT NULL,
  CONSTRAINT fk_labs_college FOREIGN KEY (college_id) REFERENCES colleges(id),
  CONSTRAINT uq_labs_college_name UNIQUE (college_id, name),
  CONSTRAINT chk_labs_capacity CHECK (capacity >= 1)
);

CREATE TABLE slots (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  lab_id           BIGINT NOT NULL,
  slot_date        DATE NOT NULL,
  start_time       TIME NOT NULL,
  end_time         TIME NOT NULL,
  total_seats      INT NOT NULL,
  available_seats  INT NOT NULL,
  CONSTRAINT fk_slots_lab FOREIGN KEY (lab_id) REFERENCES labs(id),
  CONSTRAINT chk_slots_time  CHECK (end_time > start_time),
  CONSTRAINT chk_slots_seats CHECK (total_seats >= 1 AND available_seats BETWEEN 0 AND total_seats),
  INDEX idx_slots_lab_date (lab_id, slot_date)
);

CREATE TABLE bookings (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_id   BIGINT NOT NULL,
  slot_id      BIGINT NOT NULL,
  status       VARCHAR(20) NOT NULL,
  created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  decided_at   TIMESTAMP NULL,
  decided_by   BIGINT NULL,
  CONSTRAINT fk_bookings_student FOREIGN KEY (student_id) REFERENCES users(id),
  CONSTRAINT fk_bookings_slot    FOREIGN KEY (slot_id)    REFERENCES slots(id),
  CONSTRAINT fk_bookings_admin   FOREIGN KEY (decided_by) REFERENCES users(id),
  CONSTRAINT chk_bookings_status CHECK (status IN ('PENDING','APPROVED','REJECTED','CANCELLED')),
  INDEX idx_bookings_student (student_id),
  INDEX idx_bookings_slot_status (slot_id, status)
);
```

The rule "seats ≤ lab capacity" spans two tables, so it is enforced in `AdminCatalogService` rather than with a `CHECK`.

## Booking lifecycle

```
            admin approves
  PENDING ─────────────────▶ APPROVED
     │                          │
     │ admin rejects            │ student cancels (before the slot starts)
     │ (+1 seat)                │ (+1 seat)
     ▼                          ▼
  REJECTED                  CANCELLED
  (final)                   (final)
     ▲
     └─ PENDING ── student cancels (+1 seat) ──▶ CANCELLED
```

| From | To | Who | Seat change |
|---|---|---|---|
| (none) | PENDING | Student | −1 |
| PENDING | APPROVED | Admin, before the slot starts (R10) | none |
| PENDING | REJECTED | Admin | +1 |
| PENDING | CANCELLED | Student who owns it | +1 |
| APPROVED | CANCELLED | Student who owns it, before the slot starts | +1 |

Every other change is refused with a `BookingRuleException`. REJECTED and CANCELLED are final.

## Business rules

| # | Rule | Enforced in |
|---|---|---|
| R1 | A student may only book a slot at a college other than their home college. | `BookingService.book` |
| R2 | A slot can only be booked before it starts (date plus start time, Asia/Kolkata time). | `BookingService.book` |
| R3 | A student has at most one active (PENDING or APPROVED) booking per slot. | `BookingService.book`, under the slot lock |
| R4 | A slot never has fewer than 0 or more than `totalSeats` free seats. | `Slot.takeSeat()` and `Slot.returnSeat()`, plus a DB `CHECK` |
| R5 | A seat is returned exactly once per booking. | The status changes above |
| R6 | Students can only see and cancel their own bookings. | `BookingService.cancel` checks the owner |
| R7 | A slot's `totalSeats` can't exceed its lab's `capacity`. | `AdminCatalogService.createSlot` |
| R8 | A slot's end time is after its start time, and its date isn't in the past. | `SlotForm` validation and a DB `CHECK` |
| R9 | A cancelled student may book the same slot again. | Follows from R3 |
| R10 | An admin can't approve a request once its slot has started, but can still reject it. | `Booking.approve()` |
| R11 | Two slots in the same lab can't overlap on the same day. Back-to-back is fine. | `AdminCatalogService.createSlot`, using `SlotRepository.existsOverlapping` |
