package com.klu.submission_service.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.klu.submission_service.entity.Submission;
import com.klu.submission_service.repository.SubmissionRepository;
import com.klu.submission_service.security.AuthenticatedUser;

@Service
public class SubmissionService {

    private final SubmissionRepository submissionRepository;

    public SubmissionService(SubmissionRepository submissionRepository) {
        this.submissionRepository = submissionRepository;
    }

    public Submission createSubmission(Submission submission, long authenticatedStudentId) {
        submission.setStudentId(authenticatedStudentId);
        submission.setStatus("SUBMITTED");
        submission.setScore(0);
        return submissionRepository.save(submission);
    }

    public List<Submission> getAllSubmissions() {
        return submissionRepository.findAll();
    }

    public List<Submission> getSubmissionsFor(AuthenticatedUser user) {
        if ("STUDENT".equals(user.role())) {
            return submissionRepository.findByStudentId(user.userId());
        }
        return submissionRepository.findAll();
    }

    public Submission getSubmissionById(long id) {
        return submissionRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Submission not found"));
    }

    public Submission getSubmissionByIdFor(long id, AuthenticatedUser user) {
        Submission submission = getSubmissionById(id);
        if ("STUDENT".equals(user.role()) && submission.getStudentId() != user.userId()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return submission;
    }

    public Submission updateSubmission(long id, Submission submission) {
        Submission existing = getSubmissionById(id);

        existing.setStudentId(submission.getStudentId());
        existing.setExamId(submission.getExamId());
        existing.setAnswers(submission.getAnswers());
        existing.setScore(submission.getScore());
        existing.setStatus(submission.getStatus());

        return submissionRepository.save(existing);
    }

    public void deleteSubmission(long id) {
        Submission submission = getSubmissionById(id);
        submissionRepository.delete(submission);
    }
}