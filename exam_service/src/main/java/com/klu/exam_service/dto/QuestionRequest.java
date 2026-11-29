package com.klu.exam_service.dto;

public record QuestionRequest(
        Long examId,
        String questionText,
        String optionA,
        String optionB,
        String optionC,
        String optionD,
        String correctAnswer,
        long marks) {
}
