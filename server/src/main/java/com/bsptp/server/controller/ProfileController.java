package com.bsptp.server.controller;

import com.bsptp.server.model.ApiModels;
import com.bsptp.server.service.PlatformService;
import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final PlatformService platformService;

    public ProfileController(PlatformService platformService) {
        this.platformService = platformService;
    }

    @GetMapping("/summary")
    public ApiModels.HomeStats summary(Principal principal) {
        return platformService.profileSummary(principal.getName());
    }
}
