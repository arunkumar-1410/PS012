package com.klu.exam_service.dto;

import com.klu.exam_service.entity.Question;

public record StudentQuestionResponse(
        long id,
        long examId,
        String questionText,
        String optionA,
        String optionB,
        String optionC,
        String optionD,
        long marks) {

    public static StudentQuestionResponse from(Question question) {
        return new StudentQuestionResponse(
                question.getId(),
                question.getExam().getId(),
                question.getQuestionText(),
                question.getOptionA(),
                question.getOptionB(),
                question.getOptionC(),
                question.getOptionD(),
                question.getMarks());
    }
}
