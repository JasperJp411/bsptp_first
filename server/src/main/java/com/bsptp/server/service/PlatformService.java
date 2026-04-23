package com.bsptp.server.service;

import com.bsptp.server.entity.AnswerEntity;
import com.bsptp.server.entity.AttachmentEntity;
import com.bsptp.server.entity.ChapterEntity;
import com.bsptp.server.entity.CommentEntity;
import com.bsptp.server.entity.CourseEnrollmentEntity;
import com.bsptp.server.entity.CourseEntity;
import com.bsptp.server.entity.Enums;
import com.bsptp.server.entity.ExamAttemptEntity;
import com.bsptp.server.entity.ExamEntity;
import com.bsptp.server.entity.ExamQuestionEntity;
import com.bsptp.server.entity.ExamUserAnswerEntity;
import com.bsptp.server.entity.FileEntity;
import com.bsptp.server.entity.NoteEntity;
import com.bsptp.server.entity.QuestionEntity;
import com.bsptp.server.entity.TeacherEntity;
import com.bsptp.server.entity.UserEntity;
import com.bsptp.server.model.ApiModels;
import com.bsptp.server.repository.AnswerRepository;
import com.bsptp.server.repository.AttachmentRepository;
import com.bsptp.server.repository.ChapterRepository;
import com.bsptp.server.repository.CommentRepository;
import com.bsptp.server.repository.CourseEnrollmentRepository;
import com.bsptp.server.repository.CourseRepository;
import com.bsptp.server.repository.ExamAttemptRepository;
import com.bsptp.server.repository.ExamQuestionRepository;
import com.bsptp.server.repository.ExamRepository;
import com.bsptp.server.repository.ExamUserAnswerRepository;
import com.bsptp.server.repository.FileRepository;
import com.bsptp.server.repository.NoteRepository;
import com.bsptp.server.repository.QuestionRepository;
import com.bsptp.server.repository.TeacherRepository;
import com.bsptp.server.repository.UserRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
public class PlatformService {

    private final UserRepository userRepository;
    private final TeacherRepository teacherRepository;
    private final CourseRepository courseRepository;
    private final ChapterRepository chapterRepository;
    private final FileRepository fileRepository;
    private final AttachmentRepository attachmentRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final NoteRepository noteRepository;
    private final CommentRepository commentRepository;
    private final ExamRepository examRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final QuestionRepository questionRepository;
    private final AnswerRepository answerRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final ExamUserAnswerRepository examUserAnswerRepository;
    private final PasswordEncoder passwordEncoder;

    public PlatformService(
            UserRepository userRepository,
            TeacherRepository teacherRepository,
            CourseRepository courseRepository,
            ChapterRepository chapterRepository,
            FileRepository fileRepository,
            AttachmentRepository attachmentRepository,
            CourseEnrollmentRepository enrollmentRepository,
            NoteRepository noteRepository,
            CommentRepository commentRepository,
            ExamRepository examRepository,
            ExamQuestionRepository examQuestionRepository,
            QuestionRepository questionRepository,
            AnswerRepository answerRepository,
            ExamAttemptRepository examAttemptRepository,
            ExamUserAnswerRepository examUserAnswerRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.teacherRepository = teacherRepository;
        this.courseRepository = courseRepository;
        this.chapterRepository = chapterRepository;
        this.fileRepository = fileRepository;
        this.attachmentRepository = attachmentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.noteRepository = noteRepository;
        this.commentRepository = commentRepository;
        this.examRepository = examRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
        this.examAttemptRepository = examAttemptRepository;
        this.examUserAnswerRepository = examUserAnswerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public ApiModels.AuthResponse login(ApiModels.LoginRequest request) {
        UserEntity user = findByUsername(request.username());
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid username or password");
        }
        if (user.getStatus() != Enums.UserStatus.APPROVED) {
            throw new IllegalArgumentException("Account has not been approved");
        }
        return new ApiModels.AuthResponse("", toProfile(user));
    }

