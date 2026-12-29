package com.route.assistant.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * A request to the assistant. The "kind" field of the JSON body selects the record.
 * The interface is sealed: no other kind can exist, so the compiler checks that every kind is handled.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "kind")
@JsonSubTypes({
        @JsonSubTypes.Type(value = LessonQuestion.class, name = "LESSON_QUESTION"),
        @JsonSubTypes.Type(value = FeedbackDraft.class, name = "FEEDBACK_DRAFT")
})
public sealed interface AssistRequest permits LessonQuestion, FeedbackDraft {
}
