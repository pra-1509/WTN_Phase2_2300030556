package com.smartassess.question.service;

import com.smartassess.question.domain.Difficulty;
import com.smartassess.question.domain.QuestionType;
import com.smartassess.question.dto.QuestionDtos;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CsvImportService {
    private final QuestionBankService questionBank;

    public CsvImportService(QuestionBankService questionBank) {
        this.questionBank = questionBank;
    }

    public int importCsv(MultipartFile file, UUID createdBy) {
        if (file.isEmpty()) throw new IllegalArgumentException("CSV file is empty");
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase().endsWith(".csv")) throw new IllegalArgumentException("Only CSV files are supported");

        int imported = 0;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
             CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).setTrim(true).build().parse(reader)) {
            if (!parser.getHeaderNames().containsAll(List.of("subjectId", "type", "difficulty", "prompt",
                    "optionA", "optionB", "correctLabels"))) {
                throw new IllegalArgumentException("CSV requires subjectId,type,difficulty,prompt,optionA,optionB,correctLabels headers");
            }

            for (var record : parser) {
                UUID subjectId = UUID.fromString(record.get("subjectId").trim());
                UUID categoryId = record.isMapped("categoryId") && !record.get("categoryId").isBlank()
                        ? UUID.fromString(record.get("categoryId").trim()) : null;
                QuestionType type = QuestionType.valueOf(record.get("type").trim().toUpperCase());
                Difficulty difficulty = Difficulty.valueOf(record.get("difficulty").trim().toUpperCase());

                Set<String> correctLabels = Arrays.stream(record.get("correctLabels").split("[,|]"))
                        .map(String::trim).filter(value -> !value.isEmpty()).collect(Collectors.toSet());

                List<QuestionDtos.OptionRequest> options = new ArrayList<>();
                for (char label = 'A'; label <= 'D'; label++) {
                    String header = "option" + label;
                    if (parser.getHeaderNames().contains(header) && record.isMapped(header) && !record.get(header).isBlank()) {
                        options.add(new QuestionDtos.OptionRequest(String.valueOf(label), record.get(header).trim(), correctLabels.contains(String.valueOf(label))));
                    }
                }

                BigDecimal marks = record.isMapped("marks") && !record.get("marks").isBlank()
                        ? new BigDecimal(record.get("marks").trim()) : BigDecimal.ONE;
                BigDecimal negativeMarks = record.isMapped("negativeMarks") && !record.get("negativeMarks").isBlank()
                        ? new BigDecimal(record.get("negativeMarks").trim()) : BigDecimal.ZERO;
                boolean published = record.isMapped("published") && Boolean.parseBoolean(record.get("published").trim());

                Set<String> tags = record.isMapped("tags") && !record.get("tags").isBlank()
                        ? Arrays.stream(record.get("tags").split("[,|]")).map(String::trim).filter(value -> !value.isEmpty()).collect(Collectors.toSet())
                        : Set.of();

                QuestionDtos.QuestionRequest request = new QuestionDtos.QuestionRequest(subjectId, categoryId, type,
                        difficulty, record.get("prompt").trim(),
                        record.isMapped("explanation") ? record.get("explanation") : null,
                        marks, negativeMarks, published, tags, options, List.of());
                questionBank.createQuestion(request, createdBy);
                imported++;
            }
            if (imported == 0) throw new IllegalArgumentException("CSV contains no question rows");
            return imported;
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException("Unable to parse CSV file", exception);
        }
    }
}
