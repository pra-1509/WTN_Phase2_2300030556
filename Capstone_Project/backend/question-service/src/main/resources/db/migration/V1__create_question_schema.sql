CREATE TABLE subjects (
    id CHAR(36) NOT NULL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    code VARCHAR(20) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE categories (
    id CHAR(36) NOT NULL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    subject_id CHAR(36) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_category_subject (subject_id, name),
    CONSTRAINT fk_category_subject FOREIGN KEY (subject_id) REFERENCES subjects(id)
);

CREATE TABLE questions (
    id CHAR(36) NOT NULL PRIMARY KEY,
    subject_id CHAR(36) NOT NULL,
    category_id CHAR(36),
    type VARCHAR(20) NOT NULL,
    difficulty VARCHAR(10) NOT NULL,
    prompt TEXT NOT NULL,
    explanation TEXT,
    marks DECIMAL(6,2) NOT NULL DEFAULT 1.00,
    negative_marks DECIMAL(6,2) NOT NULL DEFAULT 0.00,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_question_subject (subject_id),
    INDEX idx_question_category (category_id),
    INDEX idx_question_difficulty (difficulty),
    INDEX idx_question_published (published),
    CONSTRAINT fk_question_subject FOREIGN KEY (subject_id) REFERENCES subjects(id),
    CONSTRAINT fk_question_category FOREIGN KEY (category_id) REFERENCES categories(id)
);

CREATE TABLE question_options (
    id CHAR(36) NOT NULL PRIMARY KEY,
    question_id CHAR(36) NOT NULL,
    label VARCHAR(10) NOT NULL,
    text_value VARCHAR(1000) NOT NULL,
    correct BOOLEAN NOT NULL DEFAULT FALSE,
    display_order INT NOT NULL,
    UNIQUE KEY uk_option_label (question_id, label),
    INDEX idx_option_question (question_id),
    CONSTRAINT fk_option_question FOREIGN KEY (question_id) REFERENCES questions(id) ON DELETE CASCADE
);

CREATE TABLE programming_details (
    question_id CHAR(36) NOT NULL PRIMARY KEY,
    starter_code TEXT,
    input_format TEXT,
    output_format TEXT,
    sample_input TEXT,
    sample_output TEXT,
    time_limit_ms INT NOT NULL DEFAULT 2000,
    memory_limit_mb INT NOT NULL DEFAULT 256,
    CONSTRAINT fk_programming_question FOREIGN KEY (question_id) REFERENCES questions(id) ON DELETE CASCADE
);

CREATE TABLE test_cases (
    id CHAR(36) NOT NULL PRIMARY KEY,
    question_id CHAR(36) NOT NULL,
    input_data TEXT NOT NULL,
    expected_output TEXT NOT NULL,
    hidden BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL,
    INDEX idx_test_case_question (question_id),
    CONSTRAINT fk_test_case_question FOREIGN KEY (question_id) REFERENCES questions(id) ON DELETE CASCADE
);

CREATE TABLE question_tags (
    question_id CHAR(36) NOT NULL,
    tag VARCHAR(50) NOT NULL,
    PRIMARY KEY (question_id, tag),
    CONSTRAINT fk_tag_question FOREIGN KEY (question_id) REFERENCES questions(id) ON DELETE CASCADE
);
