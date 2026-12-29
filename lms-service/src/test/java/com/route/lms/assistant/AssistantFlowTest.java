package com.route.lms.assistant;

import com.route.lms.assistant.client.AssistantClient;
import com.route.lms.common.error.ApiException;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.support.ApiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AssistantFlowTest extends ApiTest {

    private static final ApiException UNAVAILABLE =
            new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "ASSISTANT_UNAVAILABLE", "Not available");

    @Autowired
    private LessonRepository lessonRepository;

    @MockitoBean
    private AssistantClient assistantClient;

    private int cohort;
    private Lesson lesson;

    @BeforeEach
    void openJavaCohort() throws Exception {
        cohort = openCohort(JAVA, 5);
        Long course = courseId(JAVA);
        lesson = lessonRepository.findAll().stream()
                .filter(candidate -> candidate.getCourse().getId().equals(course))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void enrolledStudentAsksAboutALesson() throws Exception {
        when(assistantClient.askAboutLesson(lesson.getTitle(), lesson.getContent(), "Why?")).thenReturn("Because");
        ask(AHMED, "Why?").andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("NOT_ENROLLED"));
        enroll(cohort, AHMED).andExpect(status().isCreated());

        ask(AHMED, "Why?").andExpect(status().isOk()).andExpect(jsonPath("$.answer").value("Because"));
        ask(AHMED, " ").andExpect(status().isBadRequest());
        ask(MONA, "Why?").andExpect(status().isForbidden());

        when(assistantClient.askAboutLesson(any(), any(), eq("Down?"))).thenThrow(UNAVAILABLE);
        ask(AHMED, "Down?").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("ASSISTANT_UNAVAILABLE"));
        // The rest of the LMS keeps working.
        send(get("/api/v1/enrollments/me"), AHMED).andExpect(status().isOk());
    }

    @Test
    void theEleventhQuestionIsRefused() throws Exception {
        when(assistantClient.askAboutLesson(any(), any(), any())).thenReturn("Because");
        enroll(cohort, SARA).andExpect(status().isCreated());

        for (int i = 0; i < 10; i++) {
            ask(SARA, "Why?").andExpect(status().isOk());
        }
        ask(SARA, "Why?").andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("QUESTION_LIMIT_REACHED"));
    }

    @Test
    void instructorGetsDraftsForUngradedSubmissions() throws Exception {
        enroll(cohort, AHMED).andExpect(status().isCreated());
        enroll(cohort, SARA).andExpect(status().isCreated());
        int assignment = idOf(postAssignment(cohort, FUTURE, "REJECT_LATE", "null", MONA));
        int ahmeds = idOf(submit(assignment, AHMED));
        int saras = idOf(submit(assignment, SARA));

        when(assistantClient.draftFeedback(any(), anyInt(), any())).thenReturn("Draft").thenThrow(UNAVAILABLE);
        expectSummary(assignment, 2, 1, 1);

        doReturn("Draft").when(assistantClient).draftFeedback(any(), anyInt(), any());
        expectSummary(assignment, 2, 2, 0);
        view(ahmeds, MONA).andExpect(jsonPath("$.aiFeedbackDraft").value("Draft"))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
        view(ahmeds, AHMED).andExpect(jsonPath("$.aiFeedbackDraft").value(nullValue()));

        // A graded submission needs no draft.
        grade(saras, "90", MONA).andExpect(status().isOk());
        expectSummary(assignment, 1, 1, 0);

        draft(assignment, KARIM).andExpect(status().isForbidden());
        draft(assignment, ADMIN).andExpect(status().isForbidden());
        draft(assignment, AHMED).andExpect(status().isForbidden());
        draft(Integer.MAX_VALUE, MONA).andExpect(status().isNotFound());
    }

    private void expectSummary(int assignment, int total, int succeeded, int failed) throws Exception {
        draft(assignment, MONA).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(total))
                .andExpect(jsonPath("$.succeeded").value(succeeded))
                .andExpect(jsonPath("$.failed").value(failed));
    }

    private ResultActions ask(String email, String question) throws Exception {
        return send(post("/api/v1/lessons/{id}/ask", lesson.getId()), email, """
                {"question": "%s"}""".formatted(question));
    }

    private ResultActions draft(int assignment, String email) throws Exception {
        return send(post("/api/v1/assignments/{id}/ai-feedback", assignment), email);
    }

    private ResultActions view(int submission, String email) throws Exception {
        return send(get("/api/v1/submissions/{id}", submission), email);
    }
}
