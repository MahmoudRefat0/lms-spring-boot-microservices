package com.route.lms.course.service;

import com.route.lms.common.dto.PageResponse;
import com.route.lms.common.error.ApiException;
import com.route.lms.config.CacheConfig;
import com.route.lms.course.dto.CourseDetailsResponse;
import com.route.lms.course.dto.CourseRequest;
import com.route.lms.course.dto.CourseResponse;
import com.route.lms.course.dto.CourseSearchRequest;
import com.route.lms.course.dto.CourseSummary;
import com.route.lms.course.dto.LessonRequest;
import com.route.lms.course.dto.LessonResponse;
import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.entity.Tag;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.course.repository.CourseSpecifications;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.course.repository.TagRepository;
import com.route.lms.security.UserPrincipal;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseRepository courseRepository;
    private final LessonRepository lessonRepository;
    private final TagRepository tagRepository;
    private final UserRepository userRepository;
    private final CourseDetailsReader courseDetailsReader;

    @Transactional
    public CourseResponse create(CourseRequest request, UserPrincipal user) {
        if (courseRepository.existsByTitle(request.title())) {
            throw titleExists();
        }
        Course course = new Course();
        course.setInstructor(userRepository.getReferenceById(user.getId()));
        apply(request, course);
        return CourseResponse.from(courseRepository.save(course));
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES, key = "#id")
    public CourseResponse update(Long id, CourseRequest request, UserPrincipal user) {
        Course course = findEditable(id, user);
        if (courseRepository.existsByTitleAndIdNot(request.title(), id)) {
            throw titleExists();
        }
        apply(request, course);
        return CourseResponse.from(course);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES, key = "#courseId")
    public LessonResponse addLesson(Long courseId, LessonRequest request, UserPrincipal user) {
        Course course = findEditable(courseId, user);
        if (lessonRepository.existsByCourseIdAndOrderIndex(courseId, request.orderIndex())) {
            throw new ApiException(HttpStatus.CONFLICT, "LESSON_ORDER_EXISTS",
                    "The course already has a lesson with this orderIndex");
        }
        Lesson lesson = new Lesson();
        lesson.setCourse(course);
        lesson.setTitle(request.title());
        lesson.setContent(request.content());
        lesson.setOrderIndex(request.orderIndex());
        lesson.setDurationMinutes(request.durationMinutes());
        return LessonResponse.from(lessonRepository.save(lesson));
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES, key = "#id")
    public CourseResponse publish(Long id, UserPrincipal user) {
        Course course = findOwned(id, user);
        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new ApiException(HttpStatus.CONFLICT, "COURSE_NOT_DRAFT", "Only a draft course can be published");
        }
        if (!lessonRepository.existsByCourseId(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "COURSE_HAS_NO_LESSONS",
                    "Add at least one lesson before publishing");
        }
        course.setStatus(CourseStatus.PUBLISHED);
        return CourseResponse.from(course);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES, key = "#id")
    public CourseResponse archive(Long id, UserPrincipal user) {
        Course course = findOwned(id, user);
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new ApiException(HttpStatus.CONFLICT, "COURSE_NOT_PUBLISHED",
                    "Only a published course can be archived");
        }
        course.setStatus(CourseStatus.ARCHIVED);
        return CourseResponse.from(course);
    }

    @Transactional(readOnly = true)
    public PageResponse<CourseSummary> search(CourseSearchRequest request) {
        Specification<Course> where = CourseSpecifications.isPublished();
        if (StringUtils.hasText(request.q())) {
            where = where.and(CourseSpecifications.titleContains(request.q().trim()));
        }
        if (request.level() != null) {
            where = where.and(CourseSpecifications.hasLevel(request.level()));
        }
        if (StringUtils.hasText(request.tag())) {
            where = where.and(CourseSpecifications.hasTag(request.tag().trim()));
        }
        PageRequest page = PageRequest.of(request.page(), request.size(), sortOf(request.sort()));
        return PageResponse.from(courseRepository.findAll(where, page), CourseSummary::from);
    }

    // The access check runs on every call, also when the course comes from the cache.
    public CourseDetailsResponse getDetails(Long id, UserPrincipal user) {
        CourseDetailsResponse course = courseDetailsReader.read(id);
        // A draft is visible only to its instructor and to admins. For anyone else it does not exist.
        boolean canSeeDraft = user.isAdmin() || course.instructorId().equals(user.getId());
        if (course.status() == CourseStatus.DRAFT && !canSeeDraft) {
            throw courseNotFound();
        }
        return course;
    }

    private Sort sortOf(String sort) {
        // The id makes the order stable when two courses have the same value.
        return "title".equals(sort) ? Sort.by("title", "id") : Sort.by("createdAt", "id").descending();
    }

    private void apply(CourseRequest request, Course course) {
        course.setTitle(request.title());
        course.setDescription(request.description());
        course.setLevel(request.level());
        course.setPrerequisite(findPrerequisite(request.prerequisiteId(), course));
        Set<Tag> tags = findOrCreateTags(request.tags());
        course.getTags().retainAll(tags);
        course.getTags().addAll(tags);
    }

    private Set<Tag> findOrCreateTags(Set<String> names) {
        Set<String> cleanNames = names.stream()
                .map(name -> name.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        Set<Tag> tags = new HashSet<>();
        for (String name : cleanNames) {
            tags.add(tagRepository.findByName(name).orElseGet(() -> createTag(name)));
        }
        return tags;
    }

    private Tag createTag(String name) {
        Tag tag = new Tag();
        tag.setName(name);
        return tagRepository.save(tag);
    }

    private Course findPrerequisite(Long prerequisiteId, Course course) {
        if (prerequisiteId == null) {
            return null;
        }
        Course prerequisite = findCourse(prerequisiteId);
        // Walk up the chain, so that a course never requires itself, directly or through other courses.
        for (Course next = prerequisite; next != null; next = next.getPrerequisite()) {
            if (next.getId().equals(course.getId())) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_PREREQUISITE",
                        "A course cannot require itself");
            }
        }
        return prerequisite;
    }

    private Course findEditable(Long id, UserPrincipal user) {
        Course course = findOwned(id, user);
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new ApiException(HttpStatus.CONFLICT, "COURSE_ARCHIVED", "An archived course cannot be changed");
        }
        return course;
    }

    // Ownership check: the role alone is not enough.
    private Course findOwned(Long id, UserPrincipal user) {
        Course course = findCourse(id);
        if (!user.isAdmin() && !course.getInstructor().getId().equals(user.getId())) {
            throw new AccessDeniedException("Not the instructor of this course");
        }
        return course;
    }

    private Course findCourse(Long id) {
        return courseRepository.findById(id).orElseThrow(this::courseNotFound);
    }

    private ApiException courseNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Course not found");
    }

    private ApiException titleExists() {
        return new ApiException(HttpStatus.CONFLICT, "COURSE_TITLE_EXISTS", "A course with this title already exists");
    }
}
