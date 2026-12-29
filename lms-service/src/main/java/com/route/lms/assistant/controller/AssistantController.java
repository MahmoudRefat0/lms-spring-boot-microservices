package com.route.lms.assistant.controller;

import com.route.lms.assistant.dto.FeedbackDraftSummary;
import com.route.lms.assistant.dto.LessonAnswerResponse;
import com.route.lms.assistant.dto.LessonQuestionRequest;
import com.route.lms.assistant.service.FeedbackDraftService;
import com.route.lms.assistant.service.LessonQuestionService;
import com.route.lms.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AssistantController {

    private final LessonQuestionService lessonQuestionService;
    private final FeedbackDraftService feedbackDraftService;

    @PostMapping("/lessons/{id}/ask")
    @PreAuthorize("hasRole('STUDENT')")
    public LessonAnswerResponse ask(@PathVariable Long id,
                                    @Valid @RequestBody LessonQuestionRequest request,
                                    @AuthenticationPrincipal UserPrincipal user) {
        return lessonQuestionService.ask(id, request.question(), user.getId());
    }

    @PostMapping("/assignments/{id}/ai-feedback")
    @PreAuthorize("hasAnyRole('INSTRUCTOR', 'ADMIN')")
    public FeedbackDraftSummary draftFeedback(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal user) {
        return feedbackDraftService.generate(id, user);
    }
}
