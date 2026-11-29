package com.klu.submission_service.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.web.bind.annotation.*;

import com.klu.submission_service.entity.Submission;
import com.klu.submission_service.security.AuthenticatedUser;
import com.klu.submission_service.service.SubmissionService;

@RestController
@RequestMapping("/api/submissions")
public class SubmissionController {

    private final SubmissionService submissionService;

    public SubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Submission> createSubmission(
            @RequestBody Submission submission,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {

        return new ResponseEntity<>(
                submissionService.createSubmission(
                        submission,
                        AuthenticatedUser.from(principal).userId()),
                HttpStatus.CREATED
        );
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<List<Submission>> getAllSubmissions(
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        return ResponseEntity.ok(
                submissionService.getSubmissionsFor(AuthenticatedUser.from(principal)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<Submission> getSubmissionById(
            @PathVariable long id,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {

        return ResponseEntity.ok(
                submissionService.getSubmissionByIdFor(
                        id,
                        AuthenticatedUser.from(principal))
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Submission> updateSubmission(
            @PathVariable long id,
            @RequestBody Submission submission) {

        return ResponseEntity.ok(
                submissionService.updateSubmission(id, submission)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    public ResponseEntity<Void> deleteSubmission(
            @PathVariable long id) {

        submissionService.deleteSubmission(id);

        return ResponseEntity.noContent().build();
    }
}