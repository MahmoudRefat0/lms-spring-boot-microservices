package com.route.lms.config;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.entity.Tag;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.course.repository.TagRepository;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.Set;

/**
 * Loads sample data for local development. Never runs in the prod profile.
 */
@Component
@Profile("dev")
public class DevDataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final TagRepository tagRepository;
    private final CohortRepository cohortRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;
    private final String seedPassword;

    public DevDataSeeder(UserRepository userRepository,
                         CourseRepository courseRepository,
                         TagRepository tagRepository,
                         CohortRepository cohortRepository,
                         PasswordEncoder passwordEncoder,
                         TransactionTemplate transactionTemplate,
                         @Value("${app.seed.password}") String seedPassword) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.tagRepository = tagRepository;
        this.cohortRepository = cohortRepository;
        this.passwordEncoder = passwordEncoder;
        this.transactionTemplate = transactionTemplate;
        this.seedPassword = seedPassword;
    }

    @PostConstruct
    public void seed() {
        if (userRepository.count() > 0) {
            log.info("Seed data skipped: the database already has users");
            return;
        }
        // @Transactional does not work on @PostConstruct methods, so the transaction is started by hand.
        // If any insert fails, everything is rolled back.
        transactionTemplate.executeWithoutResult(status -> insertAll());
        log.info("Seed data loaded: {} users, {} courses, {} cohort",
                userRepository.count(), courseRepository.count(), cohortRepository.count());
    }

    private void insertAll() {
        createUser("Route Admin", "admin@route.dev", "01000000001", Role.ADMIN);
        User mona = createUser("Mona Adel", "mona@route.dev", "01100000001", Role.INSTRUCTOR);
        User karim = createUser("Karim Samy", "karim@route.dev", "01200000001", Role.INSTRUCTOR);

        createUser("Ahmed Ali", "ahmed@route.dev", "01500000001", Role.STUDENT);
        createUser("Sara Hassan", "sara@route.dev", "01500000002", Role.STUDENT);
        createUser("Omar Tarek", "omar@route.dev", "01500000003", Role.STUDENT);
        createUser("Nour Ibrahim", "nour@route.dev", "01500000004", Role.STUDENT);
        createUser("Youssef Magdy", "youssef@route.dev", "01500000005", Role.STUDENT);

        Tag java = createTag("java");
        Tag spring = createTag("spring");
        Tag database = createTag("database");
        Tag docker = createTag("docker");

        Course javaCourse = newCourse("Java Fundamentals",
                "Learn the Java language from the first class to collections.",
                CourseLevel.BEGINNER, CourseStatus.PUBLISHED, mona, Set.of(java));
        addLesson(javaCourse, 1, "Classes and Objects", 45,
                "A class is a blueprint. An object is an instance created from it with the new keyword.");
        addLesson(javaCourse, 2, "Inheritance and Interfaces", 60,
                "A class can extend one class and implement many interfaces. An interface defines a contract.");
        addLesson(javaCourse, 3, "Collections", 50,
                "A List keeps order and allows duplicates. A Set has no duplicates. A Map stores key-value pairs.");
        courseRepository.save(javaCourse);

        Course springCourse = newCourse("Spring Boot Essentials",
                "Build and secure REST APIs with Spring Boot.",
                CourseLevel.INTERMEDIATE, CourseStatus.PUBLISHED, mona, Set.of(java, spring, database));
        springCourse.setPrerequisite(javaCourse);
        addLesson(springCourse, 1, "Dependency Injection", 40,
                "Spring creates the beans and passes each bean the dependencies it needs, usually in the constructor.");
        addLesson(springCourse, 2, "REST Controllers", 55,
                "@RestController handles HTTP requests and returns the result as JSON.");
        addLesson(springCourse, 3, "Spring Data JPA", 65,
                "A repository interface gives you CRUD methods without writing SQL.");
        courseRepository.save(springCourse);

        Course dockerCourse = newCourse("Docker for Developers",
                "Package and run applications in containers.",
                CourseLevel.BEGINNER, CourseStatus.DRAFT, karim, Set.of(docker));
        addLesson(dockerCourse, 1, "Images and Containers", 35,
                "An image is a read-only template. A container is a running instance of an image.");
        addLesson(dockerCourse, 2, "Volumes", 30,
                "A volume keeps data outside the container, so the data survives when the container is removed.");
        addLesson(dockerCourse, 3, "Docker Compose", 45,
                "Compose starts several containers from one YAML file.");
        courseRepository.save(dockerCourse);

        Cohort cohort = new Cohort();
        cohort.setCourse(javaCourse);
        cohort.setName("Java Fundamentals - Next Run");
        cohort.setStartDate(LocalDate.now().plusDays(14));
        cohort.setEndDate(LocalDate.now().plusDays(74));
        cohort.setCapacity(20);
        cohortRepository.save(cohort);
    }

    private User createUser(String fullName, String email, String phone, Role role) {
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone(phone);
        user.setRole(role);
        user.setPassword(passwordEncoder.encode(seedPassword));
        return userRepository.save(user);
    }

    private Tag createTag(String name) {
        Tag tag = new Tag();
        tag.setName(name);
        return tagRepository.save(tag);
    }

    private Course newCourse(String title, String description, CourseLevel level, CourseStatus status,
                             User instructor, Set<Tag> tags) {
        Course course = new Course();
        course.setTitle(title);
        course.setDescription(description);
        course.setLevel(level);
        course.setStatus(status);
        course.setInstructor(instructor);
        course.getTags().addAll(tags);
        return course;
    }

    // Lessons are saved together with their course because of CascadeType.ALL.
    private void addLesson(Course course, int orderIndex, String title, int minutes, String content) {
        Lesson lesson = new Lesson();
        lesson.setCourse(course);
        lesson.setOrderIndex(orderIndex);
        lesson.setTitle(title);
        lesson.setDurationMinutes(minutes);
        lesson.setContent(content);
        course.getLessons().add(lesson);
    }
}
