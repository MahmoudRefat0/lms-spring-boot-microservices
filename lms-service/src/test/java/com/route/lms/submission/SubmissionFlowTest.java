package com.route.lms.submission;

import com.route.lms.support.ApiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SubmissionFlowTest extends ApiTest {

    private static final String PAST = "2026-01-01T00:00:00Z";
    private static final String FUTURE = "2099-01-01T00:00:00Z";

    private int cohort;

    @BeforeEach
    void enrollAhmed() throws Exception {
        cohort = openCohort(JAVA, 5);
        enroll(cohort, AHMED).andExpect(status().isCreated());
    }

    @Test
    void studentSubmitsOnlyOnce() throws Exception {
        int assignment = createAssignment(FUTURE, "REJECT_LATE", "null");

        submit(assignment, AHMED).andExpect(status().isCreated())
                .andExpect(jsonPath("$.late").value(false))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
        expectConflict(submit(assignment, AHMED), "ALREADY_SUBMITTED");
        submit(assignment, SARA).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("NOT_ENROLLED"));
        submit(assignment, MONA).andExpect(status().isForbidden());
    }

    @Test
    void rejectLateRefusesLateSubmission() throws Exception {
        submit(createAssignment(PAST, "REJECT_LATE", "null"), AHMED)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DEADLINE_PASSED"));
    }

    @Test
    void penaltyReducesOnlyLateSubmissions() throws Exception {
        int late = idOf(submit(createAssignment(PAST, "FIXED_PENALTY", "10"), AHMED)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.late").value(true)));
        grade(late, "90", MONA).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("GRADED"))
                .andExpect(jsonPath("$.score").value(90))
                .andExpect(jsonPath("$.finalScore").value(81.0));

        int onTime = idOf(submit(createAssignment(FUTURE, "FIXED_PENALTY", "10"), AHMED));
        grade(onTime, "90", MONA).andExpect(jsonPath("$.finalScore").value(90));
    }

    @Test
    void onlyTheAuthorTheInstructorAndAdminsSeeTheSubmission() throws Exception {
        int submission = idOf(submit(createAssignment(FUTURE, "REJECT_LATE", "null"), AHMED));

        for (String allowed : new String[]{AHMED, MONA, ADMIN}) {
            view(submission, allowed).andExpect(status().isOk());
        }
        // Not 403: they must not learn that the submission exists.
        for (String stranger : new String[]{SARA, KARIM}) {
            view(submission, stranger).andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("SUBMISSION_NOT_FOUND"));
        }
        view(Integer.MAX_VALUE, AHMED).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SUBMISSION_NOT_FOUND"));
    }

    @Test
    void onlyTheInstructorGradesWithAValidScore() throws Exception {
        int submission = idOf(submit(createAssignment(FUTURE, "REJECT_LATE", "null"), AHMED));

        grade(submission, "50", KARIM).andExpect(status().isNotFound());
        grade(submission, "50", ADMIN).andExpect(status().isForbidden());
        grade(submission, "50", AHMED).andExpect(status().isForbidden());
        grade(submission, "100.5", MONA).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SCORE_TOO_HIGH"));
        grade(submission, "-1", MONA).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.score").exists());
        grade(submission, "100", MONA).andExpect(status().isOk());
    }

    @Test
    void assignmentRules() throws Exception {
        postAssignment(FUTURE, "FIXED_PENALTY", "null", MONA)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("PENALTY_REQUIRED"));
        postAssignment(FUTURE, "FIXED_PENALTY", "51", MONA)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.penaltyPercent").exists());
        postAssignment(FUTURE, "REJECT_LATE", "null", KARIM).andExpect(status().isForbidden());
        changeStatus(cohort, "CANCELLED").andExpect(status().isOk());
        expectConflict(postAssignment(FUTURE, "REJECT_LATE", "null", MONA), "COHORT_ENDED");
    }

    private int createAssignment(String dueAt, String policy, String penalty) throws Exception {
        return idOf(postAssignment(dueAt, policy, penalty, MONA).andExpect(status().isCreated()));
    }

    private ResultActions postAssignment(String dueAt, String policy, String penalty, String email) throws Exception {
        return send(post("/api/v1/cohorts/{id}/assignments", cohort), email, """
                {"title": "Homework", "description": "Write a class", "maxScore": 100, "dueAt": "%s",
                 "latePolicy": "%s", "penaltyPercent": %s}""".formatted(dueAt, policy, penalty));
    }

    private ResultActions submit(int assignment, String email) throws Exception {
        return send(post("/api/v1/assignments/{id}/submissions", assignment), email, """
                {"content": "https://github.com/example/homework"}""");
    }

    private ResultActions grade(int submission, String score, String email) throws Exception {
        return send(put("/api/v1/submissions/{id}/grade", submission), email, """
                {"score": %s, "feedback": "Good work"}""".formatted(score));
    }

    private ResultActions view(int submission, String email) throws Exception {
        return send(get("/api/v1/submissions/{id}", submission), email);
    }
}
