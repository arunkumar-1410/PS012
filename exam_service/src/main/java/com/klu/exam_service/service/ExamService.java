package com.klu.exam_service.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.klu.exam_service.dto.ExamRequest;
import com.klu.exam_service.dto.ExamResponse;
import com.klu.exam_service.entity.Exam;
import com.klu.exam_service.entity.ExamLifecycleState;
import com.klu.exam_service.repository.ExamRepository;
import com.klu.exam_service.repository.QuestionRepository;

@Service
public class ExamService {

    private final ExamRepository examRepository;
    private final QuestionRepository questionRepository;

    public ExamService(ExamRepository examRepository, QuestionRepository questionRepository) {
        this.examRepository = examRepository;
        this.questionRepository = questionRepository;
    }

    @Transactional
    public ExamResponse createExam(ExamRequest request, long ownerId) {
        validateExam(request);
        Exam exam = new Exam();
        applyRequest(exam, request);
        exam.setOwnerId(ownerId);
        exam.setLifecycleState(ExamLifecycleState.DRAFT);
        exam.setStatus(false);
        return ExamResponse.from(examRepository.save(exam));
    }

    @Transactional(readOnly = true)
    public List<ExamResponse> getExamsForTeacher(long ownerId) {
        return examRepository.findByOwnerId(ownerId).stream()
                .map(ExamResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ExamResponse> getPublishedExams() {
        return examRepository.findByLifecycleState(ExamLifecycleState.PUBLISHED).stream()
                .map(ExamResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ExamResponse getExamForTeacher(long id, long ownerId) {
        return ExamResponse.from(requireOwnedExam(id, ownerId));
    }

    @Transactional(readOnly = true)
    public ExamResponse getPublishedExam(long id) {
        return ExamResponse.from(examRepository
                .findByIdAndLifecycleState(id, ExamLifecycleState.PUBLISHED)
                .orElseThrow(() -> notFound("Published exam not found")));
    }

    @Transactional
    public ExamResponse updateExam(long id, ExamRequest request, long ownerId) {
        validateExam(request);
        Exam exam = requireOwnedExam(id, ownerId);
        applyRequest(exam, request);
        return ExamResponse.from(examRepository.save(exam));
    }

    @Transactional
    public void deleteExam(long id, long ownerId) {
        Exam exam = requireOwnedExam(id, ownerId);
        if (questionRepository.existsByExam_Id(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Delete the exam's questions before deleting the exam");
        }
        examRepository.delete(exam);
    }

    @Transactional
    public ExamResponse publishExam(long id, long ownerId) {
        Exam exam = requireOwnedExam(id, ownerId);
        if (exam.getLifecycleState() != ExamLifecycleState.DRAFT) {
            throw invalidTransition();
        }
        exam.setLifecycleState(ExamLifecycleState.PUBLISHED);
        exam.setStatus(true);
        return ExamResponse.from(examRepository.save(exam));
    }

    @Transactional
    public ExamResponse closeExam(long id, long ownerId) {
        Exam exam = requireOwnedExam(id, ownerId);
        if (exam.getLifecycleState() != ExamLifecycleState.PUBLISHED) {
            throw invalidTransition();
        }
        exam.setLifecycleState(ExamLifecycleState.CLOSED);
        exam.setStatus(false);
        return ExamResponse.from(examRepository.save(exam));
    }

    private Exam requireOwnedExam(long id, long ownerId) {
        return examRepository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> notFound("Exam not found"));
    }

    private static void validateExam(ExamRequest request) {
        if (request == null || request.title() == null || request.title().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Exam title is required");
        }
        if (request.durationMinutes() <= 0 || request.totalMarks() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duration and total marks must be greater than zero");
        }
    }

    private static void applyRequest(Exam exam, ExamRequest request) {
        exam.setTitle(request.title().trim());
        exam.setDescription(request.description());
        exam.setDate(request.date());
        exam.setDurationMinutes(request.durationMinutes());
        exam.setTotalMarks(request.totalMarks());
    }

    private static ResponseStatusException invalidTransition() {
        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only DRAFT exams can be published and only PUBLISHED exams can be closed");
    }

    private static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}