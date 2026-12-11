-- ============================================================
-- V3__session_timing_rules.sql
-- Per-session timing rules relative to session start time
-- ============================================================

ALTER TABLE attendance_sessions
    ADD COLUMN IF NOT EXISTS grace_minutes INTEGER NOT NULL DEFAULT 15,
    ADD COLUMN IF NOT EXISTS absent_cutoff_minutes INTEGER NOT NULL DEFAULT 60,
    ADD COLUMN IF NOT EXISTS work_duration_minutes INTEGER NOT NULL DEFAULT 480;
