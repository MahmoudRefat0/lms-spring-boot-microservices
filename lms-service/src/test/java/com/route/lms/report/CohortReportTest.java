package com.route.lms.report;

import com.route.lms.support.ApiTest;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CohortReportTest extends ApiTest {

    private static final String ROW = "$[?(@.cohortName == 'Test cohort')]";

    @Autowired
    private EntityManager entityManager;

    @Test
    void countsStudentsAndAveragesGrades() throws Exception {
        int cohort = openCohort(JAVA, 5);
        enroll(cohort, AHMED).andExpect(status().isCreated());
        enroll(cohort, SARA).andExpect(status().isCreated());
        int withdrawn = idOf(enroll(cohort, "omar@route.dev"));
        send(delete("/api/v1/enrollments/{id}", withdrawn), "omar@route.dev").andExpect(status().isNoContent());
        int homework = idOf(postAssignment(cohort, FUTURE, "REJECT_LATE", "null", MONA));
        grade(idOf(submit(homework, AHMED)), "90", MONA).andExpect(status().isOk());
        grade(idOf(submit(homework, SARA)), "45", MONA).andExpect(status().isOk());
        changeStatus(cohort, "IN_PROGRESS").andExpect(status().isOk());
        send(post("/api/v1/admin/cohorts/{id}/close", cohort), ADMIN).andExpect(status().isOk());

        report("2", ADMIN).andExpect(status().isOk())
                .andExpect(jsonPath(ROW + ".courseTitle", contains(JAVA)))
                .andExpect(jsonPath(ROW + ".enrolledCount", contains(2)))
                .andExpect(jsonPath(ROW + ".passedCount", contains(1)))
                .andExpect(jsonPath(ROW + ".averageFinalGrade", contains(67.5)));
        report("3", ADMIN).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].cohortName", not(hasItem("Test cohort"))));
    }

    @Test
    void cohortWithoutStudentsAppearsOnlyWithoutAMinimum() throws Exception {
        openCohort(JAVA, 5);

        report("0", ADMIN).andExpect(jsonPath(ROW, hasSize(1)));
        report("1", ADMIN).andExpect(jsonPath(ROW, hasSize(0)));
    }

    @Test
    void onlyAdminsAndOnlyNumbers() throws Exception {
        report("0", MONA).andExpect(status().isForbidden());
        report("0 OR 1=1", ADMIN).andExpect(status().isBadRequest());
    }

    private ResultActions report(String minEnrollments, String email) throws Exception {
        // JDBC does not see changes that JPA still keeps in memory.
        entityManager.flush();
        return send(get("/api/v1/admin/reports/cohorts").param("minEnrollments", minEnrollments), email);
    }
}