    public ApiModels.UserProfile register(ApiModels.RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new IllegalArgumentException("Email already exists");
        }
        UserEntity user = new UserEntity();
        user.setUsername(generateUsername(request.email()));
        user.setPassword(passwordEncoder.encode(
                request.password() == null || request.password().isBlank() ? "User@123" : request.password()));
        user.setRole(Enums.UserRole.USER);
        user.setEmail(request.email());
        user.setFullName(request.fullName());
        user.setInstitution(request.institution());
        user.setTitle(request.title());
        user.setExperience(request.experience());
        user.setPosition(request.positionType());
        user.setPhone(request.phone());
        user.setStatus(Enums.UserStatus.APPROVED);
        userRepository.save(user);
        return toProfile(user);
    }

    @Transactional(readOnly = true)
    public ApiModels.UserProfile getProfile(String username) {
        return toProfile(findByUsername(username));
    }

    @Transactional(readOnly = true)
    public ApiModels.HomeResponse getHome(String username) {
        List<ApiModels.CourseSummary> featuredCourses = listCourses(username, null, null);
        long pendingReviews = userRepository.findAll().stream()
                .filter(user -> user.getStatus() == Enums.UserStatus.PENDING)
                .count();
        return new ApiModels.HomeResponse(
                getStats(username, pendingReviews),
                featuredCourses,
                List.of(
                        "Supports registration, learning, exam, and admin review workflow.",
                        "Core flow now reads from the real database layer.",
                        "SMS, identity verification, and online consulting are still pending."
                )
        );
    }

    @Transactional(readOnly = true)
    public List<ApiModels.CourseSummary> listCourses(String username, String keyword, String type) {
        List<CourseEntity> courses;
        if (keyword != null && !keyword.isBlank() && type != null && !type.isBlank()) {
            courses = courseRepository.findByNameContainingIgnoreCaseAndTypeIgnoreCase(keyword, type);
        } else if (keyword != null && !keyword.isBlank()) {
            courses = courseRepository.findByNameContainingIgnoreCase(keyword);
        } else if (type != null && !type.isBlank()) {
            courses = courseRepository.findByTypeIgnoreCase(type);
        } else {
            courses = courseRepository.findAll();
        }
        return courses.stream()
                .sorted(Comparator.comparing(CourseEntity::getId))
                .map(course -> toSummary(course, username))
                .toList();
    }

    @Transactional(readOnly = true)
    public ApiModels.CourseDetail getCourseDetail(Long courseId, String username) {
        CourseEntity course = getCourse(courseId);
        List<ChapterEntity> chapters = chapterRepository.findByCourseOrderBySortNumAsc(course);
        UserEntity user = username == null ? null : findByUsername(username);
        Long userId = user == null ? null : user.getId();
        Optional<ExamEntity> exam = examRepository.findByCourseId(courseId);
        List<ApiModels.NoteItem> notes = userId == null
                ? List.of()
                : noteRepository.findByUserIdAndChapterCourseIdOrderByCreatedAtDesc(userId, courseId).stream()
                        .map(note -> new ApiModels.NoteItem(note.getId(), courseId, note.getContent(), note.getCreatedAt()))
                        .toList();
        List<ApiModels.CommentItem> comments = commentRepository.findByCourseIdOrderByCreatedAtDesc(courseId).stream()
                .map(comment -> new ApiModels.CommentItem(
                        comment.getId(),
                        Boolean.TRUE.equals(comment.getAnonymous()) ? "Anonymous" : comment.getUser().getFullName(),
                        comment.getRating(),
                        comment.getContent(),
                        comment.getAnonymous(),
                        comment.getCreatedAt()))
                .toList();
        List<ApiModels.CourseMaterialItem> materials = attachmentRepository.findByChapterCourseIdOrderByCreatedAtDesc(courseId).stream()
                .map(attachment -> new ApiModels.CourseMaterialItem(
                        attachment.getId(),
                        attachment.getChapter().getId(),
                        attachment.getChapter().getName(),
                        attachment.getFile().getName(),
                        attachment.getFile().getType(),
                        attachment.getFile().getSize(),
                        attachment.getFile().getUrl(),
                        attachment.getCreatedAt()))
                .toList();
        return new ApiModels.CourseDetail(
                course.getId(),
                course.getName(),
                course.getDescription(),
                course.getType(),
                course.getCategory(),
                Math.toIntExact(course.getDuration()),
                course.getTeacher().getName(),
                defaultCover(),
                progressOf(username, courseId),
                statusOf(username, courseId),
                isEnrolled(username, courseId),
                exam.map(ExamEntity::getId).orElse(null),
                examScoreOf(user, courseId),
                examPassedOf(user, courseId),
                examAttemptedOf(user, courseId),
                chapters.stream()
                        .map(chapter -> new ApiModels.ChapterItem(
                                chapter.getId(),
                                chapter.getName(),
                                chapter.getDescription(),
                                Math.toIntExact(chapter.getDuration()),
                                videoUrlFor(course, chapter)))
                        .toList(),
                materials,
                notes,
                comments
        );
    }

    public ApiModels.CourseDetail enrollCourse(Long courseId, String username) {
        UserEntity user = findByUsername(username);
        ensureEnrollment(getCourse(courseId), user);
        return getCourseDetail(courseId, username);
    }

    public ApiModels.CourseDetail updateProgress(Long courseId, String username, int progress) {
        UserEntity user = findByUsername(username);
        CourseEnrollmentEntity enrollment = enrollmentRepository.findByCourseIdAndUserId(courseId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Enrollment not found"));
        int normalized = Math.max(0, Math.min(progress, 100));
        enrollment.setProgress(Math.max(enrollment.getProgress(), normalized));
        enrollment.setFinished(enrollment.getProgress() >= 100);
        enrollmentRepository.save(enrollment);
        return getCourseDetail(courseId, username);
    }

    public List<ApiModels.NoteItem> addNote(Long courseId, String username, ApiModels.NoteRequest request) {
        UserEntity user = findByUsername(username);
        ChapterEntity firstChapter = chapterRepository.findByCourseId(courseId).stream()
                .min(Comparator.comparing(ChapterEntity::getSortNum))
                .orElseThrow(() -> new IllegalArgumentException("Chapter not found"));
        NoteEntity note = new NoteEntity();
        note.setUser(user);
        note.setChapter(firstChapter);
        note.setContent(request.content());
        noteRepository.save(note);
        return noteRepository.findByUserIdAndChapterCourseIdOrderByCreatedAtDesc(user.getId(), courseId).stream()
                .map(item -> new ApiModels.NoteItem(item.getId(), courseId, item.getContent(), item.getCreatedAt()))
                .toList();
    }

    public List<ApiModels.CommentItem> addComment(Long courseId, String username, ApiModels.CommentRequest request) {
        UserEntity user = findByUsername(username);
        CommentEntity comment = new CommentEntity();
        comment.setCourse(getCourse(courseId));
        comment.setUser(user);
        comment.setContent(request.content());
        comment.setRating(Math.max(1, request.rating()));
        comment.setAnonymous(request.anonymous());
        commentRepository.save(comment);
        return getCourseDetail(courseId, username).comments();
    }

    @Transactional(readOnly = true)
    public ApiModels.ExamDetail getExam(Long examId, String username) {
        ExamEntity exam = getExamEntity(examId);
        if (username != null) {
            UserEntity user = findByUsername(username);
            if (progressOf(username, exam.getCourse().getId()) < 100) {
                throw new IllegalArgumentException("Course progress must reach 100 percent before exam");
            }
            if (examPassedOf(user, exam.getCourse().getId())) {
                throw new IllegalArgumentException("Exam already passed, no need to retake");
            }
        }
        List<ExamQuestionEntity> questions = examQuestionRepository.findByExamIdOrderByQuestionIndexAsc(examId);
        return new ApiModels.ExamDetail(
                exam.getId(),
                exam.getCourse().getId(),
                exam.getName(),
                exam.getDescription(),
                Math.toIntExact(exam.getDuration()),
                exam.getTotalScore(),
                exam.getPassScore(),
                questions.stream()
                        .map(this::toExamQuestionItem)
                        .toList()
        );
    }

    public ApiModels.ExamSubmitResponse submitExam(Long examId, String username, ApiModels.ExamSubmitRequest request) {
        UserEntity user = findByUsername(username);
        ExamEntity exam = getExamEntity(examId);
        if (examPassedOf(user, exam.getCourse().getId())) {
            throw new IllegalArgumentException("Exam already passed, no need to retake");
        }
        List<ExamQuestionEntity> questions = examQuestionRepository.findByExamIdOrderByQuestionIndexAsc(examId);
        Map<Long, String> answerMap = request.answers().stream()
                .collect(Collectors.toMap(
                        ApiModels.UserAnswer::questionId,
                        item -> item.answer().trim().toLowerCase(Locale.ROOT),
                        (left, right) -> right,
                        LinkedHashMap::new));

        int totalScore = 0;
        ExamAttemptEntity attempt = new ExamAttemptEntity();
        attempt.setExam(exam);
        attempt.setUser(user);
        examAttemptRepository.save(attempt);

        for (ExamQuestionEntity question : questions) {
            String userAnswer = answerMap.getOrDefault(question.getId(), "");
            String standardAnswer = answerRepository.findByQuestionId(question.getQuestion().getId())
                    .map(AnswerEntity::getAnswer)
                    .orElse("")
                    .trim()
                    .toLowerCase(Locale.ROOT);
            int score = standardAnswer.equals(userAnswer) ? question.getScore() : 0;
            totalScore += score;

            ExamUserAnswerEntity answerEntity = new ExamUserAnswerEntity();
            answerEntity.setAttempt(attempt);
            answerEntity.setExamQuestion(question);
            answerEntity.setAnswer(userAnswer);
            answerEntity.setScore(score);
            examUserAnswerRepository.save(answerEntity);
        }

        boolean passed = totalScore >= exam.getPassScore();
        attempt.setScore(totalScore);
        attempt.setPass(passed);
        attempt.setEndTime(java.time.LocalDateTime.now());
        examAttemptRepository.save(attempt);

        final int finalTotalScore = totalScore;
        CourseEnrollmentEntity enrollment = ensureEnrollment(exam.getCourse(), user);
        enrollment.setMarked(true);
        enrollment.setMark(enrollment.getMark() == null ? finalTotalScore : Math.max(enrollment.getMark(), finalTotalScore));
        enrollment.setExamFinished(Boolean.TRUE.equals(enrollment.getExamFinished()) || passed);
        if (passed) {
            enrollment.setProgress(Math.max(enrollment.getProgress(), 100));
            enrollment.setFinished(true);
        }
        enrollmentRepository.save(enrollment);

        return new ApiModels.ExamSubmitResponse(totalScore, passed, passed ? "Passed" : "Not passed");
    }

    @Transactional(readOnly = true)
    public ApiModels.ExamOverviewResponse getExamOverview(String username) {
        UserEntity user = findByUsername(username);
        List<ApiModels.ExamOverviewItem> allItems = examRepository.findAll().stream()
                .filter(exam -> exam.getCourse() != null)
                .sorted(Comparator.comparing(exam -> exam.getCourse().getId()))
                .map(exam -> toExamOverviewItem(exam, user))
                .toList();
        return new ApiModels.ExamOverviewResponse(
                allItems.stream()
                        .filter(item -> !item.examPassed())
                        .sorted(Comparator.comparing(ApiModels.ExamOverviewItem::available).reversed())
                        .toList(),
                allItems.stream()
                        .filter(ApiModels.ExamOverviewItem::examPassed)
                        .toList()
        );
    }

    @Transactional(readOnly = true)
    public ApiModels.HomeStats profileSummary(String username) {
        return getStats(username, 0);
    }

    @Transactional(readOnly = true)
    public List<ApiModels.AdminUserItem> listUsers(String role, String status) {
        return userRepository.findAll().stream()
                .filter(user -> role == null || role.isBlank() || user.getRole().name().equalsIgnoreCase(role))
                .filter(user -> status == null || status.isBlank() || user.getStatus().name().equalsIgnoreCase(status))
                .sorted(Comparator.comparing(UserEntity::getCreatedAt).reversed())
                .map(this::toAdminUser)
                .toList();
    }

    @Transactional(readOnly = true)
    public ApiModels.AdminUserDetail getAdminUserDetail(Long userId) {
        UserEntity user = getUser(userId);
        return new ApiModels.AdminUserDetail(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole().name(),
                user.getEmail(),
                user.getInstitution(),
                user.getPosition(),
                user.getTitle(),
                user.getExperience(),
                user.getPhone(),
                user.getStatus().name(),
                user.getRejectReason(),
                user.getCreatedAt(),
                enrollmentRepository.findByUserId(userId).stream()
                        .sorted(Comparator.comparing(enrollment -> enrollment.getCourse().getId()))
                        .map(enrollment -> toAdminLearningItem(enrollment.getCourse(), user))
                        .toList()
        );
    }

    public ApiModels.AdminUserItem reviewUser(Long userId, ApiModels.UserReviewRequest request) {
        UserEntity user = getUser(userId);
        user.setStatus(Enums.UserStatus.valueOf(request.status().toUpperCase(Locale.ROOT)));
        user.setRejectReason(request.rejectReason());
        userRepository.save(user);
        return toAdminUser(user);
    }

    public ApiModels.AdminUserItem freezeUser(Long userId, boolean frozen) {
        UserEntity user = getUser(userId);
        user.setStatus(frozen ? Enums.UserStatus.FROZEN : Enums.UserStatus.APPROVED);
        userRepository.save(user);
        return toAdminUser(user);
    }

    public ApiModels.AdminUserItem createUser(ApiModels.CreateUserRequest request) {
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new IllegalArgumentException("Email already exists");
        }
        UserEntity user = new UserEntity();
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(
                request.password() == null || request.password().isBlank() ? "User@123" : request.password()));
        user.setRole(Enums.UserRole.valueOf(request.role().toUpperCase(Locale.ROOT)));
        user.setEmail(request.email());
        user.setFullName(request.fullName());
        user.setInstitution(request.institution());
        user.setPosition(request.positionType());
        user.setTitle(request.title());
        user.setExperience(request.experience());
        user.setPhone(request.phone());
        user.setStatus(Enums.UserStatus.APPROVED);
        userRepository.save(user);
        return toAdminUser(user);
    }

    public ApiModels.AdminUserItem updateUser(Long userId, ApiModels.UpdateUserRequest request) {
        UserEntity user = getUser(userId);
        if (!user.getEmail().equalsIgnoreCase(request.email()) && userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new IllegalArgumentException("Email already exists");
        }
        user.setFullName(request.fullName());
        user.setEmail(request.email());
        user.setRole(Enums.UserRole.valueOf(request.role().toUpperCase(Locale.ROOT)));
        user.setInstitution(request.institution());
        user.setPosition(request.positionType());
        user.setTitle(request.title());
        user.setExperience(request.experience());
        user.setPhone(request.phone());
        if (request.status() != null && !request.status().isBlank()) {
            user.setStatus(Enums.UserStatus.valueOf(request.status().toUpperCase(Locale.ROOT)));
        }
        user.setRejectReason(request.rejectReason());
        userRepository.save(user);
        return toAdminUser(user);
    }

    @Transactional(readOnly = true)
    public List<ApiModels.AdminTeacherItem> listTeachers() {
        return teacherRepository.findAll().stream()
                .sorted(Comparator.comparing(TeacherEntity::getCreatedAt).reversed())
                .map(this::toAdminTeacher)
                .toList();
    }

    public ApiModels.AdminTeacherItem createTeacher(ApiModels.SaveTeacherRequest request) {
        if (teacherRepository.existsByEmailIgnoreCase(request.email())) {
            throw new IllegalArgumentException("Teacher email already exists");
        }
        TeacherEntity teacher = new TeacherEntity();
        applyTeacherRequest(teacher, request);
        teacherRepository.save(teacher);
        return toAdminTeacher(teacher);
    }

    public ApiModels.AdminTeacherItem updateTeacher(Long teacherId, ApiModels.SaveTeacherRequest request) {
        TeacherEntity teacher = getTeacher(teacherId);
        if (!teacher.getEmail().equalsIgnoreCase(request.email()) && teacherRepository.existsByEmailIgnoreCase(request.email())) {
            throw new IllegalArgumentException("Teacher email already exists");
        }
        applyTeacherRequest(teacher, request);
        teacherRepository.save(teacher);
        return toAdminTeacher(teacher);
    }

    @Transactional(readOnly = true)
    public List<ApiModels.AdminCourseResourceItem> listAdminCourses() {
        return courseRepository.findAll().stream()
                .sorted(Comparator.comparing(CourseEntity::getId))
                .map(this::toAdminCourseResource)
                .toList();
    }

    public ApiModels.AdminCourseResourceItem createAdminCourse(ApiModels.SaveCourseResourceRequest request) {
        CourseEntity course = new CourseEntity();
        applyCourseRequest(course, request);
        courseRepository.save(course);
        return toAdminCourseResource(course);
    }

    public ApiModels.AdminCourseResourceItem updateAdminCourse(Long courseId, ApiModels.SaveCourseResourceRequest request) {
        CourseEntity course = getCourse(courseId);
        applyCourseRequest(course, request);
        courseRepository.save(course);
        return toAdminCourseResource(course);
    }

    @Transactional(readOnly = true)
    public List<ApiModels.AdminQuestionItem> listQuestions() {
        return questionRepository.findAll().stream()
                .sorted(Comparator.comparing(QuestionEntity::getId).reversed())
                .map(this::toAdminQuestion)
                .toList();
    }

    public ApiModels.AdminQuestionItem createQuestion(ApiModels.SaveQuestionRequest request) {
        QuestionEntity question = new QuestionEntity();
        applyQuestionRequest(question, request);
        questionRepository.save(question);
        saveAnswer(question, request.answer());
        return toAdminQuestion(question);
    }

    public ApiModels.AdminQuestionItem updateQuestion(Long questionId, ApiModels.SaveQuestionRequest request) {
        QuestionEntity question = getQuestion(questionId);
        applyQuestionRequest(question, request);
        questionRepository.save(question);
        saveAnswer(question, request.answer());
        return toAdminQuestion(question);
    }

    @Transactional(readOnly = true)
    public List<ApiModels.AdminExamItem> listAdminExams() {
        return examRepository.findAll().stream()
                .sorted(Comparator.comparing(ExamEntity::getId).reversed())
                .map(this::toAdminExam)
                .toList();
    }

    public ApiModels.AdminExamItem createAdminExam(ApiModels.SaveExamRequest request) {
        ExamEntity exam = new ExamEntity();
        applyExamRequest(exam, request);
        examRepository.save(exam);
        rebuildExamQuestions(exam, request.questions());
        return toAdminExam(exam);
    }

    public ApiModels.AdminExamItem updateAdminExam(Long examId, ApiModels.SaveExamRequest request) {
        ExamEntity exam = getExamEntity(examId);
        applyExamRequest(exam, request);
        examRepository.save(exam);
        rebuildExamQuestions(exam, request.questions());
        return toAdminExam(exam);
    }

    @Transactional(readOnly = true)
    public List<ApiModels.AdminChapterItem> listAdminChapters(Long courseId) {
        List<ChapterEntity> chapters = courseId == null
                ? chapterRepository.findAll().stream().sorted(Comparator.comparing(ChapterEntity::getId)).toList()
                : chapterRepository.findByCourseIdOrderBySortNumAsc(courseId);
        return chapters.stream()
                .map(this::toAdminChapter)
                .toList();
    }

    public ApiModels.AdminChapterItem createAdminChapter(ApiModels.SaveChapterRequest request) {
        ChapterEntity chapter = new ChapterEntity();
        applyChapterRequest(chapter, request);
        chapterRepository.save(chapter);
        return toAdminChapter(chapter);
    }

    public ApiModels.AdminChapterItem updateAdminChapter(Long chapterId, ApiModels.SaveChapterRequest request) {
        ChapterEntity chapter = getChapter(chapterId);
        applyChapterRequest(chapter, request);
        chapterRepository.save(chapter);
        return toAdminChapter(chapter);
    }

    @Transactional(readOnly = true)
    public List<ApiModels.AdminMaterialItem> listAdminMaterials(Long courseId) {
        List<AttachmentEntity> attachments = courseId == null
                ? attachmentRepository.findAllByOrderByCreatedAtDesc()
                : attachmentRepository.findByChapterCourseIdOrderByCreatedAtDesc(courseId);
        return attachments.stream()
                .map(this::toAdminMaterial)
                .toList();
    }

    public ApiModels.AdminMaterialItem uploadCourseMaterial(Long chapterId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file to upload");
        }
        ChapterEntity chapter = getChapter(chapterId);
        FileEntity storedFile = new FileEntity();
        String originalName = file.getOriginalFilename() == null || file.getOriginalFilename().isBlank()
                ? "resource.bin"
                : file.getOriginalFilename();
        storedFile.setName(originalName);
        storedFile.setType(file.getContentType() == null || file.getContentType().isBlank()
                ? "application/octet-stream"
                : file.getContentType());
        storedFile.setSize(file.getSize());
        storedFile.setUrl("pending");
        fileRepository.save(storedFile);

        try {
            Files.createDirectories(uploadRoot());
            Files.copy(file.getInputStream(), storedFilePath(storedFile), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded file", ex);
        }

        storedFile.setUrl("/api/admin/files/" + storedFile.getId() + "/download");
        fileRepository.save(storedFile);

        AttachmentEntity attachment = new AttachmentEntity();
        attachment.setChapter(chapter);
        attachment.setFile(storedFile);
        attachmentRepository.save(attachment);
        return toAdminMaterial(attachment);
    }

    @Transactional(readOnly = true)
    public ApiModels.AnalyticsResponse getAnalytics() {
        List<UserEntity> users = userRepository.findAll().stream()
                .filter(user -> user.getRole() == Enums.UserRole.USER)
                .toList();
        List<CourseEntity> courses = courseRepository.findAll();
        List<CourseEnrollmentEntity> enrollments = enrollmentRepository.findAll();
        List<ExamEntity> exams = examRepository.findAll();
        List<ExamAttemptEntity> attempts = examAttemptRepository.findAll();

        long activeLearners = enrollments.stream()
                .map(enrollment -> enrollment.getUser().getId())
                .distinct()
                .count();
        double averageProgress = round2(enrollments.stream()
                .mapToInt(CourseEnrollmentEntity::getProgress)
                .average()
                .orElse(0));
        long passCount = attempts.stream().filter(attempt -> Boolean.TRUE.equals(attempt.getPass())).count();
        double examPassRate = attempts.isEmpty() ? 0 : round2(passCount * 100.0 / attempts.size());
        double averageExamScore = round2(attempts.stream()
                .filter(attempt -> attempt.getScore() != null)
                .mapToInt(ExamAttemptEntity::getScore)
                .average()
                .orElse(0));

        ApiModels.AnalyticsOverview overview = new ApiModels.AnalyticsOverview(
                users.size(),
                activeLearners,
                courses.size(),
                exams.size(),
                enrollments.size(),
                averageProgress,
                examPassRate,
                averageExamScore
        );

        List<ApiModels.AnalyticsCourseItem> courseStats = courses.stream()
                .sorted(Comparator.comparing(CourseEntity::getId))
                .map(course -> {
                    List<CourseEnrollmentEntity> courseEnrollments = enrollments.stream()
                            .filter(enrollment -> enrollment.getCourse().getId().equals(course.getId()))
                            .toList();
                    List<Integer> scores = courseEnrollments.stream()
                            .map(CourseEnrollmentEntity::getMark)
                            .filter(score -> score != null)
                            .toList();
                    long completedCount = courseEnrollments.stream()
                            .filter(enrollment -> Boolean.TRUE.equals(enrollment.getFinished()))
                            .count();
                    double avgProgress = round2(courseEnrollments.stream()
                            .mapToInt(CourseEnrollmentEntity::getProgress)
                            .average()
                            .orElse(0));
                    double completionRate = courseEnrollments.isEmpty() ? 0 : round2(completedCount * 100.0 / courseEnrollments.size());
                    Double avgScore = scores.isEmpty() ? null : round2(scores.stream().mapToInt(Integer::intValue).average().orElse(0));
                    return new ApiModels.AnalyticsCourseItem(
                            course.getId(),
                            course.getName(),
                            course.getCategory(),
                            course.getTeacher().getName(),
                            courseEnrollments.size(),
                            avgProgress,
                            completedCount,
                            completionRate,
                            avgScore
                    );
                })
                .toList();

        List<ApiModels.AnalyticsExamItem> examStats = exams.stream()
                .sorted(Comparator.comparing(ExamEntity::getId))
                .map(exam -> {
                    List<ExamAttemptEntity> examAttempts = attempts.stream()
                            .filter(attempt -> attempt.getExam().getId().equals(exam.getId()))
                            .toList();
                    long examPassCount = examAttempts.stream().filter(attempt -> Boolean.TRUE.equals(attempt.getPass())).count();
                    double passRate = examAttempts.isEmpty() ? 0 : round2(examPassCount * 100.0 / examAttempts.size());
                    Double avgScore = examAttempts.stream()
                            .filter(attempt -> attempt.getScore() != null)
                            .map(ExamAttemptEntity::getScore)
                            .mapToInt(Integer::intValue)
                            .average()
                            .isPresent()
                            ? round2(examAttempts.stream().filter(attempt -> attempt.getScore() != null).mapToInt(ExamAttemptEntity::getScore).average().orElse(0))
                            : null;
                    Integer highestScore = examAttempts.stream()
                            .filter(attempt -> attempt.getScore() != null)
                            .map(ExamAttemptEntity::getScore)
                            .max(Integer::compareTo)
                            .orElse(null);
                    return new ApiModels.AnalyticsExamItem(
                            exam.getId(),
                            exam.getName(),
                            exam.getCourse() != null ? exam.getCourse().getName() : "-",
                            examAttempts.size(),
                            examPassCount,
                            passRate,
                            avgScore,
                            highestScore
                    );
                })
                .toList();

        List<ApiModels.AnalyticsInstitutionItem> institutionStats = users.stream()
                .collect(Collectors.groupingBy(user -> user.getInstitution() == null || user.getInstitution().isBlank() ? "未填写机构" : user.getInstitution()))
                .entrySet()
                .stream()
                .map(entry -> {
                    Set<Long> userIds = entry.getValue().stream().map(UserEntity::getId).collect(Collectors.toSet());
                    List<CourseEnrollmentEntity> institutionEnrollments = enrollments.stream()
                            .filter(enrollment -> userIds.contains(enrollment.getUser().getId()))
                            .toList();
                    long passedExamCount = attempts.stream()
                            .filter(attempt -> userIds.contains(attempt.getUser().getId()) && Boolean.TRUE.equals(attempt.getPass()))
                            .count();
                    double avgProgress = round2(institutionEnrollments.stream()
                            .mapToInt(CourseEnrollmentEntity::getProgress)
                            .average()
                            .orElse(0));
                    return new ApiModels.AnalyticsInstitutionItem(
                            entry.getKey(),
                            entry.getValue().size(),
                            avgProgress,
                            passedExamCount
                    );
                })
                .sorted(Comparator.comparing(ApiModels.AnalyticsInstitutionItem::learnerCount).reversed())
                .toList();

        List<ApiModels.AnalyticsLearnerItem> learnerRanking = users.stream()
                .map(user -> {
                    List<CourseEnrollmentEntity> userEnrollments = enrollments.stream()
                            .filter(enrollment -> enrollment.getUser().getId().equals(user.getId()))
                            .toList();
                    List<ExamAttemptEntity> userAttempts = attempts.stream()
                            .filter(attempt -> attempt.getUser().getId().equals(user.getId()))
                            .toList();
                    long completedCourses = userEnrollments.stream()
                            .filter(enrollment -> Boolean.TRUE.equals(enrollment.getFinished()))
                            .count();
                    Integer bestScore = userAttempts.stream()
                            .filter(attempt -> attempt.getScore() != null)
                            .map(ExamAttemptEntity::getScore)
                            .max(Integer::compareTo)
                            .orElse(null);
                    return new ApiModels.AnalyticsLearnerItem(
                            user.getId(),
                            user.getFullName(),
                            user.getInstitution(),
                            userEnrollments.size(),
                            completedCourses,
                            round2(userEnrollments.stream().mapToInt(CourseEnrollmentEntity::getProgress).average().orElse(0)),
                            bestScore
                    );
                })
                .sorted(Comparator.comparing(ApiModels.AnalyticsLearnerItem::averageProgress).reversed()
                        .thenComparing(ApiModels.AnalyticsLearnerItem::completedCourses, Comparator.reverseOrder()))
                .limit(10)
                .toList();

        return new ApiModels.AnalyticsResponse(overview, courseStats, examStats, institutionStats, learnerRanking);
    }

    private ApiModels.ExamQuestionItem toExamQuestionItem(ExamQuestionEntity entity) {
        QuestionEntity question = entity.getQuestion();
        List<String> options = List.of();
        if (question.getOptionsJson() != null && !question.getOptionsJson().isBlank()) {
            options = List.of(question.getOptionsJson().split("\\|"));
        }
        return new ApiModels.ExamQuestionItem(
                entity.getId(),
                question.getQuestionType().name().toLowerCase(Locale.ROOT),
                question.getContent(),
                options,
                entity.getScore()
        );
    }

    private ApiModels.CourseSummary toSummary(CourseEntity course, String username) {
        UserEntity user = username == null ? null : findByUsername(username);
        return new ApiModels.CourseSummary(
                course.getId(),
                course.getName(),
                course.getType(),
                course.getCategory(),
                Math.toIntExact(course.getDuration()),
                course.getTeacher().getName(),
                defaultCover(),
                progressOf(username, course.getId()),
                statusOf(username, course.getId()),
                isEnrolled(username, course.getId()),
                examRepository.findByCourseId(course.getId()).map(ExamEntity::getId).orElse(null),
                previewVideoUrl(course),
                examScoreOf(user, course.getId()),
                examPassedOf(user, course.getId()),
                examAttemptedOf(user, course.getId())
        );
    }

    private ApiModels.AdminTeacherItem toAdminTeacher(TeacherEntity teacher) {
        return new ApiModels.AdminTeacherItem(
                teacher.getId(),
                teacher.getName(),
                teacher.getEmail(),
                teacher.getPhone(),
                teacher.getTitle(),
                teacher.getExperience(),
                teacher.getPosition(),
                teacher.getDescription(),
                teacher.getCreatedAt()
        );
    }

    private ApiModels.AdminCourseResourceItem toAdminCourseResource(CourseEntity course) {
        return new ApiModels.AdminCourseResourceItem(
                course.getId(),
                course.getName(),
                course.getDescription(),
                course.getType(),
                course.getCategory(),
                Math.toIntExact(course.getDuration()),
                course.getTeacher().getId(),
                course.getTeacher().getName(),
                examRepository.findByCourseId(course.getId()).map(ExamEntity::getId).orElse(null)
        );
    }

    private ApiModels.AdminQuestionItem toAdminQuestion(QuestionEntity question) {
        List<String> options = question.getOptionsJson() == null || question.getOptionsJson().isBlank()
                ? List.of()
                : List.of(question.getOptionsJson().split("\\|"));
        String answer = answerRepository.findByQuestionId(question.getId())
                .map(AnswerEntity::getAnswer)
                .orElse("");
        return new ApiModels.AdminQuestionItem(
                question.getId(),
                question.getContent(),
                question.getQuestionType().name(),
                question.getDifficulty(),
                options,
                answer
        );
    }

    private ApiModels.AdminExamItem toAdminExam(ExamEntity exam) {
        List<ApiModels.AdminExamQuestionConfig> questions = examQuestionRepository.findByExamIdOrderByQuestionIndexAsc(exam.getId()).stream()
                .map(item -> new ApiModels.AdminExamQuestionConfig(
                        item.getQuestion().getId(),
                        item.getQuestion().getContent(),
                        item.getQuestion().getQuestionType().name(),
                        item.getScore()))
                .toList();
        return new ApiModels.AdminExamItem(
                exam.getId(),
                exam.getName(),
                exam.getDescription(),
                exam.getCourse() != null ? exam.getCourse().getId() : null,
                exam.getCourse() != null ? exam.getCourse().getName() : null,
                Math.toIntExact(exam.getDuration()),
                exam.getTotalScore(),
                exam.getPassScore(),
                questions.size(),
                questions
        );
    }

    private ApiModels.AdminMaterialItem toAdminMaterial(AttachmentEntity attachment) {
        return new ApiModels.AdminMaterialItem(
                attachment.getId(),
                attachment.getChapter().getCourse().getId(),
                attachment.getChapter().getCourse().getName(),
                attachment.getChapter().getId(),
                attachment.getChapter().getName(),
                attachment.getFile().getId(),
                attachment.getFile().getName(),
                attachment.getFile().getType(),
                attachment.getFile().getSize(),
                attachment.getFile().getUrl(),
                attachment.getCreatedAt()
        );
    }

    private ApiModels.AdminChapterItem toAdminChapter(ChapterEntity chapter) {
        return new ApiModels.AdminChapterItem(
                chapter.getId(),
                chapter.getCourse().getId(),
                chapter.getCourse().getName(),
                chapter.getName(),
                chapter.getSortNum(),
                chapter.getDescription(),
                Math.toIntExact(chapter.getDuration()),
                resolveChapterVideoUrl(chapter)
        );
    }

    private ApiModels.HomeStats getStats(String username, long pendingReviews) {
        int total = courseRepository.findAll().stream().mapToInt(course -> Math.toIntExact(course.getDuration())).sum();
        int finished = courseRepository.findAll().stream()
                .filter(course -> isCourseFinished(username, course.getId()))
                .mapToInt(course -> Math.toIntExact(course.getDuration()))
                .sum();
        return new ApiModels.HomeStats(total, finished, Math.max(total - finished, 0), pendingReviews);
    }

    private int progressOf(String username, Long courseId) {
        if (username == null) {
            return 0;
        }
        UserEntity user = findByUsername(username);
        return enrollmentRepository.findByCourseIdAndUserId(courseId, user.getId())
                .map(CourseEnrollmentEntity::getProgress)
                .orElse(0);
    }

    private boolean isEnrolled(String username, Long courseId) {
        if (username == null) {
            return false;
        }
        UserEntity user = findByUsername(username);
        return enrollmentRepository.findByCourseIdAndUserId(courseId, user.getId()).isPresent();
    }

    private String statusOf(String username, Long courseId) {
        if (username != null) {
            UserEntity user = findByUsername(username);
            if (examPassedOf(user, courseId)) {
                return "Completed";
            }
            if (examAttemptedOf(user, courseId)) {
                return "Exam Not Passed";
            }
        }
        int progress = progressOf(username, courseId);
        if (progress >= 100) {
            return examRepository.findByCourseId(courseId).isPresent() ? "Pending Exam" : "Completed";
        }
        if (progress > 0) {
            return "Learning";
        }
        return isEnrolled(username, courseId) ? "Not Started" : "Not Enrolled";
    }

    private boolean isCourseFinished(String username, Long courseId) {
        if (username == null) {
            return false;
        }
        UserEntity user = findByUsername(username);
        return enrollmentRepository.findByCourseIdAndUserId(courseId, user.getId())
                .map(CourseEnrollmentEntity::getFinished)
                .orElse(false);
    }

    private Integer examScoreOf(UserEntity user, Long courseId) {
        if (user == null) {
            return null;
        }
        return latestExamAttempt(user, courseId)
                .map(ExamAttemptEntity::getScore)
                .orElseGet(() -> enrollmentRepository.findByCourseIdAndUserId(courseId, user.getId())
                        .map(CourseEnrollmentEntity::getMark)
                        .orElse(null));
    }

    private boolean examPassedOf(UserEntity user, Long courseId) {
        if (user == null) {
            return false;
        }
        return latestExamAttempt(user, courseId)
                .map(ExamAttemptEntity::getPass)
                .orElseGet(() -> enrollmentRepository.findByCourseIdAndUserId(courseId, user.getId())
                        .map(CourseEnrollmentEntity::getExamFinished)
                        .orElse(false));
    }

    private boolean examAttemptedOf(UserEntity user, Long courseId) {
        if (user == null) {
            return false;
        }
        if (latestExamAttempt(user, courseId).isPresent()) {
            return true;
        }
        return enrollmentRepository.findByCourseIdAndUserId(courseId, user.getId())
                .map(enrollment -> Boolean.TRUE.equals(enrollment.getMarked()) || enrollment.getMark() != null)
                .orElse(false);
    }

    private void applyTeacherRequest(TeacherEntity teacher, ApiModels.SaveTeacherRequest request) {
        teacher.setName(request.name());
        teacher.setEmail(request.email());
        teacher.setPhone(request.phone());
        teacher.setTitle(request.title());
        teacher.setExperience(request.experience());
        teacher.setPosition(request.position());
        teacher.setDescription(request.description());
    }

    private void applyCourseRequest(CourseEntity course, ApiModels.SaveCourseResourceRequest request) {
        course.setName(request.name());
        course.setDescription(request.description());
        course.setTeacher(getTeacher(request.teacherId()));
        course.setDuration((long) Math.max(1, request.durationHours()));
        course.setType(request.type());
        course.setCategory(request.category());
    }

    private void applyChapterRequest(ChapterEntity chapter, ApiModels.SaveChapterRequest request) {
        chapter.setCourse(getCourse(request.courseId()));
        chapter.setName(request.chapterName());
        chapter.setSortNum(Math.max(1, request.sortNum()));
        chapter.setDescription(request.description());
        chapter.setDuration((long) Math.max(1, request.durationMinutes()));
        chapter.setVideoId(upsertChapterVideoFile(chapter.getVideoId(), request.videoUrl(), chapter.getName()));
    }

    private void applyQuestionRequest(QuestionEntity question, ApiModels.SaveQuestionRequest request) {
        question.setContent(request.content());
        question.setQuestionType(Enums.QuestionType.valueOf(request.type().toUpperCase(Locale.ROOT)));
        question.setDifficulty(request.difficulty() == null || request.difficulty().isBlank() ? "medium" : request.difficulty());
        question.setOptionsJson(request.options() == null || request.options().isEmpty() ? null : String.join("|", request.options()));
    }

    private void saveAnswer(QuestionEntity question, String answerText) {
        AnswerEntity answerEntity = answerRepository.findByQuestionId(question.getId()).orElseGet(AnswerEntity::new);
        answerEntity.setQuestion(question);
        answerEntity.setAnswer(answerText);
        answerRepository.save(answerEntity);
    }

    private void applyExamRequest(ExamEntity exam, ApiModels.SaveExamRequest request) {
        int totalScore = request.questions().stream().mapToInt(ApiModels.SaveExamQuestionRequest::score).sum();
        exam.setCourse(getCourse(request.courseId()));
        exam.setCourseExam(true);
        exam.setName(request.name());
        exam.setDescription(request.description());
        exam.setDuration((long) Math.max(1, request.durationMinutes()));
        exam.setPassScore(Math.max(1, request.passScore()));
        exam.setTotalScore(totalScore);
    }

    private void rebuildExamQuestions(ExamEntity exam, List<ApiModels.SaveExamQuestionRequest> requests) {
        examQuestionRepository.deleteByExamId(exam.getId());
        for (int index = 0; index < requests.size(); index++) {
            ApiModels.SaveExamQuestionRequest item = requests.get(index);
            ExamQuestionEntity entity = new ExamQuestionEntity();
            entity.setExam(exam);
            entity.setQuestion(getQuestion(item.questionId()));
            entity.setQuestionIndex(index + 1);
            entity.setScore(item.score());
            examQuestionRepository.save(entity);
        }
    }

    private Optional<ExamAttemptEntity> latestExamAttempt(UserEntity user, Long courseId) {
        if (user == null) {
            return Optional.empty();
        }
        return examRepository.findByCourseId(courseId)
                .flatMap(exam -> examAttemptRepository.findTopByExamIdAndUserIdOrderByCreatedAtDesc(exam.getId(), user.getId()));
    }

    private ApiModels.ExamOverviewItem toExamOverviewItem(ExamEntity exam, UserEntity user) {
        int progress = progressOf(user.getUsername(), exam.getCourse().getId());
        boolean passed = examPassedOf(user, exam.getCourse().getId());
        return new ApiModels.ExamOverviewItem(
                exam.getId(),
                exam.getCourse().getId(),
                exam.getCourse().getName(),
                exam.getName(),
                progress,
                exam.getPassScore(),
                examScoreOf(user, exam.getCourse().getId()),
                passed,
                examAttemptedOf(user, exam.getCourse().getId()),
                isEnrolled(user.getUsername(), exam.getCourse().getId()) && progress >= 100 && !passed
        );
    }

    private ApiModels.AdminUserLearningItem toAdminLearningItem(CourseEntity course, UserEntity user) {
        return new ApiModels.AdminUserLearningItem(
                course.getId(),
                course.getName(),
                course.getType(),
                progressOf(user.getUsername(), course.getId()),
                statusOf(user.getUsername(), course.getId()),
                examScoreOf(user, course.getId()),
                examPassedOf(user, course.getId())
        );
    }

    private UserEntity findByUsername(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    private UserEntity getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    private TeacherEntity getTeacher(Long teacherId) {
        if (teacherId == null) {
            throw new IllegalArgumentException("Teacher is required");
        }
        return teacherRepository.findById(teacherId)
                .orElseThrow(() -> new IllegalArgumentException("Teacher not found"));
    }

    private CourseEntity getCourse(Long courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found"));
    }

    private ChapterEntity getChapter(Long chapterId) {
        return chapterRepository.findById(chapterId)
                .orElseThrow(() -> new IllegalArgumentException("Chapter not found"));
    }

    private QuestionEntity getQuestion(Long questionId) {
        return questionRepository.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question not found"));
    }

    private ExamEntity getExamEntity(Long examId) {
        return examRepository.findById(examId)
                .orElseThrow(() -> new IllegalArgumentException("Exam not found"));
    }

    private ApiModels.UserProfile toProfile(UserEntity user) {
        return new ApiModels.UserProfile(
                user.getId(),
                user.getUsername(),
                user.getRole().name(),
                user.getFullName(),
                user.getEmail(),
                user.getInstitution(),
                user.getPosition(),
                user.getTitle(),
                user.getExperience(),
                user.getPhone(),
                user.getStatus().name()
        );
    }

    private ApiModels.AdminUserItem toAdminUser(UserEntity user) {
        return new ApiModels.AdminUserItem(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole().name(),
                user.getEmail(),
                user.getInstitution(),
                user.getPosition(),
                user.getTitle(),
                user.getExperience(),
                user.getPhone(),
                user.getStatus().name(),
                user.getRejectReason(),
                user.getCreatedAt()
        );
    }

    private String defaultCover() {
        return "https://images.unsplash.com/photo-1584515933487-779824d29309?auto=format&fit=crop&w=600&q=80";
    }

    private String previewVideoUrl(CourseEntity course) {
        return chapterRepository.findByCourseOrderBySortNumAsc(course).stream()
                .findFirst()
                .map(chapter -> videoUrlFor(course, chapter))
                .orElse(defaultPreviewVideoUrl());
    }

    private String videoUrlFor(CourseEntity course, ChapterEntity chapter) {
        String configuredVideoUrl = resolveChapterVideoUrl(chapter);
        if (configuredVideoUrl != null && !configuredVideoUrl.isBlank()) {
            return configuredVideoUrl;
        }
        List<String> externalVideos = List.of(
                "https://www.bilibili.com/video/BV1kVdmB5EDQ",
                "https://www.w3schools.com/html/mov_bbb.mp4",
                "https://media.w3.org/2010/05/sintel/trailer.mp4"
        );
        int index = Math.floorMod(Math.toIntExact(course.getId() + chapter.getId()), externalVideos.size());
        return externalVideos.get(index);
    }

    private String defaultPreviewVideoUrl() {
        return "https://www.bilibili.com/video/BV1kVdmB5EDQ";
    }

    private CourseEnrollmentEntity ensureEnrollment(CourseEntity course, UserEntity user) {
        return enrollmentRepository.findByCourseIdAndUserId(course.getId(), user.getId()).orElseGet(() -> {
            CourseEnrollmentEntity entity = new CourseEnrollmentEntity();
            entity.setCourse(course);
            entity.setUser(user);
            entity.setProgress(0);
            entity.setFinished(false);
            entity.setExamFinished(false);
            return enrollmentRepository.save(entity);
        });
    }

    public FileEntity getStoredFile(Long fileId) {
        return fileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("File not found"));
    }

    private String resolveChapterVideoUrl(ChapterEntity chapter) {
        if (chapter.getVideoId() == null) {
            return null;
        }
        return fileRepository.findById(chapter.getVideoId())
                .map(FileEntity::getUrl)
                .orElse(null);
    }

    private Long upsertChapterVideoFile(Long fileId, String videoUrl, String chapterName) {
        if (videoUrl == null || videoUrl.isBlank()) {
            return null;
        }
        FileEntity fileEntity = fileId == null
                ? new FileEntity()
                : fileRepository.findById(fileId).orElseGet(FileEntity::new);
        fileEntity.setName(chapterName + "-video");
        fileEntity.setType("video/external");
        fileEntity.setSize(0L);
        fileEntity.setUrl(videoUrl.trim());
        fileRepository.save(fileEntity);
        return fileEntity.getId();
    }

    public Path storedFilePath(FileEntity file) {
        return uploadRoot().resolve(file.getId() + "_" + sanitizeFileName(file.getName()));
    }

    private Path uploadRoot() {
        return Path.of("uploads");
    }

    private String sanitizeFileName(String fileName) {
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String generateUsername(String email) {
        String base = email.split("@")[0].replaceAll("[^a-zA-Z0-9_]", "").toLowerCase(Locale.ROOT);
        String normalizedBase = base.isBlank() ? "user" : base;
        String candidate = normalizedBase;
        int suffix = 1;
        while (userRepository.existsByUsernameIgnoreCase(candidate)) {
            candidate = normalizedBase + suffix++;
        }
        return candidate;
    }
}
