-- V3: college accounts (D-23, D-25) and the columns lab archiving needs (D-27).
-- Written to run on both MySQL 8 and H2 (tests).

-- Colleges get a status. Existing colleges were created by the main admin, so they are ACTIVE.
ALTER TABLE colleges ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE colleges ADD CONSTRAINT chk_colleges_status
  CHECK (status IN ('PENDING', 'ACTIVE', 'REJECTED', 'SUSPENDED'));

-- A third role: one account per college, tied to it through users.home_college_id.
ALTER TABLE users DROP CONSTRAINT chk_users_role;
ALTER TABLE users ADD CONSTRAINT chk_users_role CHECK (role IN ('STUDENT', 'COLLEGE', 'ADMIN'));

-- Labs can be archived instead of deleted (used from Phase 11).
ALTER TABLE labs ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE labs ADD COLUMN archived_at TIMESTAMP NULL;
ALTER TABLE labs ADD COLUMN archived_by BIGINT NULL;
ALTER TABLE labs ADD CONSTRAINT chk_labs_status CHECK (status IN ('ACTIVE', 'ARCHIVED'));
ALTER TABLE labs ADD CONSTRAINT fk_labs_archived_by FOREIGN KEY (archived_by) REFERENCES users (id);

-- Why a booking was cancelled when it wasn't the student's own choice (used from Phase 11).
ALTER TABLE bookings ADD COLUMN cancel_reason VARCHAR(255) NULL;

CREATE INDEX idx_colleges_status ON colleges (status);
