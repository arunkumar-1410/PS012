package com.klu.exam_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.klu.exam_service.dto.QuestionRequest;
import com.klu.exam_service.dto.StudentQuestionResponse;
import com.klu.exam_service.dto.TeacherQuestionResponse;
import com.klu.exam_service.entity.Exam;
import com.klu.exam_service.entity.ExamLifecycleState;
import com.klu.exam_service.entity.Question;
import com.klu.exam_service.repository.ExamRepository;
import com.klu.exam_service.repository.QuestionRepository;
import com.klu.exam_service.service.QuestionService;

@ExtendWith(MockitoExtension.class)
class QuestionServiceUnitTests {

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private ExamRepository examRepository;

    @InjectMocks
    private QuestionService questionService;

    @Test
    void creationLinksQuestionToOwnedExamAndNormalizesAnswerText() {
        Exam exam = exam(5L, 42L, ExamLifecycleState.DRAFT);
        when(examRepository.findByIdAndOwnerId(5L, 42L)).thenReturn(Optional.of(exam));
        when(questionRepository.save(any(Question.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TeacherQuestionResponse response = questionService.createQuestion(request(5L, "Option B"), 42L);

        assertEquals(5L, response.examId());
        assertEquals("B", response.correctAnswer());
        verify(questionRepository).save(any(Question.class));
    }

    @Test
    void questionCannotBeAddedToAnotherTeachersExam() {
        when(examRepository.findByIdAndOwnerId(5L, 99L)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> questionService.createQuestion(request(5L, "B"), 99L));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(questionRepository, never()).save(any(Question.class));
    }

    @Test
    void invalidOrAmbiguousCorrectAnswerIsRejectedBeforePersistence() {
        QuestionRequest invalid = request(5L, "Option E");
        QuestionRequest ambiguous = new QuestionRequest(
                5L, "Question", "Same", "Same", "Third", "Fourth", "Same", 2);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(
                        ResponseStatusException.class,
                        () -> questionService.createQuestion(invalid, 42L))
                        .getStatusCode());
        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(
                        ResponseStatusException.class,
                        () -> questionService.createQuestion(ambiguous, 42L))
                        .getStatusCode());
        verify(questionRepository, never()).save(any(Question.class));
    }

    @Test
    void studentReadMapsToSafeDtoWithoutCorrectAnswerComponent() {
        Exam exam = exam(5L, 42L, ExamLifecycleState.PUBLISHED);
        Question question = question(9L, exam);
        when(examRepository.findByIdAndLifecycleState(5L, ExamLifecycleState.PUBLISHED))
                .thenReturn(Optional.of(exam));
        when(questionRepository.findByExam_Id(5L)).thenReturn(List.of(question));

        List<StudentQuestionResponse> responses = questionService.getQuestionsForStudent(5L);

        assertEquals(1, responses.size());
        assertEquals(5L, responses.get(0).examId());
        assertFalse(Arrays.stream(StudentQuestionResponse.class.getRecordComponents())
                .anyMatch(component -> component.getName().equals("correctAnswer")));
    }

    @Test
    void studentCannotReadQuestionsForDraftExam() {
        when(examRepository.findByIdAndLifecycleState(5L, ExamLifecycleState.PUBLISHED))
                .thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> questionService.getQuestionsForStudent(5L));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(questionRepository, never()).findByExam_Id(5L);
    }

    @Test
    void teacherQuestionReadIsScopedByOwnerId() {
        Exam exam = exam(5L, 42L, ExamLifecycleState.DRAFT);
        Question question = question(9L, exam);
        when(questionRepository.findByIdAndExam_OwnerId(9L, 42L))
                .thenReturn(Optional.of(question));

        TeacherQuestionResponse response = questionService.getQuestionForTeacher(9L, 42L);

        assertEquals("B", response.correctAnswer());
        verify(questionRepository).findByIdAndExam_OwnerId(9L, 42L);
    }

    private static QuestionRequest request(long examId, String correctAnswer) {
        return new QuestionRequest(
                examId, "Question", "Option A", "Option B", "Option C", "Option D",
                correctAnswer, 2);
    }

    private static Exam exam(long id, long ownerId, ExamLifecycleState state) {
        Exam exam = new Exam();
        exam.setId(id);
        exam.setOwnerId(ownerId);
        exam.setLifecycleState(state);
        return exam;
    }

    private static Question question(long id, Exam exam) {
        Question question = new Question();
        question.setId(id);
        question.setExam(exam);
        question.setQuestionText("Question");
        question.setOptionA("Option A");
        question.setOptionB("Option B");
        question.setOptionC("Option C");
        question.setOptionD("Option D");
        question.setCorrectAnswer("B");
        question.setMarks(2);
        return question;
    }
}
