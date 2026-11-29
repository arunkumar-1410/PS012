package com.klu.evaluation_service.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.web.bind.annotation.*;

import com.klu.evaluation_service.entity.Evaluation;
import com.klu.evaluation_service.security.AuthenticatedUser;
import com.klu.evaluation_service.service.EvaluationService;

@RestController
@RequestMapping("/api/evaluations")
public class EvaluationController {

    private final EvaluationService evaluationService;

    public EvaluationController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Evaluation> createEvaluation(
            @RequestBody Evaluation evaluation) {

        return new ResponseEntity<>(
                evaluationService.createEvaluation(evaluation),
                HttpStatus.CREATED
        );
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<Evaluation>> getAllEvaluations(
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {
        return ResponseEntity.ok(
                evaluationService.getEvaluationsFor(AuthenticatedUser.from(principal)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<Evaluation> getEvaluationById(
            @PathVariable long id,
            @AuthenticationPrincipal OAuth2AuthenticatedPrincipal principal) {

        return ResponseEntity.ok(
                evaluationService.getEvaluationByIdFor(
                        id,
                        AuthenticatedUser.from(principal))
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Evaluation> updateEvaluation(
            @PathVariable long id,
            @RequestBody Evaluation evaluation) {

        return ResponseEntity.ok(
                evaluationService.updateEvaluation(id, evaluation)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteEvaluation(
            @PathVariable long id) {

        evaluationService.deleteEvaluation(id);

        return ResponseEntity.noContent().build();
    }
}