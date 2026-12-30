CREATE DATABASE IF NOT EXISTS studentdb
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE studentdb;

CREATE TABLE IF NOT EXISTS students (
    student_id CHAR(36) PRIMARY KEY,
    student_name VARCHAR(150) NOT NULL,
    department VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    marks DECIMAL(5,2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_students_department (department),
    INDEX idx_students_name (student_name),
    INDEX idx_students_marks (marks)
);

INSERT INTO students (student_id, student_name, department, email, marks)
VALUES
    (UUID(), 'Aarav Sharma', 'Computer Science', 'aarav@example.com', 88.50),
    (UUID(), 'Meera Rao', 'Information Technology', 'meera@example.com', 92.00),
    (UUID(), 'Kabir Singh', 'Computer Science', 'kabir@example.com', 76.25)
ON DUPLICATE KEY UPDATE student_name=VALUES(student_name);

SELECT * FROM students;
SELECT * FROM students WHERE department='Computer Science';
SELECT * FROM students WHERE student_name LIKE '%a%';
SELECT * FROM students WHERE marks > 80 ORDER BY marks DESC;
