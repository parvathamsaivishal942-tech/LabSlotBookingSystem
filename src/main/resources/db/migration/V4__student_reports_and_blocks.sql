-- V4: colleges report students, the main admin blocks them (D-28 to D-31, rules R17-R21).
-- Written to run on both MySQL 8 and H2 (tests).

-- One report per booking, filed by the college that owns the booking's lab (R17).
CREATE TABLE student_reports (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  booking_id   BIGINT NOT NULL,
  student_id   BIGINT NOT NULL,
  college_id   BIGINT NOT NULL,
  reported_by  BIGINT NOT NULL,
  category     VARCHAR(30) NOT NULL,
  description  VARCHAR(1000) NOT NULL,
  status       VARCHAR(20) NOT NULL,
  created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  reviewed_at  TIMESTAMP NULL,
  reviewed_by  BIGINT NULL,
  admin_note   VARCHAR(500) NULL,
  CONSTRAINT uq_reports_booking UNIQUE (booking_id),
  CONSTRAINT fk_reports_booking FOREIGN KEY (booking_id) REFERENCES bookings (id),
  CONSTRAINT fk_reports_student FOREIGN KEY (student_id) REFERENCES users (id),
  CONSTRAINT fk_reports_college FOREIGN KEY (college_id) REFERENCES colleges (id),
  CONSTRAINT fk_reports_reported_by FOREIGN KEY (reported_by) REFERENCES users (id),
  CONSTRAINT fk_reports_reviewed_by FOREIGN KEY (reviewed_by) REFERENCES users (id),
  CONSTRAINT chk_reports_category CHECK (category IN ('DAMAGED_EQUIPMENT', 'MISBEHAVIOUR', 'SAFETY_RULE_BROKEN', 'NO_SHOW', 'OTHER')),
  CONSTRAINT chk_reports_status CHECK (status IN ('OPEN', 'ACTION_TAKEN', 'DISMISSED'))
);

CREATE INDEX idx_reports_status ON student_reports (status);
CREATE INDEX idx_reports_student ON student_reports (student_id);

-- Blocks keep their history (D-30). Active = not lifted and the end (if any) hasn't passed (R20).
CREATE TABLE student_blocks (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_id  BIGINT NOT NULL,
  reason      VARCHAR(500) NOT NULL,
  starts_at   TIMESTAMP NOT NULL,
  ends_at     TIMESTAMP NULL,
  created_by  BIGINT NOT NULL,
  report_id   BIGINT NULL,
  lifted_at   TIMESTAMP NULL,
  lifted_by   BIGINT NULL,
  CONSTRAINT fk_blocks_student FOREIGN KEY (student_id) REFERENCES users (id),
  CONSTRAINT fk_blocks_created_by FOREIGN KEY (created_by) REFERENCES users (id),
  CONSTRAINT fk_blocks_report FOREIGN KEY (report_id) REFERENCES student_reports (id),
  CONSTRAINT fk_blocks_lifted_by FOREIGN KEY (lifted_by) REFERENCES users (id)
);

CREATE INDEX idx_blocks_student ON student_blocks (student_id);
