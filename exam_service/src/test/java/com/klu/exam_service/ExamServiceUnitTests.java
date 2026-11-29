package com.klu.exam_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.klu.exam_service.dto.ExamRequest;
import com.klu.exam_service.dto.ExamResponse;
import com.klu.exam_service.entity.Exam;
import com.klu.exam_service.entity.ExamLifecycleState;
import com.klu.exam_service.repository.ExamRepository;
import com.klu.exam_service.repository.QuestionRepository;
import com.klu.exam_service.service.ExamService;

@ExtendWith(MockitoExtension.class)
class ExamServiceUnitTests {

    @Mock
    private ExamRepository examRepository;

    @Mock
    private QuestionRepository questionRepository;

    @InjectMocks
    private ExamService examService;

    @Test
    void creationAssignsAuthenticatedOwnerAndStartsAsDraft() {
        when(examRepository.save(any(Exam.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExamResponse response = examService.createExam(request("Biology"), 42L);

        assertEquals(42L, response.ownerId());
        assertEquals(ExamLifecycleState.DRAFT, response.lifecycleState());
        assertEquals(false, response.status());
        verify(examRepository).save(any(Exam.class));
    }

    @Test
    void teacherListingUsesOnlyThatOwnersExams() {
        Exam exam = exam(1L, 42L, ExamLifecycleState.DRAFT);
        when(examRepository.findByOwnerId(42L)).thenReturn(List.of(exam));

        List<ExamResponse> results = examService.getExamsForTeacher(42L);

        assertEquals(1, results.size());
        assertEquals(1L, results.get(0).id());
        verify(examRepository).findByOwnerId(42L);
    }

    @Test
    void publishedListingQueriesOnlyPublishedState() {
        when(examRepository.findByLifecycleState(ExamLifecycleState.PUBLISHED))
                .thenReturn(List.of(exam(1L, 42L, ExamLifecycleState.PUBLISHED)));

        List<ExamResponse> results = examService.getPublishedExams();

        assertEquals(1, results.size());
        assertEquals(ExamLifecycleState.PUBLISHED, results.get(0).lifecycleState());
        verify(examRepository).findByLifecycleState(ExamLifecycleState.PUBLISHED);
    }

    @Test
    void anotherTeachersExamIsNotReadableOrUpdatable() {
        when(examRepository.findByIdAndOwnerId(7L, 99L)).thenReturn(Optional.empty());

        ResponseStatusException readError = assertThrows(
                ResponseStatusException.class,
                () -> examService.getExamForTeacher(7L, 99L));
        ResponseStatusException updateError = assertThrows(
                ResponseStatusException.class,
                () -> examService.updateExam(7L, request("Changed"), 99L));

        assertEquals(HttpStatus.NOT_FOUND, readError.getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, updateError.getStatusCode());
        verify(examRepository, never()).save(any(Exam.class));
    }

    @Test
    void publishAndCloseApplyValidTransitionsAndRejectInvalidTransitions() {
        Exam draft = exam(1L, 42L, ExamLifecycleState.DRAFT);
        when(examRepository.findByIdAndOwnerId(1L, 42L)).thenReturn(Optional.of(draft));
        when(examRepository.save(any(Exam.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExamResponse published = examService.publishExam(1L, 42L);

        assertEquals(ExamLifecycleState.PUBLISHED, published.lifecycleState());
        assertEquals(true, published.status());
        assertThrows(ResponseStatusException.class, () -> examService.publishExam(1L, 42L));

        ExamResponse closed = examService.closeExam(1L, 42L);

        assertEquals(ExamLifecycleState.CLOSED, closed.lifecycleState());
        assertEquals(false, closed.status());
        assertThrows(ResponseStatusException.class, () -> examService.closeExam(1L, 42L));
    }

    @Test
    void examWithQuestionsCannotBeDeleted() {
        Exam exam = exam(1L, 42L, ExamLifecycleState.DRAFT);
        when(examRepository.findByIdAndOwnerId(1L, 42L)).thenReturn(Optional.of(exam));
        when(questionRepository.existsByExam_Id(1L)).thenReturn(true);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> examService.deleteExam(1L, 42L));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(examRepository, never()).delete(exam);
    }

    private static ExamRequest request(String title) {
        return new ExamRequest(title, "Description", LocalDate.of(2026, 12, 1), 30, 20);
    }

    private static Exam exam(long id, long ownerId, ExamLifecycleState state) {
        Exam exam = new Exam();
        exam.setId(id);
        exam.setOwnerId(ownerId);
        exam.setLifecycleState(state);
        exam.setTitle("Exam " + id);
        exam.setDate(LocalDate.of(2026, 12, 1));
        exam.setDurationMinutes(30);
        exam.setTotalMarks(20);
        exam.setStatus(state == ExamLifecycleState.PUBLISHED);
        return exam;
    }
}
