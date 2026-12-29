package com.route.lms.assistant.service;

import com.route.lms.assignment.entity.Assignment;
import com.route.lms.assignment.repository.AssignmentRepository;
import com.route.lms.assistant.client.AssistantClient;
import com.route.lms.assistant.client.AssistantProperties;
import com.route.lms.assistant.dto.FeedbackDraftSummary;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.course.entity.Course;
import com.route.lms.security.UserPrincipal;
import com.route.lms.submission.entity.Submission;
import com.route.lms.submission.entity.SubmissionStatus;
import com.route.lms.submission.repository.SubmissionRepository;
import com.route.lms.user.entity.User;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FeedbackDraftServiceTest {

    private final AssignmentRepository assignments = mock(AssignmentRepository.class);
    private final SubmissionRepository submissions = mock(SubmissionRepository.class);
    private final AssistantClient client = mock(AssistantClient.class);
    private final FeedbackDraftService service = new FeedbackDraftService(assignments, submissions, client,
            new AssistantProperties(URI.create("http://localhost"), "key", Duration.ofSeconds(1), 10, 5));

    @Test
    void runsAtMostFiveCallsAndSurvivesOneFailure() {
        when(assignments.findWithCohortById(1L)).thenReturn(Optional.of(assignmentOfInstructor(7L)));
        List<Submission> twenty = LongStream.rangeClosed(1, 20).mapToObj(this::submission).toList();
        when(submissions.findByAssignmentIdAndStatus(1L, SubmissionStatus.SUBMITTED)).thenReturn(twenty);
        when(submissions.saveAiDraft(anyLong(), any())).thenReturn(1);

        AtomicInteger running = new AtomicInteger();
        AtomicInteger highest = new AtomicInteger();
        when(client.draftFeedback(any(), anyInt(), any())).thenAnswer(call -> {
            highest.accumulateAndGet(running.incrementAndGet(), Math::max);
            Thread.sleep(50);
            running.decrementAndGet();
            if (call.getArgument(2).equals("Answer 3")) {
                throw new IllegalStateException("Simulated failure");
            }
            return "Draft for " + call.getArgument(2);
        });

        FeedbackDraftSummary summary = service.generate(1L, instructor(7L));

        assertThat(summary).isEqualTo(new FeedbackDraftSummary(20, 19, 1));
        // Exactly 5: the calls do run in parallel, and never more than the limit.
        assertThat(highest).hasValue(5);
        verify(submissions).saveAiDraft(20L, "Draft for Answer 20");
        verify(submissions, never()).saveAiDraft(eq(3L), any());
    }

    private UserPrincipal instructor(Long id) {
        UserPrincipal principal = mock(UserPrincipal.class);
        when(principal.getId()).thenReturn(id);
        return principal;
    }

    private Assignment assignmentOfInstructor(Long id) {
        User instructor = new User();
        instructor.setId(id);
        Course course = new Course();
        course.setInstructor(instructor);
        Cohort cohort = new Cohort();
        cohort.setCourse(course);
        Assignment assignment = new Assignment();
        assignment.setCohort(cohort);
        assignment.setDescription("Write a class");
        assignment.setMaxScore(100);
        return assignment;
    }

    private Submission submission(Long id) {
        Submission submission = new Submission();
        submission.setId(id);
        submission.setContent("Answer " + id);
        return submission;
    }
}
