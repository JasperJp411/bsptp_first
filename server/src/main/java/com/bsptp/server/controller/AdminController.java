package com.bsptp.server.controller;

import com.bsptp.server.entity.FileEntity;
import com.bsptp.server.model.ApiModels;
import com.bsptp.server.service.PlatformService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final PlatformService platformService;

    public AdminController(PlatformService platformService) {
        this.platformService = platformService;
    }

    @GetMapping("/users")
    public List<ApiModels.AdminUserItem> listUsers(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status
    ) {
        return platformService.listUsers(role, status);
    }

    @GetMapping("/users/{userId}")
    public ApiModels.AdminUserDetail getUserDetail(@PathVariable Long userId) {
        return platformService.getAdminUserDetail(userId);
    }

    @PostMapping("/users")
    public ApiModels.AdminUserItem createUser(@Valid @RequestBody ApiModels.CreateUserRequest request) {
        return platformService.createUser(request);
    }

    @PutMapping("/users/{userId}")
    public ApiModels.AdminUserItem updateUser(
            @PathVariable Long userId,
            @Valid @RequestBody ApiModels.UpdateUserRequest request
    ) {
        return platformService.updateUser(userId, request);
    }

    @PatchMapping("/users/{userId}/review")
    public ApiModels.AdminUserItem reviewUser(
            @PathVariable Long userId,
            @Valid @RequestBody ApiModels.UserReviewRequest request
    ) {
        return platformService.reviewUser(userId, request);
    }

    @PatchMapping("/users/{userId}/freeze")
    public ApiModels.AdminUserItem freezeUser(
            @PathVariable Long userId,
            @Valid @RequestBody ApiModels.FreezeRequest request
    ) {
        return platformService.freezeUser(userId, request.frozen());
    }

    @GetMapping("/teachers")
    public List<ApiModels.AdminTeacherItem> listTeachers() {
        return platformService.listTeachers();
    }

    @PostMapping("/teachers")
    public ApiModels.AdminTeacherItem createTeacher(@Valid @RequestBody ApiModels.SaveTeacherRequest request) {
        return platformService.createTeacher(request);
    }

    @PutMapping("/teachers/{teacherId}")
    public ApiModels.AdminTeacherItem updateTeacher(
            @PathVariable Long teacherId,
            @Valid @RequestBody ApiModels.SaveTeacherRequest request
    ) {
        return platformService.updateTeacher(teacherId, request);
    }

    @GetMapping("/courses/resources")
    public List<ApiModels.AdminCourseResourceItem> listCourses() {
        return platformService.listAdminCourses();
    }

    @PostMapping("/courses/resources")
    public ApiModels.AdminCourseResourceItem createCourse(@Valid @RequestBody ApiModels.SaveCourseResourceRequest request) {
        return platformService.createAdminCourse(request);
    }

    @PutMapping("/courses/resources/{courseId}")
    public ApiModels.AdminCourseResourceItem updateCourse(
            @PathVariable Long courseId,
            @Valid @RequestBody ApiModels.SaveCourseResourceRequest request
    ) {
        return platformService.updateAdminCourse(courseId, request);
    }

    @GetMapping("/questions")
    public List<ApiModels.AdminQuestionItem> listQuestions() {
        return platformService.listQuestions();
    }

    @PostMapping("/questions")
    public ApiModels.AdminQuestionItem createQuestion(@Valid @RequestBody ApiModels.SaveQuestionRequest request) {
        return platformService.createQuestion(request);
    }

    @PutMapping("/questions/{questionId}")
    public ApiModels.AdminQuestionItem updateQuestion(
            @PathVariable Long questionId,
            @Valid @RequestBody ApiModels.SaveQuestionRequest request
    ) {
        return platformService.updateQuestion(questionId, request);
    }

    @GetMapping("/exams/manage")
    public List<ApiModels.AdminExamItem> listExams() {
        return platformService.listAdminExams();
    }

    @PostMapping("/exams/manage")
    public ApiModels.AdminExamItem createExam(@Valid @RequestBody ApiModels.SaveExamRequest request) {
        return platformService.createAdminExam(request);
    }

    @PutMapping("/exams/manage/{examId}")
    public ApiModels.AdminExamItem updateExam(
            @PathVariable Long examId,
            @Valid @RequestBody ApiModels.SaveExamRequest request
    ) {
        return platformService.updateAdminExam(examId, request);
    }

    @GetMapping("/chapters")
    public List<ApiModels.AdminChapterItem> listChapters(@RequestParam(required = false) Long courseId) {
        return platformService.listAdminChapters(courseId);
    }

    @PostMapping("/chapters")
    public ApiModels.AdminChapterItem createChapter(@Valid @RequestBody ApiModels.SaveChapterRequest request) {
        return platformService.createAdminChapter(request);
    }

    @PutMapping("/chapters/{chapterId}")
    public ApiModels.AdminChapterItem updateChapter(
            @PathVariable Long chapterId,
            @Valid @RequestBody ApiModels.SaveChapterRequest request
    ) {
        return platformService.updateAdminChapter(chapterId, request);
    }

    @GetMapping("/materials")
    public List<ApiModels.AdminMaterialItem> listMaterials(@RequestParam(required = false) Long courseId) {
        return platformService.listAdminMaterials(courseId);
    }

    @GetMapping("/analytics")
    public ApiModels.AnalyticsResponse analytics() {
        return platformService.getAnalytics();
    }

    @PostMapping("/materials/upload")
    public ApiModels.AdminMaterialItem uploadMaterial(
            @RequestParam Long chapterId,
            @RequestParam("file") MultipartFile file
    ) {
        return platformService.uploadCourseMaterial(chapterId, file);
    }

    @GetMapping("/files/{fileId}/download")
    public ResponseEntity<UrlResource> downloadFile(@PathVariable Long fileId) throws Exception {
        FileEntity file = platformService.getStoredFile(fileId);
        UrlResource resource = new UrlResource(platformService.storedFilePath(file).toUri());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getName() + "\"")
                .contentType(MediaType.parseMediaType(file.getType()))
                .contentLength(file.getSize())
                .body(resource);
    }
}
