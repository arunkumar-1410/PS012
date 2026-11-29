package com.klu.exam_service.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.klu.exam_service.entity.Question;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    List<Question> findByExam_OwnerId(Long ownerId);

    List<Question> findByExam_Id(Long examId);

    Optional<Question> findByIdAndExam_OwnerId(Long id, Long ownerId);

    boolean existsByExam_Id(Long examId);
}