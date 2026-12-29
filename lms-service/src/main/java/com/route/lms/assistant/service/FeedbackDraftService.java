package com.route.lms.assistant.service;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.assistant.client.AssistantClient;
import com.route.lms.assistant.client.AssistantProperties;
import com.route.lms.assistant.dto.FeedbackDraftSummary;
import com.route.lms.common.error.ApiException;
import com.route.lms.course.service.CourseAccess;
import com.route.lms.security.UserPrincipal;
import com.route.lms.submission.entity.Submission;
import com.route.lms.submission.entity.SubmissionStatus;
import com.route.lms.submission.repository.SubmissionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;

/**
 * Asks the assistant for a feedback draft for every ungraded submission of an assignment.
 */
@Slf4j
@Service
public class FeedbackDraftService {

    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final AssistantClient assistantClient;

    // Shared by all requests: two instructors together still make at most 5 calls at the same time.
    private final Semaphore permits;

    public FeedbackDraftService(AssignmentRepository assignmentRepository,
                                SubmissionRepository submissionRepository,
                                AssistantClient assistantClient,
                                AssistantProperties properties) {
        this.assignmentRepository = assignmentRepository;
        this.submissionRepository = submissionRepository;
        this.assistantClient = assistantClient;
        this.permits = new Semaphore(properties.parallelCalls());
    }

    // Not @Transactional: every draft is saved on its own, so one failure does not undo the others.
    public FeedbackDraftSummary generate(Long assignmentId, UserPrincipal user) {
        Assignment assignment = assignmentRepository.findWithCohortById(assignmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ASSIGNMENT_NOT_FOUND",
                        "Assignment not found"));
        CourseAccess.requireInstructor(assignment.getCohort().getCourse(), user);
        List<Submission> submissions =
                submissionRepository.findByAssignmentIdAndStatus(assignmentId, SubmissionStatus.SUBMITTED);

        int succeeded = 0;
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            // Start all the calls first, then collect the results one by one.
            List<Draft> drafts = submissions.stream()
                    .map(submission -> new Draft(submission.getId(), CompletableFuture.supplyAsync(
                            () -> requestDraft(assignment, submission), executor)))
                    .toList();
            for (Draft draft : drafts) {
                if (save(draft)) {
                    succeeded++;
                }
            }
        }
        return new FeedbackDraftSummary(submissions.size(), succeeded, submissions.size() - succeeded);
    }

    // Runs on a virtual thread. The client has a timeout, so a permit is always given back.
    private String requestDraft(Assignment assignment, Submission submission) {
        permits.acquireUninterruptibly();
        try {
            return assistantClient.draftFeedback(
                    assignment.getDescription(), assignment.getMaxScore(), submission.getContent());
        } finally {
            permits.release();
        }
    }

    private boolean save(Draft draft) {
        try {
            return submissionRepository.saveAiDraft(draft.submissionId(), draft.text().join()) == 1;
        } catch (RuntimeException e) {
            log.warn("No feedback draft for submission {}: {}", draft.submissionId(), e.getMessage());
            return false;
        }
    }

    private record Draft(Long submissionId, CompletableFuture<String> text) {
    }
}
