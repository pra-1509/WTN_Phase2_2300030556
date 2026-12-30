package com.smartassess.result.controller;

import com.smartassess.result.dto.ResultDtos;
import com.smartassess.result.service.PdfReportService;
import com.smartassess.result.service.ResultCalculationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/results")
public class ResultController {
    private final ResultCalculationService calculationService;
    private final PdfReportService pdfReportService;

    public ResultController(ResultCalculationService calculationService, PdfReportService pdfReportService) {
        this.calculationService = calculationService;
        this.pdfReportService = pdfReportService;
    }

    @PostMapping("/generate")
    public ResponseEntity<ResultDtos.ResultResponse> generate(@Valid @RequestBody ResultDtos.GenerateResultRequest request) {
        return ResponseEntity.ok(calculationService.generate(request));
    }

    @PostMapping("/{resultId}/publish")
    public ResultDtos.ResultResponse publish(@PathVariable UUID resultId) {
        return calculationService.publish(resultId);
    }

    @PostMapping("/exams/{examId}/publish")
    public List<ResultDtos.ResultResponse> publishAll(@PathVariable UUID examId) {
        return calculationService.publishAllForExam(examId);
    }

    @GetMapping("/exams/{examId}")
    public List<ResultDtos.ResultResponse> examResults(@PathVariable UUID examId) {
        return calculationService.listExamResults(examId);
    }

    @GetMapping("/me")
    public List<ResultDtos.ResultResponse> myHistory(Authentication authentication) {
        UUID studentId = UUID.fromString(authentication.getName());
        return calculationService.history(studentId);
    }

    @GetMapping("/{resultId}")
    public ResultDtos.ResultResponse getResult(Authentication authentication, @PathVariable UUID resultId) {
        UUID studentId = UUID.fromString(authentication.getName());
        return calculationService.getForStudent(resultId, studentId);
    }

    @GetMapping("/{resultId}/pdf")
    public ResponseEntity<byte[]> downloadPdf(Authentication authentication, @PathVariable UUID resultId) {
        UUID studentId = UUID.fromString(authentication.getName());
        ResultDtos.ResultResponse result = calculationService.getForStudent(resultId, studentId);
        byte[] pdf = pdfReportService.generate(result);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=smartassess-result-" + resultId + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/exams/{examId}/rankings")
    public List<ResultDtos.ResultResponse> rankings(@PathVariable UUID examId) {
        return calculationService.rankings(examId);
    }

    @GetMapping("/students/{studentId}/performance")
    public List<ResultDtos.SubjectPerformanceResponse> performance(Authentication authentication, @PathVariable UUID studentId) {
        boolean privileged = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_FACULTY") || a.getAuthority().equals("ROLE_ADMIN"));
        if (!privileged && !authentication.getName().equals(studentId.toString())) {
            throw new IllegalArgumentException("You can only view your own performance");
        }
        return calculationService.performance(studentId);
    }
}
