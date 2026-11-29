package com.klu.exam_service.dto;

import com.klu.exam_service.entity.Question;

public record TeacherQuestionResponse(
        long id,
        long examId,
        String questionText,
        String optionA,
        String optionB,
        String optionC,
        String optionD,
        String correctAnswer,
        long marks) {

    public static TeacherQuestionResponse from(Question question) {
        return new TeacherQuestionResponse(
                question.getId(),
                question.getExam().getId(),
                question.getQuestionText(),
                question.getOptionA(),
                question.getOptionB(),
                question.getOptionC(),
                question.getOptionD(),
                question.getCorrectAnswer(),
                question.getMarks());
    }
}
