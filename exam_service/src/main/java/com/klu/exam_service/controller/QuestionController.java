package com.klu.exam_service.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klu.exam_service.dto.QuestionRequest;
import com.klu.exam_service.dto.StudentQuestionResponse;
import com.klu.exam_service.dto.TeacherQuestionResponse;
import com.klu.exam_service.security.AuthenticatedUser;
import com.klu.exam_service.service.QuestionService;

@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @PostMapping
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<TeacherQuestionResponse> createQuestion(
            @RequestBody QuestionRequest request,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(questionService.createQuestion(request, user.userId()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    public ResponseEntity<?> getAllQuestions(
            @RequestParam(required = false) Long examId,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        if (user.role().equals("STUDENT")) {
            if (examId == null) {
                throw new org.springframework.web.server.ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Students must request questions for a specific examId");
            }
            List<StudentQuestionResponse> questions =
                    questionService.getQuestionsForStudent(examId);
            return ResponseEntity.ok(questions);
        }
        List<TeacherQuestionResponse> questions =
                questionService.getQuestionsForTeacher(examId, user.userId());
        return ResponseEntity.ok(questions);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    public ResponseEntity<?> getQuestionById(
            @PathVariable long id,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        if (user.role().equals("STUDENT")) {
            return ResponseEntity.ok(questionService.getQuestionForStudent(id));
        }
        return ResponseEntity.ok(questionService.getQuestionForTeacher(id, user.userId()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<TeacherQuestionResponse> updateQuestion(
            @PathVariable long id,
            @RequestBody QuestionRequest request,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        return ResponseEntity.ok(questionService.updateQuestion(id, request, user.userId()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<Void> deleteQuestion(
            @PathVariable long id,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        AuthenticatedUser user = AuthenticatedUser.from(principal);
        questionService.deleteQuestion(id, user.userId());
        return ResponseEntity.noContent().build();
    }
}