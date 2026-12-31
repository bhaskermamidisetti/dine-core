CREATE TABLE app_users (
  id BIGSERIAL PRIMARY KEY,
  user_id VARCHAR(80) NOT NULL UNIQUE,
  display_name VARCHAR(160) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  role VARCHAR(16) NOT NULL CHECK (role IN ('ADMIN', 'EMPLOYEE')),
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE attendance_records (
  id BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES app_users(id),
  checked_in_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  checked_out_at TIMESTAMPTZ,
  CHECK (checked_out_at IS NULL OR checked_out_at >= checked_in_at)
);

CREATE UNIQUE INDEX one_open_attendance_record_per_user
  ON attendance_records (user_id)
  WHERE checked_out_at IS NULL;

CREATE INDEX attendance_records_user_time_idx
  ON attendance_records (user_id, checked_in_at DESC);
