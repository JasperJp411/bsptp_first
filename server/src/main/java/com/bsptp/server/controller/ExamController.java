package com.bsptp.server.controller;

import com.bsptp.server.model.ApiModels;
import com.bsptp.server.service.PlatformService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/exams")
public class ExamController {

    private final PlatformService platformService;

    public ExamController(PlatformService platformService) {
        this.platformService = platformService;
    }

    @GetMapping("/overview")
    public ApiModels.ExamOverviewResponse overview(Principal principal) {
        return platformService.getExamOverview(principal.getName());
    }

    @GetMapping("/{examId}")
    public ApiModels.ExamDetail getExam(@PathVariable Long examId, Principal principal) {
        return platformService.getExam(examId, principal != null ? principal.getName() : null);
    }

    @PostMapping("/{examId}/submit")
    public ApiModels.ExamSubmitResponse submitExam(
            @PathVariable Long examId,
            @Valid @RequestBody ApiModels.ExamSubmitRequest request,
            Principal principal
    ) {
        return platformService.submitExam(examId, principal.getName(), request);
    }
}
