package com.klu.exam_service.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klu.exam_service.dto.ExamRequest;
import com.klu.exam_service.dto.ExamResponse;
import com.klu.exam_service.security.AuthenticatedUser;
import com.klu.exam_service.service.ExamService;

@RestController
@RequestMapping("/api/exams")
public class ExamController {

    private final ExamService examService;

    public ExamController(ExamService examService) {
        this.examService = examService;
    }

    @PostMapping
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ExamResponse> createExam(
            @RequestBody ExamRequest request,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(examService.createExam(request, user.userId()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    public ResponseEntity<List<ExamResponse>> getAllExams(
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        List<ExamResponse> exams = user.role().equals("TEACHER")
                ? examService.getExamsForTeacher(user.userId())
                : examService.getPublishedExams();
        return ResponseEntity.ok(exams);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    public ResponseEntity<ExamResponse> getExamById(
            @PathVariable long id,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        ExamResponse exam = user.role().equals("TEACHER")
                ? examService.getExamForTeacher(id, user.userId())
                : examService.getPublishedExam(id);
        return ResponseEntity.ok(exam);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ExamResponse> updateExam(
            @PathVariable long id,
            @RequestBody ExamRequest request,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        return ResponseEntity.ok(examService.updateExam(id, request, user.userId()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<Void> deleteExam(
            @PathVariable long id,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        examService.deleteExam(id, user.userId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ExamResponse> publishExam(
            @PathVariable long id,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        return ResponseEntity.ok(examService.publishExam(id, user.userId()));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ExamResponse> closeExam(
            @PathVariable long id,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        return ResponseEntity.ok(examService.closeExam(id, user.userId()));
    }
}