package com.bsptp.server.bootstrap;

import com.bsptp.server.entity.AnswerEntity;
import com.bsptp.server.entity.ChapterEntity;
import com.bsptp.server.entity.CourseEnrollmentEntity;
import com.bsptp.server.entity.CourseEntity;
import com.bsptp.server.entity.Enums;
import com.bsptp.server.entity.ExamEntity;
import com.bsptp.server.entity.ExamQuestionEntity;
import com.bsptp.server.entity.QuestionEntity;
import com.bsptp.server.entity.TeacherEntity;
import com.bsptp.server.entity.UserEntity;
import com.bsptp.server.repository.AnswerRepository;
import com.bsptp.server.repository.ChapterRepository;
import com.bsptp.server.repository.CourseEnrollmentRepository;
import com.bsptp.server.repository.CourseRepository;
import com.bsptp.server.repository.ExamQuestionRepository;
import com.bsptp.server.repository.ExamRepository;
import com.bsptp.server.repository.QuestionRepository;
import com.bsptp.server.repository.TeacherRepository;
import com.bsptp.server.repository.UserRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DemoDataInitializer {

    @Bean
    CommandLineRunner initDemoData(
            UserRepository userRepository,
            TeacherRepository teacherRepository,
            CourseRepository courseRepository,
            ChapterRepository chapterRepository,
            CourseEnrollmentRepository enrollmentRepository,
            QuestionRepository questionRepository,
            AnswerRepository answerRepository,
            ExamRepository examRepository,
            ExamQuestionRepository examQuestionRepository,
            PasswordEncoder passwordEncoder
    ) {
        return args -> {
            UserEntity admin = ensureUser(userRepository, passwordEncoder, "admin", "Admin@123", Enums.UserRole.ADMIN,
                    "admin@bsptp.local", "平台管理员", "Provincial Health Commission", "System Admin", null,
                    null, "13800000000", Enums.UserStatus.APPROVED);
            UserEntity learner = ensureUser(userRepository, passwordEncoder, "zhangsan", "User@123", Enums.UserRole.USER,
                    "zhangsan@demo.com", "张三", "Liangshan Primary Health Center", "General Practitioner",
                    "Attending Doctor", "8 years", "13900000000", Enums.UserStatus.APPROVED);
            ensureUser(userRepository, passwordEncoder, "lisi", "User@123", Enums.UserRole.USER,
                    "lisi@demo.com", "李四", "Aba Community Clinic", "Public Health Worker",
                    null, null, null, Enums.UserStatus.PENDING);

            List<TeacherEntity> teachers = teacherRepository.findAll();
            TeacherEntity teacher1;
            TeacherEntity teacher2;
            if (teachers.size() >= 2) {
                teacher1 = teachers.get(0);
                teacher2 = teachers.get(1);
            } else {
                teacher1 = createTeacher(teacherRepository, "Prof. Li", "teacher1@demo.com");
                teacher2 = createTeacher(teacherRepository, "Teacher Wang", "teacher2@demo.com");
            }

            CourseEntity c1;
            CourseEntity c2;
            CourseEntity c3;
            if (courseRepository.count() == 0) {
                c1 = createCourse(courseRepository, teacher1, "Global Health Basics", "PUBLIC", "Public Health", 20L,
                        "Intro course for primary health workers.");
                c2 = createCourse(courseRepository, teacher2, "Child Health", "REQUIRED", "Pediatrics", 26L,
                        "Covers child care, vaccination, and prevention.");
                c3 = createCourse(courseRepository, teacher1, "Lab Testing", "PLAN", "Lab", 16L,
                        "Standard training for grassroots lab staff.");
            } else {
                List<CourseEntity> courses = courseRepository.findAll();
                c1 = courses.get(0);
                c2 = courses.size() > 1 ? courses.get(1) : courses.get(0);
                c3 = courses.size() > 2 ? courses.get(2) : courses.get(courses.size() - 1);
            }

            if (chapterRepository.count() == 0) {
                createChapter(chapterRepository, c1, 1, "Intro", 15L, "Course overview and goals.");
                createChapter(chapterRepository, c1, 2, "Core Topic", 45L, "Main knowledge points.");
                createChapter(chapterRepository, c2, 1, "Care Basics", 30L, "Child health baseline care.");
                createChapter(chapterRepository, c2, 2, "Vaccination", 35L, "Vaccination essentials.");
                createChapter(chapterRepository, c3, 1, "Sampling", 20L, "Sample handling basics.");
            }

            ensureEnrollment(enrollmentRepository, c1, learner, 100, true);
            ensureEnrollment(enrollmentRepository, c2, learner, 65, false);

            if (examRepository.count() == 0) {
                ExamEntity exam = new ExamEntity();
                exam.setCourse(c2);
                exam.setName("Child Health Exam");
                exam.setDescription("Fixed paper exam for the course.");
                exam.setDuration(30L);
                exam.setTotalScore(100);
                exam.setPassScore(60);
                examRepository.save(exam);

                QuestionEntity q1 = createQuestion(questionRepository, Enums.QuestionType.SINGLE,
                        "Which option belongs to primary prevention?",
                        "Vaccination|Treatment|Rehab|Complication control");
                QuestionEntity q2 = createQuestion(questionRepository, Enums.QuestionType.SINGLE,
                        "What is the key rule for emergency reporting?",
                        "Wait approval|Report later|Timely and accurate reporting|Internal only");
                QuestionEntity q3 = createQuestion(questionRepository, Enums.QuestionType.FILL_IN,
                        "Complete the loop: learning - exam - management - ?", "");

                createAnswer(answerRepository, q1, "Vaccination");
                createAnswer(answerRepository, q2, "Timely and accurate reporting");
                createAnswer(answerRepository, q3, "service");

                createExamQuestion(examQuestionRepository, exam, q1, 1, 40);
                createExamQuestion(examQuestionRepository, exam, q2, 2, 30);
                createExamQuestion(examQuestionRepository, exam, q3, 3, 30);
            }
        };
    }

    private UserEntity ensureUser(UserRepository repository, PasswordEncoder passwordEncoder, String username,
                                  String password, Enums.UserRole role, String email, String fullName,
                                  String institution, String position, String title, String experience,
                                  String phone, Enums.UserStatus status) {
        return repository.findByUsernameIgnoreCase(username)
                .orElseGet(() -> {
                    UserEntity user = new UserEntity();
                    user.setUsername(username);
                    user.setPassword(passwordEncoder.encode(password));
                    user.setRole(role);
                    user.setEmail(email);
                    user.setFullName(fullName);
                    user.setInstitution(institution);
                    user.setPosition(position);
                    user.setTitle(title);
                    user.setExperience(experience);
                    user.setPhone(phone);
                    user.setStatus(status);
                    return repository.save(user);
                });
    }

    private TeacherEntity createTeacher(TeacherRepository repository, String name, String email) {
        TeacherEntity teacher = new TeacherEntity();
        teacher.setName(name);
        teacher.setEmail(email);
        return repository.save(teacher);
    }

    private CourseEntity createCourse(CourseRepository repository, TeacherEntity teacher, String name, String type,
                                      String category, Long duration, String description) {
        CourseEntity course = new CourseEntity();
        course.setTeacher(teacher);
        course.setName(name);
        course.setType(type);
        course.setCategory(category);
        course.setDuration(duration);
        course.setDescription(description);
        return repository.save(course);
    }

    private void createChapter(ChapterRepository repository, CourseEntity course, int sortNum, String name, Long duration,
                               String description) {
        ChapterEntity chapter = new ChapterEntity();
        chapter.setCourse(course);
        chapter.setSortNum(sortNum);
        chapter.setName(name);
        chapter.setDuration(duration);
        chapter.setDescription(description);
        repository.save(chapter);
    }

    private void ensureEnrollment(CourseEnrollmentRepository repository, CourseEntity course, UserEntity user,
                                  int progress, boolean finished) {
        if (repository.findByCourseIdAndUserId(course.getId(), user.getId()).isPresent()) {
            return;
        }
        CourseEnrollmentEntity enrollment = new CourseEnrollmentEntity();
        enrollment.setCourse(course);
        enrollment.setUser(user);
        enrollment.setProgress(progress);
        enrollment.setFinished(finished);
        repository.save(enrollment);
    }

    private QuestionEntity createQuestion(QuestionRepository repository, Enums.QuestionType type, String content, String options) {
        QuestionEntity question = new QuestionEntity();
        question.setQuestionType(type);
        question.setContent(content);
        question.setOptionsJson(options);
        return repository.save(question);
    }

    private void createAnswer(AnswerRepository repository, QuestionEntity question, String answerText) {
        AnswerEntity answer = new AnswerEntity();
        answer.setQuestion(question);
        answer.setAnswer(answerText);
        repository.save(answer);
    }

    private void createExamQuestion(ExamQuestionRepository repository, ExamEntity exam, QuestionEntity question, int index, int score) {
        ExamQuestionEntity entity = new ExamQuestionEntity();
        entity.setExam(exam);
        entity.setQuestion(question);
        entity.setQuestionIndex(index);
        entity.setScore(score);
        repository.save(entity);
    }
}
