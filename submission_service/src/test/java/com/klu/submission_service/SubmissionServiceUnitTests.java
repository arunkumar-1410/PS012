package com.klu.submission_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.klu.submission_service.entity.Submission;
import com.klu.submission_service.repository.SubmissionRepository;
import com.klu.submission_service.security.AuthenticatedUser;
import com.klu.submission_service.service.SubmissionService;

@ExtendWith(MockitoExtension.class)
class SubmissionServiceUnitTests {

    @Mock
    private SubmissionRepository submissionRepository;

    @InjectMocks
    private SubmissionService submissionService;

    @Test
    void creationUsesAuthenticatedStudentAndResetsServerOwnedFields() {
        Submission request = new Submission();
        request.setStudentId(999L);
        request.setExamId(5L);
        request.setAnswers("A");
        request.setScore(100);
        request.setStatus("DRAFT");
        when(submissionRepository.save(any(Submission.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Submission saved = submissionService.createSubmission(request, 42L);

        assertEquals(42L, saved.getStudentId());
        assertEquals("SUBMITTED", saved.getStatus());
        assertEquals(0, saved.getScore());
        verify(submissionRepository).save(request);
    }

    @Test
    void studentListUsesOnlyAuthenticatedStudentId() {
        AuthenticatedUser student = new AuthenticatedUser(42L, "STUDENT");
        when(submissionRepository.findByStudentId(42L)).thenReturn(List.of(new Submission()));

        List<Submission> results = submissionService.getSubmissionsFor(student);

        assertEquals(1, results.size());
        verify(submissionRepository).findByStudentId(42L);
    }

    @Test
    void studentCannotReadAnotherStudentsSubmission() {
        Submission submission = new Submission();
        submission.setId(8L);
        submission.setStudentId(99L);
        when(submissionRepository.findById(8L)).thenReturn(java.util.Optional.of(submission));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> submissionService.getSubmissionByIdFor(
                        8L, new AuthenticatedUser(42L, "STUDENT")));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void studentCanReadOwnSubmission() {
        Submission submission = new Submission();
        submission.setId(8L);
        submission.setStudentId(42L);
        when(submissionRepository.findById(8L)).thenReturn(java.util.Optional.of(submission));

        Submission result = submissionService.getSubmissionByIdFor(
                8L, new AuthenticatedUser(42L, "STUDENT"));

        assertEquals(submission, result);
    }
}
