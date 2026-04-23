package com.bsptp.server.model;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.LocalDateTime;
import java.util.List;

public final class ApiModels {

    private ApiModels() {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record RegisterRequest(
            @NotBlank String fullName,
            @Email @NotBlank String email,
            @NotBlank String institution,
            @NotBlank String positionType,
            String title,
            String experience,
            String phone,
            String password
    ) {
    }

    public record AuthResponse(String token, UserProfile user) {
    }

    public record UserProfile(
            Long id,
            String username,
            String role,
            String fullName,
            String email,
            String institution,
            String positionType,
            String title,
            String experience,
            String phone,
            String status
    ) {
    }

    public record HomeStats(int totalHours, int finishedHours, int pendingHours, long pendingReviews) {
    }

    public record HomeResponse(HomeStats stats, List<CourseSummary> featuredCourses, List<String> announcements) {
    }

    public record CourseSummary(
            Long id,
            String name,
            String type,
            String category,
            int durationHours,
            String teacherName,
            String coverImage,
            int progress,
            String status,
            boolean enrolled,
            Long examId,
            String previewVideoUrl,
            Integer examScore,
            boolean examPassed,
            boolean examAttempted
    ) {
    }

    public record ChapterItem(Long id, String name, String description, int durationMinutes, String videoUrl) {
    }

    public record CourseMaterialItem(
            Long attachmentId,
            Long chapterId,
            String chapterName,
            String fileName,
            String fileType,
            long fileSize,
            String downloadUrl,
            LocalDateTime createdAt
    ) {
    }

    public record NoteItem(Long id, Long courseId, String content, LocalDateTime createdAt) {
    }

    public record CommentItem(Long id, String author, int rating, String content, boolean anonymous, LocalDateTime createdAt) {
    }

    public record CourseDetail(
            Long id,
            String name,
            String description,
            String type,
            String category,
            int durationHours,
            String teacherName,
            String coverImage,
            int progress,
            String status,
            boolean enrolled,
            Long examId,
            Integer examScore,
            boolean examPassed,
            boolean examAttempted,
            List<ChapterItem> chapters,
            List<CourseMaterialItem> materials,
            List<NoteItem> notes,
            List<CommentItem> comments
    ) {
    }

    public record ProgressUpdateRequest(int progress) {
    }

    public record NoteRequest(@NotBlank String content) {
    }

    public record CommentRequest(int rating, @NotBlank String content, boolean anonymous) {
    }

    public record ExamQuestionItem(Long id, String type, String title, List<String> options, int score) {
    }

    public record ExamDetail(
            Long id,
            Long courseId,
            String name,
            String description,
            int durationMinutes,
            int totalScore,
            int passScore,
            List<ExamQuestionItem> questions
    ) {
    }

    public record UserAnswer(Long questionId, @NotBlank String answer) {
    }

    public record ExamSubmitRequest(@NotEmpty List<UserAnswer> answers) {
    }

    public record ExamSubmitResponse(int score, boolean passed, String message) {
    }

    public record ExamOverviewItem(
            Long examId,
            Long courseId,
            String courseName,
            String examName,
            int progress,
            int passScore,
            Integer examScore,
            boolean examPassed,
            boolean examAttempted,
            boolean available
    ) {
    }

    public record ExamOverviewResponse(
            List<ExamOverviewItem> pendingExams,
            List<ExamOverviewItem> completedExams
    ) {
    }

    public record AdminUserItem(
            Long id,
            String username,
            String fullName,
            String role,
            String email,
            String institution,
            String positionType,
            String title,
            String experience,
            String phone,
            String status,
            String rejectReason,
            LocalDateTime createdAt
    ) {
    }

    public record UserReviewRequest(@NotBlank String status, String rejectReason) {
    }

    public record FreezeRequest(boolean frozen) {
    }

    public record CreateUserRequest(
            @NotBlank String username,
            @NotBlank String fullName,
            @Email @NotBlank String email,
            @NotBlank String role,
            String institution,
            String positionType,
            String title,
            String experience,
            String phone,
            String password
    ) {
    }

    public record UpdateUserRequest(
            @NotBlank String fullName,
            @Email @NotBlank String email,
            @NotBlank String role,
            String institution,
            String positionType,
            String title,
            String experience,
            String phone,
            String status,
            String rejectReason
    ) {
    }

    public record AdminUserLearningItem(
            Long courseId,
            String courseName,
            String courseType,
            int progress,
            String status,
            Integer examScore,
            boolean examPassed
    ) {
    }

    public record AdminUserDetail(
            Long id,
            String username,
            String fullName,
            String role,
            String email,
            String institution,
            String positionType,
            String title,
            String experience,
            String phone,
            String status,
            String rejectReason,
            LocalDateTime createdAt,
            List<AdminUserLearningItem> learningCourses
    ) {
    }

    public record AdminTeacherItem(
            Long id,
            String name,
            String email,
            String phone,
            String title,
            String experience,
            String position,
            String description,
            LocalDateTime createdAt
    ) {
    }

    public record SaveTeacherRequest(
            @NotBlank String name,
            @Email @NotBlank String email,
            String phone,
            String title,
            String experience,
            String position,
            String description
    ) {
    }

    public record AdminCourseResourceItem(
            Long id,
            String name,
            String description,
            String type,
            String category,
            int durationHours,
            Long teacherId,
            String teacherName,
            Long examId
    ) {
    }

    public record SaveCourseResourceRequest(
            @NotBlank String name,
            String description,
            Long teacherId,
            int durationHours,
            String type,
            String category
    ) {
    }

    public record AdminQuestionItem(
            Long id,
            String content,
            String type,
            String difficulty,
            List<String> options,
            String answer
    ) {
    }

    public record SaveQuestionRequest(
            @NotBlank String content,
            @NotBlank String type,
            String difficulty,
            List<String> options,
            @NotBlank String answer
    ) {
    }

    public record AdminExamQuestionConfig(
            Long questionId,
            String questionTitle,
            String questionType,
            int score
    ) {
    }

    public record AdminExamItem(
            Long id,
            String name,
            String description,
            Long courseId,
            String courseName,
            int durationMinutes,
            int totalScore,
            int passScore,
            int questionCount,
            List<AdminExamQuestionConfig> questions
    ) {
    }

    public record SaveExamQuestionRequest(
            Long questionId,
            int score
    ) {
    }

    public record SaveExamRequest(
            Long courseId,
            @NotBlank String name,
            String description,
            int durationMinutes,
            int passScore,
            @NotEmpty List<SaveExamQuestionRequest> questions
    ) {
    }

    public record AdminChapterItem(
            Long id,
            Long courseId,
            String courseName,
            String chapterName,
            int sortNum,
            String description,
            int durationMinutes,
            String videoUrl
    ) {
    }

    public record SaveChapterRequest(
            Long courseId,
            @NotBlank String chapterName,
            int sortNum,
            String description,
            int durationMinutes,
            String videoUrl
    ) {
    }

    public record AdminMaterialItem(
            Long attachmentId,
            Long courseId,
            String courseName,
            Long chapterId,
            String chapterName,
            Long fileId,
            String fileName,
            String fileType,
            long fileSize,
            String downloadUrl,
            LocalDateTime createdAt
    ) {
    }

    public record AnalyticsOverview(
            long totalUsers,
            long activeLearners,
            long totalCourses,
            long totalExams,
            long totalEnrollments,
            double averageProgress,
            double examPassRate,
            double averageExamScore
    ) {
    }

    public record AnalyticsCourseItem(
            Long courseId,
            String courseName,
            String category,
            String teacherName,
            long enrollmentCount,
            double averageProgress,
            long completedCount,
            double completionRate,
            Double averageScore
    ) {
    }

    public record AnalyticsExamItem(
            Long examId,
            String examName,
            String courseName,
            long attemptCount,
            long passCount,
            double passRate,
            Double averageScore,
            Integer highestScore
    ) {
    }

    public record AnalyticsInstitutionItem(
            String institution,
            long learnerCount,
            double averageProgress,
            long passedExamCount
    ) {
    }

    public record AnalyticsLearnerItem(
            Long userId,
            String fullName,
            String institution,
            long enrolledCourses,
            long completedCourses,
            double averageProgress,
            Integer bestExamScore
    ) {
    }

    public record AnalyticsResponse(
            AnalyticsOverview overview,
            List<AnalyticsCourseItem> courseStats,
            List<AnalyticsExamItem> examStats,
            List<AnalyticsInstitutionItem> institutionStats,
            List<AnalyticsLearnerItem> learnerRanking
    ) {
    }
}
