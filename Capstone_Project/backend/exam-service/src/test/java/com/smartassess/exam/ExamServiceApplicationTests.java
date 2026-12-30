package com.smartassess.exam;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartassess.exam.domain.AttemptStatus;
import com.smartassess.exam.dto.ExamDtos;
import com.smartassess.exam.service.ExamService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class ExamServiceApplicationTests {
    @Autowired ExamService examService;
    @Autowired ObjectMapper objectMapper;

    @Test
    void createsSixtyMinuteExamAndRecoversAttempt() {
        UUID studentId = UUID.randomUUID();
        UUID facultyId = UUID.randomUUID();
        Instant startsAt = Instant.now().minusSeconds(60);

        ExamDtos.CreateExamRequest request = new ExamDtos.CreateExamRequest(
                "Case Study Examination", "60-question examination", UUID.randomUUID(),
                60, new BigDecimal("100.00"), new BigDecimal("40.00"),
                true, new BigDecimal("0.25"), false, false,
                startsAt, startsAt.plusSeconds(7200),
                List.of(new ExamDtos.ExamQuestionRequest(UUID.randomUUID(), BigDecimal.ONE)),
                List.of(studentId), List.of());

        ExamDtos.ExamResponse exam = examService.createExam(request, facultyId);
        ExamDtos.AttemptResponse first = examService.startAttempt(exam.id(), studentId);
        ExamDtos.AttemptResponse recovered = examService.startAttempt(exam.id(), studentId);

        assertEquals(first.id(), recovered.id());
        assertEquals(AttemptStatus.IN_PROGRESS, recovered.status());
        assertEquals(3600, java.time.Duration.between(recovered.startedAt(), recovered.deadlineAt()).getSeconds());

        ExamDtos.AttemptResponse submitted = examService.submitAttempt(exam.id(), studentId);
        assertEquals(AttemptStatus.SUBMITTED, submitted.status());
        assertThrows(IllegalStateException.class, () -> examService.submitAttempt(exam.id(), studentId));
    }

    @Test
    void rejectsInvalidScheduleAndPassingMarks() {
        Instant startsAt = Instant.now().plusSeconds(60);
        ExamDtos.CreateExamRequest invalidSchedule = new ExamDtos.CreateExamRequest(
                "Invalid", null, UUID.randomUUID(), 60, new BigDecimal("100"), new BigDecimal("40"),
                false, BigDecimal.ZERO, false, false,
                startsAt, startsAt.minusSeconds(60),
                List.of(new ExamDtos.ExamQuestionRequest(UUID.randomUUID(), BigDecimal.ONE)),
                List.of(), List.of());
        assertThrows(IllegalArgumentException.class,
                () -> examService.createExam(invalidSchedule, UUID.randomUUID()));

        ExamDtos.CreateExamRequest invalidPassing = new ExamDtos.CreateExamRequest(
                "Invalid", null, UUID.randomUUID(), 60, new BigDecimal("100"), new BigDecimal("101"),
                false, BigDecimal.ZERO, false, false,
                startsAt, startsAt.plusSeconds(3600),
                List.of(new ExamDtos.ExamQuestionRequest(UUID.randomUUID(), BigDecimal.ONE)),
                List.of(), List.of());
        assertThrows(IllegalArgumentException.class,
                () -> examService.createExam(invalidPassing, UUID.randomUUID()));
    }
}
