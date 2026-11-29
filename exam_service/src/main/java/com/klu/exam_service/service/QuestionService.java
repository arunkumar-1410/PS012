package com.klu.exam_service.service;

import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.klu.exam_service.dto.QuestionRequest;
import com.klu.exam_service.dto.StudentQuestionResponse;
import com.klu.exam_service.dto.TeacherQuestionResponse;
import com.klu.exam_service.entity.Exam;
import com.klu.exam_service.entity.ExamLifecycleState;
import com.klu.exam_service.entity.Question;
import com.klu.exam_service.repository.ExamRepository;
import com.klu.exam_service.repository.QuestionRepository;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final ExamRepository examRepository;

    public QuestionService(QuestionRepository questionRepository, ExamRepository examRepository) {
        this.questionRepository = questionRepository;
        this.examRepository = examRepository;
    }

    @Transactional
    public TeacherQuestionResponse createQuestion(QuestionRequest request, long ownerId) {
        validateQuestion(request, true);
        Exam exam = examRepository.findByIdAndOwnerId(request.examId(), ownerId)
                .orElseThrow(() -> notFound("Exam not found"));
        Question question = new Question();
        question.setExam(exam);
        applyRequest(question, request);
        return TeacherQuestionResponse.from(questionRepository.save(question));
    }

    @Transactional(readOnly = true)
    public List<TeacherQuestionResponse> getQuestionsForTeacher(Long examId, long ownerId) {
        if (examId == null) {
            return questionRepository.findByExam_OwnerId(ownerId).stream()
                    .map(TeacherQuestionResponse::from)
                    .toList();
        }
        requireOwnedExam(examId, ownerId);
        return questionRepository.findByExam_Id(examId).stream()
                .map(TeacherQuestionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudentQuestionResponse> getQuestionsForStudent(long examId) {
        requirePublishedExam(examId);
        return questionRepository.findByExam_Id(examId).stream()
                .map(StudentQuestionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TeacherQuestionResponse getQuestionForTeacher(long id, long ownerId) {
        return TeacherQuestionResponse.from(questionRepository
                .findByIdAndExam_OwnerId(id, ownerId)
                .orElseThrow(() -> notFound("Question not found")));
    }

    @Transactional(readOnly = true)
    public StudentQuestionResponse getQuestionForStudent(long id) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> notFound("Question not found"));
        if (question.getExam() == null
                || question.getExam().getLifecycleState() != ExamLifecycleState.PUBLISHED) {
            throw notFound("Question not found");
        }
        return StudentQuestionResponse.from(question);
    }

    @Transactional
    public TeacherQuestionResponse updateQuestion(
            long id,
            QuestionRequest request,
            long ownerId) {
        validateQuestion(request, false);
        Question question = questionRepository.findByIdAndExam_OwnerId(id, ownerId)
                .orElseThrow(() -> notFound("Question not found"));
        if (request.examId() != null
                && request.examId().longValue() != question.getExam().getId()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A question cannot be moved to another exam");
        }
        applyRequest(question, request);
        return TeacherQuestionResponse.from(questionRepository.save(question));
    }

    @Transactional
    public void deleteQuestion(long id, long ownerId) {
        Question question = questionRepository.findByIdAndExam_OwnerId(id, ownerId)
                .orElseThrow(() -> notFound("Question not found"));
        questionRepository.delete(question);
    }

    private Exam requireOwnedExam(long examId, long ownerId) {
        return examRepository.findByIdAndOwnerId(examId, ownerId)
                .orElseThrow(() -> notFound("Exam not found"));
    }

    private Exam requirePublishedExam(long examId) {
        return examRepository.findByIdAndLifecycleState(examId, ExamLifecycleState.PUBLISHED)
                .orElseThrow(() -> notFound("Published exam not found"));
    }

    private static void validateQuestion(QuestionRequest request, boolean requireExamId) {
        if (request == null
                || (requireExamId && (request.examId() == null || request.examId() <= 0))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid examId is required");
        }
        if (isBlank(request.questionText())
                || isBlank(request.optionA())
                || isBlank(request.optionB())
                || isBlank(request.optionC())
                || isBlank(request.optionD())
                || request.marks() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question text, four options, and positive marks are required");
        }
        resolveCorrectAnswer(request);
    }

    private static void applyRequest(Question question, QuestionRequest request) {
        question.setQuestionText(request.questionText().trim());
        question.setOptionA(request.optionA().trim());
        question.setOptionB(request.optionB().trim());
        question.setOptionC(request.optionC().trim());
        question.setOptionD(request.optionD().trim());
        question.setCorrectAnswer(resolveCorrectAnswer(request));
        question.setMarks(request.marks());
    }

    private static String resolveCorrectAnswer(QuestionRequest request) {
        if (isBlank(request.correctAnswer())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Correct answer is required");
        }
        String answer = request.correctAnswer().trim();
        String normalized = answer.toUpperCase(Locale.ROOT);
        if (normalized.length() == 1 && "ABCD".contains(normalized)) {
            return normalized;
        }

        String[] options = {
                request.optionA().trim(),
                request.optionB().trim(),
                request.optionC().trim(),
                request.optionD().trim()
        };
        int match = -1;
        for (int i = 0; i < options.length; i++) {
            if (answer.equalsIgnoreCase(options[i])) {
                if (match != -1) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Correct answer must identify exactly one option");
                }
                match = i;
            }
        }
        if (match == -1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Correct answer must be A-D or match one option");
        }
        return String.valueOf((char) ('A' + match));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}