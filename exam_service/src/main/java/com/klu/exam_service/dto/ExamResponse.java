package com.klu.exam_service.dto;

import java.time.LocalDate;

import com.klu.exam_service.entity.Exam;
import com.klu.exam_service.entity.ExamLifecycleState;

public record ExamResponse(
        long id,
        String title,
        String description,
        LocalDate date,
        long durationMinutes,
        boolean status,
        long totalMarks,
        Long ownerId,
        ExamLifecycleState lifecycleState) {

    public static ExamResponse from(Exam exam) {
        return new ExamResponse(
                exam.getId(),
                exam.getTitle(),
                exam.getDescription(),
                exam.getDate(),
                exam.getDurationMinutes(),
                exam.isStatus(),
                exam.getTotalMarks(),
                exam.getOwnerId(),
                exam.getLifecycleState());
    }
}
