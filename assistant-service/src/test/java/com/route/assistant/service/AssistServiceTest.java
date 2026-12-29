package com.route.assistant.service;

import com.route.assistant.dto.FeedbackDraft;
import com.route.assistant.dto.LessonQuestion;
import com.route.assistant.error.AiProviderException;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AssistServiceTest {

    private Prompt sent;

    @Test
    void answersFromTheLessonOnly() {
        AssistService service = serviceAnswering("A class is a blueprint.");

        String answer = service.assist(new LessonQuestion("Classes", "class Dog { }", "What is a class?"));

        assertThat(answer).isEqualTo("A class is a blueprint.");
        assertThat(sent.getSystemMessage().getText()).isEqualTo(AssistService.LESSON_RULES);
        // The braces of Java code must reach the model unchanged.
        assertThat(sent.getUserMessage().getText()).contains("class Dog { }", "What is a class?");
    }

    @Test
    void draftsFeedbackWithoutScore() {
        AssistService service = serviceAnswering("""
                {"strengths": ["Clear names"], "problems": ["No tests"], "suggestion": "Add one unit test"}""");

        String draft = service.assist(new FeedbackDraft("Write a class", 100, "class Dog { }"));

        assertThat(draft).isEqualTo("""
                Strengths:
                - Clear names

                Problems:
                - No tests

                Suggestion:
                Add one unit test""");
        assertThat(sent.getSystemMessage().getText()).contains("Never give a score");
        assertThat(sent.getUserMessage().getText()).contains("Write a class", "class Dog { }");
    }

    @Test
    void reportsUnusableAnswers() {
        FeedbackDraft request = new FeedbackDraft("Write a class", 100, "class Dog { }");

        assertThatThrownBy(() -> serviceAnswering("Sorry, I cannot help").assist(request))
                .isInstanceOf(AiProviderException.class);
        assertThatThrownBy(() -> serviceAnswering(" ").assist(new LessonQuestion("Classes", "Text", "Why?")))
                .isInstanceOf(AiProviderException.class);
    }

    // A fake model: it remembers the prompt and always gives the same answer.
    private AssistService serviceAnswering(String answer) {
        ChatModel model = prompt -> {
            sent = prompt;
            return new ChatResponse(List.of(new Generation(new AssistantMessage(answer))));
        };
        return new AssistService(ChatClient.builder(model));
    }
}
