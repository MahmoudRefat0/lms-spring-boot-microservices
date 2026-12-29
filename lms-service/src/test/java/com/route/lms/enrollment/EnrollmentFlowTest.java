package com.route.lms.enrollment;

import com.route.lms.support.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EnrollmentFlowTest extends ApiTest {

    private static final String DRAFT = "Docker for Developers";

    @Test
    void withdrawFreesTheSeat() throws Exception {
        int cohort = openCohort(JAVA, 1);

        int enrollment = idOf(enroll(cohort, AHMED).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE")));
        expectConflict(enroll(cohort, AHMED), "ALREADY_ENROLLED");
        expectConflict(enroll(cohort, SARA), "COHORT_FULL");

        send(delete("/api/v1/enrollments/{id}", enrollment), SARA).andExpect(status().isForbidden());
        send(delete("/api/v1/enrollments/{id}", enrollment), AHMED).andExpect(status().isNoContent());
        expectConflict(send(delete("/api/v1/enrollments/{id}", enrollment), AHMED), "ENROLLMENT_NOT_ACTIVE");
        enroll(cohort, SARA).andExpect(status().isCreated());
    }

    @Test
    void prerequisiteIsRequired() throws Exception {
        enroll(openCohort(SPRING, 5), AHMED)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PREREQUISITE_NOT_MET"));
    }

    @Test
    void statusChangesFollowTheRules() throws Exception {
        int cohort = openCohort(JAVA, 5);

        expectConflict(changeStatus(cohort, "COMPLETED"), "INVALID_STATUS_CHANGE");
        changeStatus(cohort, "IN_PROGRESS").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        expectConflict(enroll(cohort, AHMED), "COHORT_NOT_OPEN");
        changeStatus(cohort, "CANCELLED").andExpect(status().isOk());
        expectConflict(changeStatus(cohort, "OPEN"), "INVALID_STATUS_CHANGE");
    }

    @Test
    void cohortNeedsPublishedCourseAndValidValues() throws Exception {
        expectConflict(postCohort(DRAFT, "2027-02-01", "2027-03-01", 5, ADMIN), "COURSE_NOT_PUBLISHED");
        postCohort(JAVA, "2027-03-01", "2027-03-01", 5, ADMIN)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_DATES"));
        postCohort(JAVA, "2027-02-01", "2027-03-01", 201, ADMIN)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.capacity").exists());
        postCohort(JAVA, "2027-02-01", "2027-03-01", 5, MONA).andExpect(status().isForbidden());
    }

    @Test
    void myEnrollmentsAndRoster() throws Exception {
        int cohort = openCohort(JAVA, 5);
        enroll(cohort, SARA).andExpect(status().isCreated());
        enroll(cohort, AHMED).andExpect(status().isCreated());

        send(get("/api/v1/enrollments/me"), AHMED).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].courseTitle").value(JAVA))
                .andExpect(jsonPath("$[*].cohortName", hasItem("Test cohort")))
                .andExpect(jsonPath("$[0].progressPercent").value(0));

        String roster = "/api/v1/admin/cohorts/{id}/enrollments";
        send(get(roster, cohort), MONA).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].fullName", contains("Ahmed Ali", "Sara Hassan")));
        send(get(roster + "?size=1&page=1", cohort), ADMIN).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].fullName", contains("Sara Hassan")))
                .andExpect(jsonPath("$.totalPages").value(2));
        send(get(roster, cohort), KARIM).andExpect(status().isForbidden());
        send(get(roster, cohort), AHMED).andExpect(status().isForbidden());
    }
}
