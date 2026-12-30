package com.smartassess.result;

import com.smartassess.result.domain.ResultStatus;
import com.smartassess.result.dto.ResultDtos;
import com.smartassess.result.service.ResultCalculationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class ResultServiceApplicationTests {
    @Autowired ResultCalculationService resultService;

    @Test
    void calculatesHundredMarkPassAndFailResults() {
        UUID examId = UUID.randomUUID();
        UUID subjectId = UUID.randomUUID();

        ResultDtos.ResultResponse pass = resultService.generate(new ResultDtos.GenerateResultRequest(
                examId, UUID.randomUUID(), UUID.randomUUID(), subjectId,
                new BigDecimal("100.00"), new BigDecimal("75.00"), new BigDecimal("40.00")));
        ResultDtos.ResultResponse fail = resultService.generate(new ResultDtos.GenerateResultRequest(
                examId, UUID.randomUUID(), UUID.randomUUID(), subjectId,
                new BigDecimal("100.00"), new BigDecimal("35.00"), new BigDecimal("40.00")));

        assertEquals(new BigDecimal("75.00"), pass.percentage());
        assertEquals(ResultStatus.PASS, pass.status());
        assertEquals(new BigDecimal("35.00"), fail.percentage());
        assertEquals(ResultStatus.FAIL, fail.status());
        assertThrows(IllegalStateException.class,
                () -> resultService.getForStudent(pass.id(), pass.studentId()));
    }

    @Test
    void publishesAndRanksResultsByObtainedMarks() {
        UUID examId = UUID.randomUUID();
        UUID subjectId = UUID.randomUUID();

        ResultDtos.ResultResponse studentA = resultService.generate(new ResultDtos.GenerateResultRequest(
                examId, UUID.randomUUID(), UUID.randomUUID(), subjectId,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("40.00")));
        ResultDtos.ResultResponse studentB = resultService.generate(new ResultDtos.GenerateResultRequest(
                examId, UUID.randomUUID(), UUID.randomUUID(), subjectId,
                new BigDecimal("100.00"), new BigDecimal("90.00"), new BigDecimal("40.00")));

        ResultDtos.ResultResponse publishedA = resultService.publish(studentA.id());
        ResultDtos.ResultResponse publishedB = resultService.publish(studentB.id());

        assertEquals(Integer.valueOf(1), publishedA.rankPosition());
        assertEquals(Integer.valueOf(1), publishedB.rankPosition());
        assertEquals(2, resultService.rankings(examId).size());
    }
}
