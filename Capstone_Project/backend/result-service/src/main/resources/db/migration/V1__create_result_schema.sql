CREATE TABLE exam_results (
    id CHAR(36) NOT NULL PRIMARY KEY,
    exam_id CHAR(36) NOT NULL,
    attempt_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    subject_id CHAR(36) NOT NULL,
    total_marks DECIMAL(8,2) NOT NULL,
    obtained_marks DECIMAL(8,2) NOT NULL,
    percentage DECIMAL(5,2) NOT NULL,
    passing_marks DECIMAL(8,2) NOT NULL,
    status VARCHAR(10) NOT NULL,
    rank_position INT,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    generated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP NULL,
    UNIQUE KEY uk_result_attempt (attempt_id),
    UNIQUE KEY uk_result_exam_student (exam_id, student_id),
    INDEX idx_result_exam (exam_id),
    INDEX idx_result_student (student_id),
    INDEX idx_result_subject (subject_id),
    INDEX idx_result_published (published)
);

CREATE TABLE subject_performance (
    id CHAR(36) NOT NULL PRIMARY KEY,
    student_id CHAR(36) NOT NULL,
    subject_id CHAR(36) NOT NULL,
    exam_count INT NOT NULL DEFAULT 0,
    average_percentage DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    highest_percentage DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    weak_topic_score DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_student_subject (student_id, subject_id),
    INDEX idx_performance_student (student_id),
    INDEX idx_performance_subject (subject_id)
);
