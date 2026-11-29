package com.klu.evaluation_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.klu.evaluation_service.entity.Evaluation;
import java.util.List;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {

    List<Evaluation> findByStudentId(long studentId);
}