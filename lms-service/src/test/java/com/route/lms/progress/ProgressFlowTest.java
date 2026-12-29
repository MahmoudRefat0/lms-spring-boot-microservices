package com.route.lms.progress;

import com.route.lms.course.entity.Lesson;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.progress.repository.LessonProgressRepository;
import com.route.lms.support.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProgressFlowTest extends ApiTest {

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private LessonProgressRepository progressRepository;

    @Test
    void completingLessonsMovesTheProgress() throws Exception {
        List<Long> lessons = lessonIds(JAVA);
        int cohort = openCohort(JAVA, 5);
        int enrollment = idOf(enroll(cohort, AHMED));

        expectConflict(complete(enrollment, lessons.get(0), AHMED), "COHORT_NOT_IN_PROGRESS");
        changeStatus(cohort, "IN_PROGRESS").andExpect(status().isOk());

        int first = idOf(complete(enrollment, lessons.get(0), AHMED).andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercent").value(33)));
        // The second call returns the same record and adds nothing.
        int second = idOf(complete(enrollment, lessons.get(0), AHMED).andExpect(status().isOk())
                .andExpect(jsonPath("$.progressPercent").value(33)));
        assertThat(second).isEqualTo(first);
        assertThat(progressRepository.countByEnrollmentId((long) enrollment)).isEqualTo(1);

        complete(enrollment, lessons.get(1), AHMED).andExpect(jsonPath("$.progressPercent").value(67));
        complete(enrollment, lessons.get(2), AHMED).andExpect(jsonPath("$.progressPercent").value(100));
        send(get("/api/v1/enrollments/me"), AHMED).andExpect(jsonPath("$[0].progressPercent").value(100));
    }

    @Test
    void rejectsOtherStudentsOtherCoursesAndWithdrawnEnrollments() throws Exception {
        Long javaLesson = lessonIds(JAVA).get(0);
        int cohort = openCohort(JAVA, 5);
        int enrollment = idOf(enroll(cohort, AHMED));
        changeStatus(cohort, "IN_PROGRESS").andExpect(status().isOk());

        complete(enrollment, javaLesson, SARA).andExpect(status().isForbidden());
        complete(enrollment, lessonIds(SPRING).get(0), AHMED)
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("LESSON_NOT_FOUND"));

        send(delete("/api/v1/enrollments/{id}", enrollment), AHMED).andExpect(status().isNoContent());
        expectConflict(complete(enrollment, javaLesson, AHMED), "ENROLLMENT_NOT_ACTIVE");
    }

    private ResultActions complete(int enrollment, Long lesson, String email) throws Exception {
        return send(post("/api/v1/enrollments/{id}/lessons/{lessonId}/complete", enrollment, lesson), email);
    }

    private List<Long> lessonIds(String course) {
        Long courseId = courseId(course);
        return lessonRepository.findAll().stream()
                .filter(lesson -> lesson.getCourse().getId().equals(courseId))
                .map(Lesson::getId)
                .sorted()
                .toList();
    }
}
