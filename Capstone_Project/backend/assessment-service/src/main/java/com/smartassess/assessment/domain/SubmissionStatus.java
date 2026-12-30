package com.smartassess.assessment.domain;

public enum SubmissionStatus {
    QUEUED,
    RUNNING,
    PASSED,
    PARTIAL,
    FAILED,
    COMPILATION_ERROR,
    TIMEOUT,
    EXECUTION_ERROR
}
