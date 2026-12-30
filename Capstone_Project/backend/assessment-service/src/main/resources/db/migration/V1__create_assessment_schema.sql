CREATE TABLE student_answers (
    id CHAR(36) NOT NULL PRIMARY KEY,
    attempt_id CHAR(36) NOT NULL,
    exam_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    question_id CHAR(36) NOT NULL,
    selected_option_ids TEXT,
    answer_text TEXT,
    marked_for_review BOOLEAN NOT NULL DEFAULT FALSE,
    saved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_attempt_question (attempt_id, question_id),
    INDEX idx_answer_attempt (attempt_id),
    INDEX idx_answer_exam_student (exam_id, student_id)
);

CREATE TABLE programming_submissions (
    id CHAR(36) NOT NULL PRIMARY KEY,
    attempt_id CHAR(36) NOT NULL,
    exam_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    question_id CHAR(36) NOT NULL,
    language VARCHAR(20) NOT NULL,
    source_code TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    passed_test_cases INT NOT NULL DEFAULT 0,
    total_test_cases INT NOT NULL DEFAULT 0,
    score DECIMAL(8,2) NOT NULL DEFAULT 0.00,
    compile_output TEXT,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_submission_attempt (attempt_id),
    INDEX idx_submission_exam_student (exam_id, student_id)
);

CREATE TABLE proctoring_events (
    id CHAR(36) NOT NULL PRIMARY KEY,
    attempt_id CHAR(36) NOT NULL,
    exam_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    details TEXT,
    review_status VARCHAR(20) NOT NULL DEFAULT 'PENDING_REVIEW',
    occurred_at TIMESTAMP NOT NULL,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_proctor_attempt (attempt_id),
    INDEX idx_proctor_review (review_status),
    INDEX idx_proctor_occurred (occurred_at)
);
