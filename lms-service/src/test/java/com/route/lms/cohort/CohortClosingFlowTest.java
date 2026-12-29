package com.route.lms.cohort;

import com.route.lms.certificate.entity.Certificate;
import com.route.lms.certificate.repository.CertificateRepository;
import com.route.lms.support.ApiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CohortClosingFlowTest extends ApiTest {

    private static final String OMAR = "omar@route.dev";
    private static final String NOUR = "nour@route.dev";

    @Autowired
    private CertificateRepository certificateRepository;

    private int cohort;

    @BeforeEach
    void openJavaCohort() throws Exception {
        cohort = openCohort(JAVA, 10);
    }

    @Test
    void closingGradesStudentsAndIssuesCertificates() throws Exception {
        int ahmedEnrollment = idOf(enroll(cohort, AHMED));
        enroll(cohort, SARA).andExpect(status().isCreated());
        int homework = newAssignment();
        submitAndGrade(homework, AHMED, "60");
        submitAndGrade(homework, SARA, "59.99");
        changeStatus(cohort, "IN_PROGRESS").andExpect(status().isOk());

        close(MONA).andExpect(status().isForbidden());
        close(ADMIN).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.passed").value(1))
                .andExpect(jsonPath("$.failed").value(1));
        expectConflict(close(ADMIN), "COHORT_NOT_IN_PROGRESS");

        // Verifying needs no login.
        String code = certificateOf(ahmedEnrollment).getVerificationCode();
        assertThat(code).matches("[A-Z0-9]{8}");
        mockMvc.perform(get("/api/v1/certificates/verify/{code}", code)).andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Ahmed Ali"))
                .andExpect(jsonPath("$.courseTitle").value(JAVA))
                .andExpect(jsonPath("$.finalGrade").value(60.0))
                .andExpect(jsonPath("$.issuedAt").exists());
        mockMvc.perform(get("/api/v1/certificates/verify/NOTREAL1")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CERTIFICATE_NOT_FOUND"));

        // Ahmed passed the prerequisite now, Sara did not.
        int springCohort = openCohort(SPRING, 5);
        enroll(springCohort, AHMED).andExpect(status().isCreated());
        enroll(springCohort, SARA).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void leaderboardSortsByGradeThenName() throws Exception {
        int homework = newAssignment();
        for (String student : List.of(SARA, AHMED, OMAR)) {
            enroll(cohort, student).andExpect(status().isCreated());
        }
        submitAndGrade(homework, SARA, "80");
        submitAndGrade(homework, AHMED, "80");
        submitAndGrade(homework, OMAR, "95");
        changeStatus(cohort, "IN_PROGRESS").andExpect(status().isOk());
        leaderboard(AHMED).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        close(ADMIN).andExpect(status().isOk());

        for (String allowed : List.of(AHMED, MONA)) {
            leaderboard(allowed).andExpect(status().isOk()).andExpect(
                    jsonPath("$[*].studentName", contains("Omar Tarek", "Ahmed Ali", "Sara Hassan")));
        }
        for (String stranger : List.of(NOUR, KARIM)) {
            leaderboard(stranger).andExpect(status().isForbidden());
        }
    }

    @Test
    void closingNeedsAssignmentsAndGrades() throws Exception {
        int enrollment = idOf(enroll(cohort, AHMED));
        expectConflict(close(ADMIN), "COHORT_NOT_IN_PROGRESS");
        changeStatus(cohort, "IN_PROGRESS").andExpect(status().isOk());
        expectConflict(close(ADMIN), "NO_ASSIGNMENTS");

        submit(newAssignment(), AHMED).andExpect(status().isCreated());
        expectConflict(close(ADMIN), "UNGRADED_SUBMISSIONS");

        // The work of a withdrawn student does not block the closing.
        send(delete("/api/v1/enrollments/{id}", enrollment), AHMED).andExpect(status().isNoContent());
        close(ADMIN).andExpect(status().isOk())
                .andExpect(jsonPath("$.passed").value(0)).andExpect(jsonPath("$.failed").value(0));
    }

    private int newAssignment() throws Exception {
        return idOf(postAssignment(cohort, FUTURE, "REJECT_LATE", "null", MONA).andExpect(status().isCreated()));
    }

    private void submitAndGrade(int assignment, String student, String score) throws Exception {
        grade(idOf(submit(assignment, student)), score, MONA).andExpect(status().isOk());
    }

    private ResultActions close(String email) throws Exception {
        return send(post("/api/v1/admin/cohorts/{id}/close", cohort), email);
    }

    private ResultActions leaderboard(String email) throws Exception {
        return send(get("/api/v1/cohorts/{id}/leaderboard", cohort), email);
    }

    private Certificate certificateOf(int enrollment) {
        return certificateRepository.findAll().stream()
                .filter(certificate -> certificate.getEnrollment().getId() == enrollment)
                .findFirst()
                .orElseThrow();
    }
}
