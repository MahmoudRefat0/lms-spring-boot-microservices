package com.route.lms;

import com.jayway.jsonpath.JsonPath;
import com.route.lms.assistant.client.AssistantClient;
import com.route.lms.certificate.repository.CertificateRepository;
import com.route.lms.support.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * One student from the registration to a verified certificate, with real logins and JWT tokens.
 * Only the call to assistant-service is mocked.
 */
class FullJourneyTest extends ApiTest {

    private static final String STUDENT = "journey.student@example.com";
    private static final String STUDENT_PASSWORD = "journey123";

    @Value("${app.seed.password}")
    private String seedPassword;

    @Autowired
    private CertificateRepository certificateRepository;

    @MockitoBean
    private AssistantClient assistantClient;

    @Test
    void fromRegistrationToVerifiedCertificate() throws Exception {
        when(assistantClient.askAboutLesson(any(), any(), eq("Why?"))).thenReturn("Because");
        when(assistantClient.draftFeedback(any(), anyInt(), any())).thenReturn("Draft");

        // Register and log in
        call(post("/api/v1/auth/register"), null, """
                {"fullName": "Journey Student", "email": "%s", "password": "%s", "phone": "01012345678"}"""
                .formatted(STUDENT, STUDENT_PASSWORD)).andExpect(status().isCreated());
        String student = login(STUDENT, STUDENT_PASSWORD);
        String instructor = login(MONA, seedPassword);
        String admin = login(ADMIN, seedPassword);

        // The admin opens a cohort and the student enrolls
        int cohort = idOf(call(post("/api/v1/admin/cohorts"), admin, """
                {"courseId": %d, "name": "Journey", "startDate": "2027-02-01", "endDate": "2027-03-01",
                 "capacity": 1}""".formatted(courseId(JAVA))).andExpect(status().isCreated()));
        int enrollment = idOf(call(post("/api/v1/cohorts/{id}/enrollments", cohort), student, null)
                .andExpect(status().isCreated()));
        call(patch("/api/v1/admin/cohorts/{id}/status", cohort), admin, """
                {"status": "IN_PROGRESS"}""").andExpect(status().isOk());

        // The student asks about the first lesson and completes all of them
        List<Integer> lessons = JsonPath.read(
                call(get("/api/v1/courses/{id}", courseId(JAVA)), student, null).andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString(), "$.lessons[*].id");
        call(post("/api/v1/lessons/{id}/ask", lessons.get(0)), student, """
                {"question": "Why?"}""").andExpect(status().isOk()).andExpect(jsonPath("$.answer").value("Because"));
        for (Integer lesson : lessons) {
            call(post("/api/v1/enrollments/{id}/lessons/{lessonId}/complete", enrollment, lesson), student, null)
                    .andExpect(status().isOk());
        }
        call(get("/api/v1/enrollments/me"), student, null).andExpect(jsonPath("$[0].progressPercent").value(100));

        // The student submits, the instructor gets an AI draft and grades by hand
        int assignment = idOf(call(post("/api/v1/cohorts/{id}/assignments", cohort), instructor, """
                {"title": "Homework", "description": "Write a class", "maxScore": 50, "dueAt": "%s",
                 "latePolicy": "REJECT_LATE"}""".formatted(FUTURE)).andExpect(status().isCreated()));
        int submission = idOf(call(post("/api/v1/assignments/{id}/submissions", assignment), student, """
                {"content": "class Dog { }"}""").andExpect(status().isCreated()));
        call(post("/api/v1/assignments/{id}/ai-feedback", assignment), instructor, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.succeeded").value(1));
        call(put("/api/v1/submissions/{id}/grade", submission), instructor, """
                {"score": 45, "feedback": "Well done"}""").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("GRADED"));

        // The admin closes the cohort: 45 of 50 is 90 percent
        call(post("/api/v1/admin/cohorts/{id}/close", cohort), admin, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.passed").value(1));

        // Anyone can verify the certificate without a login
        String code = certificateRepository.findAll().stream()
                .filter(certificate -> certificate.getEnrollment().getId() == enrollment)
                .findFirst()
                .orElseThrow()
                .getVerificationCode();
        call(get("/api/v1/certificates/verify/{code}", code), null, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Journey Student"))
                .andExpect(jsonPath("$.courseTitle").value(JAVA))
                .andExpect(jsonPath("$.finalGrade").value(90.0));
    }

    private String login(String email, String password) throws Exception {
        String response = call(post("/api/v1/auth/login"), null, """
                {"email": "%s", "password": "%s"}""".formatted(email, password))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.accessToken");
    }

    private ResultActions call(MockHttpServletRequestBuilder request, String token, String json) throws Exception {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }
}
