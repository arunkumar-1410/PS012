package com.klu.exam_service.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.klu.exam_service.entity.Exam;
import com.klu.exam_service.entity.ExamLifecycleState;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    List<Exam> findByOwnerId(Long ownerId);

    List<Exam> findByLifecycleState(ExamLifecycleState lifecycleState);

    Optional<Exam> findByIdAndOwnerId(Long id, Long ownerId);

    Optional<Exam> findByIdAndLifecycleState(Long id, ExamLifecycleState lifecycleState);
}
