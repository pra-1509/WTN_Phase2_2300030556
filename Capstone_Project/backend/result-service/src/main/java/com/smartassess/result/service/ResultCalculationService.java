package com.smartassess.result.service;

import com.smartassess.result.domain.ExamResult;
import com.smartassess.result.domain.ResultStatus;
import com.smartassess.result.domain.SubjectPerformance;
import com.smartassess.result.dto.ResultDtos;
import com.smartassess.result.repository.ExamResultRepository;
import com.smartassess.result.repository.SubjectPerformanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class ResultCalculationService {
    private final ExamResultRepository results;
    private final SubjectPerformanceRepository performances;
    private final ResultNotificationClient notificationClient;

    public ResultCalculationService(ExamResultRepository results,
                                    SubjectPerformanceRepository performances,
                                    ResultNotificationClient notificationClient) {
        this.results = results;
        this.performances = performances;
        this.notificationClient = notificationClient;
    }

    @Transactional
    public ResultDtos.ResultResponse generate(ResultDtos.GenerateResultRequest request) {
        if (request.totalMarks() == null || request.totalMarks().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Total marks must be greater than zero");
        }
        if (request.obtainedMarks() == null || request.obtainedMarks().compareTo(request.totalMarks()) > 0) {
            throw new IllegalArgumentException("Obtained marks must be between zero and total marks");
        }
        if (request.passingMarks() == null || request.passingMarks().compareTo(request.totalMarks()) > 0) {
            throw new IllegalArgumentException("Passing marks cannot exceed total marks");
        }

        var existing = results.findByAttemptId(request.attemptId());
        if (existing.isPresent()) return toResponse(existing.get());

        BigDecimal obtained = request.obtainedMarks().max(BigDecimal.ZERO);
        BigDecimal percentage = obtained.multiply(new BigDecimal("100"))
                .divide(request.totalMarks(), 2, RoundingMode.HALF_UP);

        ExamResult result = new ExamResult();
        result.setExamId(request.examId());
        result.setAttemptId(request.attemptId());
        result.setStudentId(request.studentId());
        result.setSubjectId(request.subjectId());
        result.setTotalMarks(request.totalMarks());
        result.setObtainedMarks(obtained);
        result.setPercentage(percentage);
        result.setPassingMarks(request.passingMarks());
        result.setStatus(obtained.compareTo(request.passingMarks()) >= 0 ? ResultStatus.PASS : ResultStatus.FAIL);
        result.setPublished(false);

        ExamResult saved = results.save(result);
        updateSubjectPerformance(saved);
        return toResponse(saved);
    }

    @Transactional
    public ResultDtos.ResultResponse publish(UUID resultId) {
        ExamResult result = results.findById(resultId).orElseThrow(() -> new IllegalArgumentException("Result not found"));
        result.setPublished(true);
        ExamResult saved = results.save(result);
        recalculateRankings(saved.getExamId());
        ExamResult refreshed = results.findById(resultId).orElse(saved);
        notificationClient.notifyResultPublished(refreshed);
        return toResponse(refreshed);
    }

    @Transactional
    public List<ResultDtos.ResultResponse> publishAllForExam(UUID examId) {
        List<ExamResult> examResults = results.findByExamIdOrderByObtainedMarksDesc(examId);
        for (ExamResult result : examResults) {
            result.setPublished(true);
        }
        results.saveAll(examResults);
        recalculateRankings(examId);
        List<ExamResult> refreshed = results.findByExamIdAndPublishedTrueOrderByObtainedMarksDesc(examId);
        for (ExamResult result : refreshed) {
            notificationClient.notifyResultPublished(result);
        }
        return refreshed.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly=true)
    public List<ResultDtos.ResultResponse> listExamResults(UUID examId) {
        return results.findByExamIdOrderByObtainedMarksDesc(examId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly=true)
    public ResultDtos.ResultResponse getForStudent(UUID resultId, UUID studentId) {
        ExamResult result = results.findById(resultId).orElseThrow(() -> new IllegalArgumentException("Result not found"));
        if (!result.getStudentId().equals(studentId)) throw new IllegalArgumentException("Result does not belong to student");
        if (!result.isPublished()) throw new IllegalStateException("Result is not published");
        return toResponse(result);
    }

    @Transactional(readOnly=true)
    public List<ResultDtos.ResultResponse> history(UUID studentId) {
        return results.findByStudentIdAndPublishedTrue(studentId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly=true)
    public List<ResultDtos.ResultResponse> rankings(UUID examId) {
        return results.findByExamIdAndPublishedTrueOrderByObtainedMarksDesc(examId).stream()
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly=true)
    public List<ResultDtos.SubjectPerformanceResponse> performance(UUID studentId) {
        return performances.findByStudentId(studentId).stream()
                .map(performance -> new ResultDtos.SubjectPerformanceResponse(performance.getSubjectId(),
                        performance.getExamCount(), performance.getAveragePercentage(),
                        performance.getHighestPercentage(), performance.getWeakTopicScore()))
                .toList();
    }

    private void recalculateRankings(UUID examId) {
        List<ExamResult> ranked = results.findByExamIdAndPublishedTrueOrderByObtainedMarksDesc(examId);
        ranked.sort(Comparator.comparing(ExamResult::getObtainedMarks).reversed());
        int rank = 0;
        BigDecimal previous = null;
        for (ExamResult result : ranked) {
            if (previous == null || result.getObtainedMarks().compareTo(previous) != 0) {
                rank++;
                previous = result.getObtainedMarks();
            }
            result.setRankPosition(rank);
        }
        results.saveAll(ranked);
    }

    private void updateSubjectPerformance(ExamResult result) {
        SubjectPerformance performance = performances.findByStudentIdAndSubjectId(result.getStudentId(), result.getSubjectId())
                .orElseGet(SubjectPerformance::new);
        performance.setStudentId(result.getStudentId());
        performance.setSubjectId(result.getSubjectId());

        int count = performance.getExamCount() + 1;
        BigDecimal existingTotal = performance.getAveragePercentage()
                .multiply(BigDecimal.valueOf(performance.getExamCount()));
        BigDecimal average = existingTotal.add(result.getPercentage())
                .divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);

        performance.setExamCount(count);
        performance.setAveragePercentage(average);
        performance.setHighestPercentage(performance.getHighestPercentage().max(result.getPercentage()));
        if (result.getPercentage().compareTo(new BigDecimal("40.00")) < 0) {
            performance.setWeakTopicScore(result.getPercentage());
        }
        performances.save(performance);
    }

    private ResultDtos.ResultResponse toResponse(ExamResult result) {
        return new ResultDtos.ResultResponse(result.getId(), result.getExamId(), result.getAttemptId(),
                result.getStudentId(), result.getSubjectId(), result.getTotalMarks(), result.getObtainedMarks(),
                result.getPercentage(), result.getPassingMarks(), result.getStatus(), result.getRankPosition(),
                result.isPublished(), result.getGeneratedAt());
    }
}
