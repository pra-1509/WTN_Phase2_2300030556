CREATE TABLE examinations (
    id CHAR(36) NOT NULL PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    subject_id CHAR(36) NOT NULL,
    duration_minutes INT NOT NULL,
    total_marks DECIMAL(8,2) NOT NULL,
    passing_marks DECIMAL(8,2) NOT NULL,
    negative_marking BOOLEAN NOT NULL DEFAULT FALSE,
    negative_marks DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    randomize_questions BOOLEAN NOT NULL DEFAULT FALSE,
    randomize_options BOOLEAN NOT NULL DEFAULT FALSE,
    starts_at TIMESTAMP NOT NULL,
    ends_at TIMESTAMP NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_exam_subject (subject_id),
    INDEX idx_exam_schedule (starts_at, ends_at),
    INDEX idx_exam_status (status)
);

CREATE TABLE exam_questions (
    id CHAR(36) NOT NULL PRIMARY KEY,
    exam_id CHAR(36) NOT NULL,
    question_id CHAR(36) NOT NULL,
    display_order INT NOT NULL,
    marks DECIMAL(6,2) NOT NULL,
    UNIQUE KEY uk_exam_question (exam_id, question_id),
    UNIQUE KEY uk_exam_order (exam_id, display_order),
    CONSTRAINT fk_exam_question_exam FOREIGN KEY (exam_id) REFERENCES examinations(id) ON DELETE CASCADE
);

CREATE TABLE exam_assignments (
    id CHAR(36) NOT NULL PRIMARY KEY,
    exam_id CHAR(36) NOT NULL,
    student_id CHAR(36),
    batch_id CHAR(36),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_assignment_exam (exam_id),
    INDEX idx_assignment_student (student_id),
    INDEX idx_assignment_batch (batch_id),
    CONSTRAINT fk_assignment_exam FOREIGN KEY (exam_id) REFERENCES examinations(id) ON DELETE CASCADE,
    CONSTRAINT chk_assignment_target CHECK ((student_id IS NOT NULL AND batch_id IS NULL) OR (student_id IS NULL AND batch_id IS NOT NULL))
);

CREATE TABLE exam_attempts (
    id CHAR(36) NOT NULL PRIMARY KEY,
    exam_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    started_at TIMESTAMP NOT NULL,
    deadline_at TIMESTAMP NOT NULL,
    submitted_at TIMESTAMP NULL,
    status VARCHAR(20) NOT NULL,
    UNIQUE KEY uk_attempt_exam_student (exam_id, student_id),
    INDEX idx_attempt_exam (exam_id),
    INDEX idx_attempt_student (student_id),
    INDEX idx_attempt_deadline (deadline_at),
    CONSTRAINT fk_attempt_exam FOREIGN KEY (exam_id) REFERENCES examinations(id)
);
