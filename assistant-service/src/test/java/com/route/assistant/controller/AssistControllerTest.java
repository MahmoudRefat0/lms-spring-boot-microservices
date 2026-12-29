package com.route.assistant.controller;

import com.route.assistant.dto.FeedbackDraft;
import com.route.assistant.dto.LessonQuestion;
import com.route.assistant.error.AiProviderException;
import com.route.assistant.security.InternalKeyFilter;
import com.route.assistant.service.AssistService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AssistController.class)
class AssistControllerTest {

    private static final String KEY = "test-only-internal-key";

    private static final String QUESTION = """
            {"kind": "LESSON_QUESTION", "lessonTitle": "Classes", "lessonContent": "Text", "question": "Why?"}""";

    private static final String FEEDBACK = """
            {"kind": "FEEDBACK_DRAFT", "assignmentDescription": "Write a class", "maxScore": 100,
             "submission": "class Dog { }"}""";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssistService assistService;

    @Test
    void kindSelectsTheRecord() throws Exception {
        when(assistService.assist(new LessonQuestion("Classes", "Text", "Why?"))).thenReturn("Because");
        when(assistService.assist(new FeedbackDraft("Write a class", 100, "class Dog { }"))).thenReturn("Draft");

        send(QUESTION, KEY).andExpect(status().isOk()).andExpect(jsonPath("$.text").value("Because"));
        send(FEEDBACK, KEY).andExpect(status().isOk()).andExpect(jsonPath("$.text").value("Draft"));
    }

    @Test
    void rejectsMissingOrWrongKey() throws Exception {
        send(QUESTION, null).andExpect(status().isUnauthorized());
        send(QUESTION, "wrong").andExpect(status().isUnauthorized());
        verifyNoInteractions(assistService);
    }

    @Test
    void rejectsInvalidBodies() throws Exception {
        send(QUESTION.replace("Why?", " "), KEY).andExpect(status().isBadRequest());
        send(QUESTION.replace("LESSON_QUESTION", "OTHER"), KEY).andExpect(status().isBadRequest());
        verifyNoInteractions(assistService);
    }

    @Test
    void providerFailureIsBadGateway() throws Exception {
        when(assistService.assist(any())).thenThrow(new AiProviderException(new RuntimeException("secret detail")));

        send(QUESTION, KEY).andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("The AI provider did not give a usable answer"));
    }

    private ResultActions send(String json, String key) throws Exception {
        var request = post("/internal/assist").contentType(MediaType.APPLICATION_JSON).content(json);
        if (key != null) {
            request.header(InternalKeyFilter.HEADER, key);
        }
        return mockMvc.perform(request);
    }
}
