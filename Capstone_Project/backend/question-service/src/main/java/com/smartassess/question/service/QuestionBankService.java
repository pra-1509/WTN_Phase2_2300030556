package com.smartassess.question.service;

import com.smartassess.question.domain.Difficulty;
import com.smartassess.question.domain.Question;
import com.smartassess.question.domain.QuestionCategory;
import com.smartassess.question.domain.QuestionOption;
import com.smartassess.question.domain.QuestionType;
import com.smartassess.question.domain.Subject;
import com.smartassess.question.domain.TestCase;
import com.smartassess.question.dto.QuestionDtos;
import com.smartassess.question.repository.CategoryRepository;
import com.smartassess.question.repository.QuestionRepository;
import com.smartassess.question.repository.SubjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class QuestionBankService {
    private final SubjectRepository subjects;
    private final CategoryRepository categories;
    private final QuestionRepository questions;

    public QuestionBankService(SubjectRepository subjects, CategoryRepository categories,
                               QuestionRepository questions) {
        this.subjects = subjects;
        this.categories = categories;
        this.questions = questions;
    }

    @Transactional
    public QuestionDtos.SubjectResponse createSubject(QuestionDtos.SubjectRequest request) {
        Subject subject = new Subject();
        subject.setName(request.name().trim());
        subject.setCode(request.code().trim().toUpperCase());
        return toSubject(subjects.save(subject));
    }

    @Transactional(readOnly=true)
    public List<QuestionDtos.SubjectResponse> listSubjects() {
        return subjects.findAll().stream().map(this::toSubject).toList();
    }

    @Transactional
    public QuestionDtos.CategoryResponse createCategory(QuestionDtos.CategoryRequest request) {
        Subject subject = subjects.findById(request.subjectId()).orElseThrow(() -> new IllegalArgumentException("Subject not found"));
        QuestionCategory category = new QuestionCategory();
        category.setName(request.name().trim());
        category.setSubject(subject);
        return toCategory(categories.save(category));
    }

    @Transactional(readOnly=true)
    public List<QuestionDtos.CategoryResponse> listCategories() {
        return categories.findAll().stream().map(this::toCategory).toList();
    }

    @Transactional
    public QuestionDtos.QuestionResponse createQuestion(QuestionDtos.QuestionRequest request, UUID createdBy) {
        Subject subject = subjects.findById(request.subjectId()).orElseThrow(() -> new IllegalArgumentException("Subject not found"));
        QuestionCategory category = null;
        if (request.categoryId() != null) {
            category = categories.findById(request.categoryId()).orElseThrow(() -> new IllegalArgumentException("Category not found"));
            if (!category.getSubject().getId().equals(subject.getId())) throw new IllegalArgumentException("Category belongs to another subject");
        }

        validateQuestion(request);

        Question question = new Question();
        question.setSubject(subject);
        question.setCategory(category);
        question.setType(request.type());
        question.setDifficulty(request.difficulty());
        question.setPrompt(request.prompt().trim());
        question.setExplanation(request.explanation());
        question.setMarks(request.marks() == null ? BigDecimal.ONE : request.marks());
        question.setNegativeMarks(request.negativeMarks() == null ? BigDecimal.ZERO : request.negativeMarks());
        question.setPublished(request.published());
        question.setCreatedBy(createdBy);
        if (request.tags() != null) question.getTags().addAll(request.tags());

        if (request.type() != QuestionType.PROGRAMMING && request.options() != null) {
            for (int index = 0; index < request.options().size(); index++) {
                QuestionDtos.OptionRequest optionRequest = request.options().get(index);
                QuestionOption option = new QuestionOption();
                option.setQuestion(question);
                option.setLabel(optionRequest.label().trim());
                option.setText(optionRequest.text().trim());
                option.setCorrect(optionRequest.correct());
                option.setDisplayOrder(index);
                question.getOptions().add(option);
            }
        }

        if (request.type() == QuestionType.PROGRAMMING && request.testCases() != null) {
            for (int index = 0; index < request.testCases().size(); index++) {
                QuestionDtos.TestCaseRequest testCaseRequest = request.testCases().get(index);
                TestCase testCase = new TestCase();
                testCase.setQuestion(question);
                testCase.setInput(testCaseRequest.input());
                testCase.setExpectedOutput(testCaseRequest.expectedOutput());
                testCase.setHidden(testCaseRequest.hidden());
                testCase.setDisplayOrder(index);
                question.getTestCases().add(testCase);
            }
        }

        return toQuestion(questions.save(question));
    }

    @Transactional(readOnly=true)
    public QuestionDtos.QuestionResponse getQuestion(UUID id) {
        return questions.findById(id).map(this::toQuestion).orElseThrow(() -> new IllegalArgumentException("Question not found"));
    }

    @Transactional(readOnly=true)
    public List<QuestionDtos.QuestionResponse> listQuestions() {
        return questions.findAll().stream().map(this::toQuestion).toList();
    }

    @Transactional
    public QuestionDtos.QuestionResponse updateQuestion(UUID id, QuestionDtos.QuestionRequest request) {
        Question question = questions.findById(id).orElseThrow(() -> new IllegalArgumentException("Question not found"));
        Subject subject = subjects.findById(request.subjectId()).orElseThrow(() -> new IllegalArgumentException("Subject not found"));
        QuestionCategory category = null;
        if (request.categoryId() != null) {
            category = categories.findById(request.categoryId()).orElseThrow(() -> new IllegalArgumentException("Category not found"));
            if (!category.getSubject().getId().equals(subject.getId())) throw new IllegalArgumentException("Category belongs to another subject");
        }
        validateQuestion(request);

        question.setSubject(subject);
        question.setCategory(category);
        question.setType(request.type());
        question.setDifficulty(request.difficulty());
        question.setPrompt(request.prompt().trim());
        question.setExplanation(request.explanation());
        question.setMarks(request.marks() == null ? BigDecimal.ONE : request.marks());
        question.setNegativeMarks(request.negativeMarks() == null ? BigDecimal.ZERO : request.negativeMarks());
        question.setPublished(request.published());
        question.getTags().clear();
        if (request.tags() != null) question.getTags().addAll(request.tags());

        question.getOptions().clear();
        if (request.type() != QuestionType.PROGRAMMING && request.options() != null) {
            for (int index = 0; index < request.options().size(); index++) {
                QuestionDtos.OptionRequest optionRequest = request.options().get(index);
                QuestionOption option = new QuestionOption();
                option.setQuestion(question);
                option.setLabel(optionRequest.label().trim());
                option.setText(optionRequest.text().trim());
                option.setCorrect(optionRequest.correct());
                option.setDisplayOrder(index);
                question.getOptions().add(option);
            }
        }

        question.getTestCases().clear();
        if (request.type() == QuestionType.PROGRAMMING && request.testCases() != null) {
            for (int index = 0; index < request.testCases().size(); index++) {
                QuestionDtos.TestCaseRequest testCaseRequest = request.testCases().get(index);
                TestCase testCase = new TestCase();
                testCase.setQuestion(question);
                testCase.setInput(testCaseRequest.input());
                testCase.setExpectedOutput(testCaseRequest.expectedOutput());
                testCase.setHidden(testCaseRequest.hidden());
                testCase.setDisplayOrder(index);
                question.getTestCases().add(testCase);
            }
        }

        return toQuestion(questions.save(question));
    }

    @Transactional(readOnly=true)
    public List<QuestionDtos.QuestionResponse> listSanitizedQuestions(UUID subjectId, List<UUID> ids) {
        List<Question> source;
        if (ids != null && !ids.isEmpty()) {
            source = questions.findAllById(ids);
        } else if (subjectId != null) {
            source = questions.findBySubjectIdAndPublishedTrue(subjectId);
        } else {
            source = questions.findAll().stream().filter(Question::isPublished).toList();
        }
        return source.stream().map(this::toSanitizedQuestion).toList();
    }

    @Transactional(readOnly=true)
    public List<QuestionDtos.QuestionResponse> listAdaptiveQuestions(UUID subjectId, Difficulty difficulty, int limit) {
        List<Question> pool = difficulty == null
                ? questions.findBySubjectIdAndPublishedTrue(subjectId)
                : questions.findBySubjectIdAndDifficultyAndPublishedTrue(subjectId, difficulty);
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return pool.stream().limit(safeLimit).map(this::toSanitizedQuestion).toList();
    }

    @Transactional
    public void deleteQuestion(UUID id) {
        if (!questions.existsById(id)) throw new IllegalArgumentException("Question not found");
        questions.deleteById(id);
    }

    private void validateQuestion(QuestionDtos.QuestionRequest request) {
        long correctCount = request.options() == null ? 0 : request.options().stream().filter(QuestionDtos.OptionRequest::correct).count();
        if (request.type() == QuestionType.SINGLE_CHOICE) {
            if (request.options() == null || request.options().size() < 2) throw new IllegalArgumentException("Single-choice questions require at least two options");
            if (correctCount != 1) throw new IllegalArgumentException("Single-choice questions require exactly one correct option");
        }
        if (request.type() == QuestionType.MULTIPLE_CHOICE) {
            if (request.options() == null || request.options().size() < 2) throw new IllegalArgumentException("Multiple-choice questions require at least two options");
            if (correctCount < 1) throw new IllegalArgumentException("Multiple-choice questions require at least one correct option");
        }
        if (request.type() == QuestionType.PROGRAMMING) {
            if (request.testCases() == null || request.testCases().isEmpty()) throw new IllegalArgumentException("Programming questions require at least one test case");
        }
    }

    private QuestionDtos.SubjectResponse toSubject(Subject subject) {
        return new QuestionDtos.SubjectResponse(subject.getId(), subject.getName(), subject.getCode(), subject.isActive());
    }

    private QuestionDtos.CategoryResponse toCategory(QuestionCategory category) {
        return new QuestionDtos.CategoryResponse(category.getId(), category.getName(), category.getSubject().getId(), category.isActive());
    }

    private QuestionDtos.QuestionResponse toQuestion(Question question) {
        List<QuestionDtos.OptionResponse> options = question.getOptions().stream().map(option ->
                new QuestionDtos.OptionResponse(option.getId(), option.getLabel(), option.getText(), option.isCorrect(), option.getDisplayOrder())).toList();
        List<QuestionDtos.TestCaseResponse> testCases = question.getTestCases().stream().map(testCase ->
                new QuestionDtos.TestCaseResponse(testCase.getId(), testCase.getInput(), testCase.getExpectedOutput(), testCase.isHidden(), testCase.getDisplayOrder())).toList();
        return new QuestionDtos.QuestionResponse(question.getId(), question.getSubject().getId(),
                question.getCategory() == null ? null : question.getCategory().getId(), question.getType(),
                question.getDifficulty(), question.getPrompt(), question.getExplanation(), question.getMarks(),
                question.getNegativeMarks(), question.isPublished(), Set.copyOf(question.getTags()), options, testCases);
    }

    private QuestionDtos.QuestionResponse toSanitizedQuestion(Question question) {
        List<QuestionDtos.OptionResponse> options = question.getOptions().stream().map(option ->
                new QuestionDtos.OptionResponse(option.getId(), option.getLabel(), option.getText(), false, option.getDisplayOrder())).toList();
        List<QuestionDtos.TestCaseResponse> sampleCases = question.getTestCases().stream()
                .filter(testCase -> !testCase.isHidden())
                .map(testCase -> new QuestionDtos.TestCaseResponse(testCase.getId(), testCase.getInput(), testCase.getExpectedOutput(), false, testCase.getDisplayOrder()))
                .toList();
        return new QuestionDtos.QuestionResponse(question.getId(), question.getSubject().getId(),
                question.getCategory() == null ? null : question.getCategory().getId(), question.getType(),
                question.getDifficulty(), question.getPrompt(), null, question.getMarks(),
                question.getNegativeMarks(), question.isPublished(), Set.copyOf(question.getTags()), options, sampleCases);
    }
}
