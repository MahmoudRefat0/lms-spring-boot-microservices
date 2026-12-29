package com.route.lms.assistant.service;

import com.route.lms.assistant.client.AssistantClient;
import com.route.lms.assistant.dto.LessonAnswerResponse;
import com.route.lms.common.error.ApiException;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LessonQuestionService {

    private final LessonRepository lessonRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final QuestionLimiter questionLimiter;
    private final AssistantClient assistantClient;

    // Not @Transactional on purpose: a database connection must not wait up to 20 seconds for the AI.
    public LessonAnswerResponse ask(Long lessonId, String question, Long studentId) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "LESSON_NOT_FOUND", "Lesson not found"));
        if (!enrollmentRepository.existsByStudentIdAndCohortCourseIdAndStatusNot(
                studentId, lesson.getCourse().getId(), EnrollmentStatus.WITHDRAWN)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ENROLLED",
                    "You need an enrollment in a cohort of this course");
        }
        questionLimiter.countQuestion(studentId);
        return new LessonAnswerResponse(
                assistantClient.askAboutLesson(lesson.getTitle(), lesson.getContent(), question));
    }
}
