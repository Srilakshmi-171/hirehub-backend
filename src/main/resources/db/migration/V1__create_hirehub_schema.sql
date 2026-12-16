
-- V1: Initial HireHub database schema
-- MySQL 8.0.35
-- All entity identifiers use AUTO_INCREMENT.

CREATE TABLE `user` (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) DEFAULT NULL,
    email VARCHAR(255) NOT NULL,
    name VARCHAR(255) DEFAULT NULL,
    password VARCHAR(255) DEFAULT NULL,
    role VARCHAR(255) DEFAULT NULL,
    account_status ENUM('ACTIVE', 'INACTIVE') NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE recruiter_profile (
    id BIGINT NOT NULL AUTO_INCREMENT,
    company_description VARCHAR(1000) DEFAULT NULL,
    company_location VARCHAR(255) DEFAULT NULL,
    company_name VARCHAR(255) DEFAULT NULL,
    company_website VARCHAR(255) DEFAULT NULL,
    contact_number VARCHAR(255) DEFAULT NULL,
    designation VARCHAR(255) DEFAULT NULL,
    user_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_recruiter_profile_user (user_id),
    CONSTRAINT fk_recruiter_profile_user
        FOREIGN KEY (user_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE jobs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    company_name VARCHAR(255) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    experience_level VARCHAR(255) DEFAULT NULL,
    location VARCHAR(255) NOT NULL,
    required_skills VARCHAR(1000) NOT NULL,
    salary DECIMAL(38,2) DEFAULT NULL,
    status ENUM('CLOSED', 'OPEN') NOT NULL,
    title VARCHAR(255) NOT NULL,
    vacancies INT NOT NULL,
    recruiter_id BIGINT NOT NULL,
    deleted BIT(1) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_jobs_recruiter (recruiter_id),
    CONSTRAINT fk_jobs_recruiter
        FOREIGN KEY (recruiter_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE applications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    applied_at DATETIME(6) NOT NULL,
    status ENUM(
        'APPLIED', 'INTERVIEW', 'REJECTED',
        'SELECTED', 'SHORTLISTED', 'WITHDRAWN'
    ) NOT NULL,
    candidate_id BIGINT NOT NULL,
    job_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_application_candidate_job (candidate_id, job_id),
    KEY idx_applications_job (job_id),
    CONSTRAINT fk_applications_candidate
        FOREIGN KEY (candidate_id) REFERENCES `user` (id),
    CONSTRAINT fk_applications_job
        FOREIGN KEY (job_id) REFERENCES jobs (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE application_status_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    changed_at DATETIME(6) NOT NULL,
    new_status ENUM(
        'APPLIED', 'INTERVIEW', 'REJECTED',
        'SELECTED', 'SHORTLISTED', 'WITHDRAWN'
    ) NOT NULL,
    previous_status ENUM(
        'APPLIED', 'INTERVIEW', 'REJECTED',
        'SELECTED', 'SHORTLISTED', 'WITHDRAWN'
    ) DEFAULT NULL,
    remarks VARCHAR(500) DEFAULT NULL,
    application_id BIGINT NOT NULL,
    changed_by BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_history_application (application_id),
    KEY idx_history_changed_by (changed_by),
    CONSTRAINT fk_history_application
        FOREIGN KEY (application_id) REFERENCES applications (id),
    CONSTRAINT fk_history_changed_by
        FOREIGN KEY (changed_by) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE candidate_preferences (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    experience_level VARCHAR(255) NOT NULL,
    remote_preference BIT(1) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    candidate_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_candidate_preference (candidate_id),
    CONSTRAINT fk_candidate_preferences_user
        FOREIGN KEY (candidate_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE candidate_preference_skills (
    preference_id BIGINT NOT NULL,
    skill VARCHAR(255) NOT NULL,
    PRIMARY KEY (preference_id, skill),
    CONSTRAINT fk_preference_skills_preference
        FOREIGN KEY (preference_id) REFERENCES candidate_preferences (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE candidate_preferred_locations (
    preference_id BIGINT NOT NULL,
    location VARCHAR(255) NOT NULL,
    PRIMARY KEY (preference_id, location),
    CONSTRAINT fk_preferred_locations_preference
        FOREIGN KEY (preference_id) REFERENCES candidate_preferences (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE candidate_resumes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    content_type VARCHAR(255) NOT NULL,
    file_data LONGBLOB NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    uploaded_at DATETIME(6) NOT NULL,
    candidate_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_candidate_resume (candidate_id),
    CONSTRAINT fk_candidate_resume_user
        FOREIGN KEY (candidate_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE interviews (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    instructions VARCHAR(2000) DEFAULT NULL,
    interview_title VARCHAR(255) NOT NULL,
    meeting_link VARCHAR(255) DEFAULT NULL,
    mode ENUM('OFFLINE', 'ONLINE') NOT NULL,
    recruiter_feedback VARCHAR(3000) DEFAULT NULL,
    result ENUM('FAILED', 'ON_HOLD', 'PASSED') DEFAULT NULL,
    round_number INT NOT NULL,
    scheduled_at DATETIME(6) NOT NULL,
    status ENUM(
        'ACCEPTED', 'CANCELLED', 'COMPLETED',
        'REJECTED', 'RESCHEDULE_REQUESTED', 'SCHEDULED'
    ) NOT NULL,
    updated_at DATETIME(6) DEFAULT NULL,
    venue_address VARCHAR(255) DEFAULT NULL,
    venue_name VARCHAR(255) DEFAULT NULL,
    application_id BIGINT NOT NULL,
    requested_new_time DATETIME(6) DEFAULT NULL,
    reschedule_reason VARCHAR(1000) DEFAULT NULL,
    status_before_reschedule VARCHAR(32) DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_interview_application_round (application_id, round_number),
    CONSTRAINT chk_interview_round_number CHECK (round_number >= 1),
    CONSTRAINT fk_interviews_application
        FOREIGN KEY (application_id) REFERENCES applications (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    is_read BIT(1) NOT NULL,
    message VARCHAR(500) NOT NULL,
    type VARCHAR(255) NOT NULL,
    recipient_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_notifications_recipient (recipient_id),
    CONSTRAINT fk_notifications_recipient
        FOREIGN KEY (recipient_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE saved_jobs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    saved_at DATETIME(6) NOT NULL,
    candidate_id BIGINT NOT NULL,
    job_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_saved_job_candidate_job (candidate_id, job_id),
    KEY idx_saved_jobs_job (job_id),
    CONSTRAINT fk_saved_jobs_candidate
        FOREIGN KEY (candidate_id) REFERENCES `user` (id),
    CONSTRAINT fk_saved_jobs_job
        FOREIGN KEY (job_id) REFERENCES jobs (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE saved_searches (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    keyword VARCHAR(100) DEFAULT NULL,
    location VARCHAR(100) DEFAULT NULL,
    updated_at DATETIME(6) NOT NULL,
    candidate_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_saved_searches_candidate (candidate_id),
    CONSTRAINT fk_saved_searches_candidate
        FOREIGN KEY (candidate_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE job_alert_deliveries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    notified_at DATETIME(6) NOT NULL,
    candidate_id BIGINT NOT NULL,
    job_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_job_alert_candidate_job (candidate_id, job_id),
    KEY idx_job_alert_job (job_id),
    CONSTRAINT fk_job_alert_candidate
        FOREIGN KEY (candidate_id) REFERENCES `user` (id),
    CONSTRAINT fk_job_alert_job
        FOREIGN KEY (job_id) REFERENCES jobs (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
