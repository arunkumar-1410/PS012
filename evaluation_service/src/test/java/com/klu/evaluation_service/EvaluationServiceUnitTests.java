package com.klu.evaluation_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.klu.evaluation_service.entity.Evaluation;
import com.klu.evaluation_service.repository.EvaluationRepository;
import com.klu.evaluation_service.security.AuthenticatedUser;
import com.klu.evaluation_service.service.EvaluationService;

@ExtendWith(MockitoExtension.class)
class EvaluationServiceUnitTests {

    @Mock
    private EvaluationRepository evaluationRepository;

    @InjectMocks
    private EvaluationService evaluationService;

    @Test
    void creationSetsEvaluatedStatus() {
        Evaluation request = new Evaluation();
        request.setSubmissionId(3L);
        request.setStudentId(42L);
        request.setTotalMarks(10);
        request.setObtainedMarks(8);
        when(evaluationRepository.save(any(Evaluation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Evaluation saved = evaluationService.createEvaluation(request);

        assertEquals("EVALUATED", saved.getStatus());
        verify(evaluationRepository).save(request);
    }

    @Test
    void resultListUsesAuthenticatedStudentId() {
        AuthenticatedUser student = new AuthenticatedUser(42L, "STUDENT");
        when(evaluationRepository.findByStudentId(42L)).thenReturn(List.of(new Evaluation()));

        List<Evaluation> results = evaluationService.getEvaluationsFor(student);

        assertEquals(1, results.size());
        verify(evaluationRepository).findByStudentId(42L);
    }

    @Test
    void studentCannotReadAnotherStudentsEvaluation() {
        Evaluation evaluation = new Evaluation();
        evaluation.setId(9L);
        evaluation.setStudentId(99L);
        when(evaluationRepository.findById(9L)).thenReturn(Optional.of(evaluation));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> evaluationService.getEvaluationByIdFor(
                        9L, new AuthenticatedUser(42L, "STUDENT")));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    @Test
    void studentCanReadOwnEvaluation() {
        Evaluation evaluation = new Evaluation();
        evaluation.setId(9L);
        evaluation.setStudentId(42L);
        when(evaluationRepository.findById(9L)).thenReturn(Optional.of(evaluation));

        Evaluation result = evaluationService.getEvaluationByIdFor(
                9L, new AuthenticatedUser(42L, "STUDENT"));

        assertEquals(evaluation, result);
    }
}
