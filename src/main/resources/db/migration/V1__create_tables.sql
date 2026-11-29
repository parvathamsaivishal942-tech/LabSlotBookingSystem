-- V1: the initial schema. See .planning/04-domain-model.md for the rules behind each constraint.
-- Never edit this file after it has run anywhere; add a V3__... file instead.

CREATE TABLE colleges (
  id        BIGINT AUTO_INCREMENT PRIMARY KEY,
  name      VARCHAR(150) NOT NULL,
  location  VARCHAR(150) NOT NULL,
  CONSTRAINT uq_colleges_name UNIQUE (name)
);

CREATE TABLE users (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  name             VARCHAR(100) NOT NULL,
  email            VARCHAR(150) NOT NULL,
  password_hash    VARCHAR(100) NOT NULL,
  role             VARCHAR(20)  NOT NULL,
  home_college_id  BIGINT NULL,
  created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_users_email UNIQUE (email),
  CONSTRAINT fk_users_college FOREIGN KEY (home_college_id) REFERENCES colleges (id),
  CONSTRAINT chk_users_role CHECK (role IN ('STUDENT', 'ADMIN'))
);

CREATE TABLE labs (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  college_id  BIGINT NOT NULL,
  name        VARCHAR(120) NOT NULL,
  capacity    INT NOT NULL,
  CONSTRAINT fk_labs_college FOREIGN KEY (college_id) REFERENCES colleges (id),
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
  CONSTRAINT fk_slots_lab FOREIGN KEY (lab_id) REFERENCES labs (id),
  CONSTRAINT chk_slots_time CHECK (end_time > start_time),
  CONSTRAINT chk_slots_seats CHECK (total_seats >= 1 AND available_seats >= 0 AND available_seats <= total_seats)
);

CREATE INDEX idx_slots_lab_date ON slots (lab_id, slot_date);

CREATE TABLE bookings (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_id  BIGINT NOT NULL,
  slot_id     BIGINT NOT NULL,
  status      VARCHAR(20) NOT NULL,
  created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  decided_at  TIMESTAMP NULL,
  decided_by  BIGINT NULL,
  CONSTRAINT fk_bookings_student FOREIGN KEY (student_id) REFERENCES users (id),
  CONSTRAINT fk_bookings_slot FOREIGN KEY (slot_id) REFERENCES slots (id),
  CONSTRAINT fk_bookings_admin FOREIGN KEY (decided_by) REFERENCES users (id),
  CONSTRAINT chk_bookings_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'))
);

CREATE INDEX idx_bookings_student ON bookings (student_id);
CREATE INDEX idx_bookings_slot_status ON bookings (slot_id, status);
