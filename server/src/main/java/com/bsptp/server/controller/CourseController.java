package com.bsptp.server.controller;

import com.bsptp.server.model.ApiModels;
import com.bsptp.server.service.PlatformService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final PlatformService platformService;

    public CourseController(PlatformService platformService) {
        this.platformService = platformService;
    }

    @GetMapping
    public List<ApiModels.CourseSummary> listCourses(
            Principal principal,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type
    ) {
        return platformService.listCourses(principal != null ? principal.getName() : null, keyword, type);
    }

    @GetMapping("/{courseId}")
    public ApiModels.CourseDetail courseDetail(@PathVariable Long courseId, Principal principal) {
        return platformService.getCourseDetail(courseId, principal != null ? principal.getName() : null);
    }

    @PostMapping("/{courseId}/enroll")
    public ApiModels.CourseDetail enroll(@PathVariable Long courseId, Principal principal) {
        return platformService.enrollCourse(courseId, principal.getName());
    }

    @PutMapping("/{courseId}/progress")
    public ApiModels.CourseDetail updateProgress(
            @PathVariable Long courseId,
            @Valid @RequestBody ApiModels.ProgressUpdateRequest request,
            Principal principal
    ) {
        return platformService.updateProgress(courseId, principal.getName(), request.progress());
    }

    @PostMapping("/{courseId}/notes")
    public List<ApiModels.NoteItem> addNote(
            @PathVariable Long courseId,
            @Valid @RequestBody ApiModels.NoteRequest request,
            Principal principal
    ) {
        return platformService.addNote(courseId, principal.getName(), request);
    }

    @PostMapping("/{courseId}/comments")
    public List<ApiModels.CommentItem> addComment(
            @PathVariable Long courseId,
            @Valid @RequestBody ApiModels.CommentRequest request,
            Principal principal
    ) {
        return platformService.addComment(courseId, principal.getName(), request);
    }
}
