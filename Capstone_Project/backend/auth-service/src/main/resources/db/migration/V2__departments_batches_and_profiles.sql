CREATE TABLE departments (
    id CHAR(36) NOT NULL PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    code VARCHAR(20) NOT NULL UNIQUE,
    description VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_department_active (active)
);

CREATE TABLE student_batches (
    id CHAR(36) NOT NULL PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    code VARCHAR(30) NOT NULL UNIQUE,
    department_id CHAR(36),
    academic_year VARCHAR(20),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_batch_department (department_id),
    INDEX idx_batch_active (active),
    CONSTRAINT fk_batch_department FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE SET NULL
);

CREATE TABLE batch_members (
    batch_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    PRIMARY KEY (batch_id, student_id),
    INDEX idx_batch_member_student (student_id),
    CONSTRAINT fk_batch_member_batch FOREIGN KEY (batch_id) REFERENCES student_batches(id) ON DELETE CASCADE,
    CONSTRAINT fk_batch_member_user FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE
);

ALTER TABLE users
    ADD COLUMN department_id CHAR(36) NULL,
    ADD COLUMN roll_number VARCHAR(50) NULL,
    ADD COLUMN designation VARCHAR(100) NULL,
    ADD INDEX idx_users_department (department_id),
    ADD CONSTRAINT fk_users_department FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE SET NULL;
