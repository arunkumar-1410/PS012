package com.klu.exam_service.dto;

import java.time.LocalDate;

public record ExamRequest(
        String title,
        String description,
        LocalDate date,
        long durationMinutes,
        long totalMarks) {
}
