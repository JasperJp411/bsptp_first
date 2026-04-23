package com.bsptp.server.controller;

import com.bsptp.server.model.ApiModels;
import com.bsptp.server.service.PlatformService;
import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/portal")
public class PortalController {

    private final PlatformService platformService;

    public PortalController(PlatformService platformService) {
        this.platformService = platformService;
    }

    @GetMapping("/home")
    public ApiModels.HomeResponse home(Principal principal) {
        return platformService.getHome(principal != null ? principal.getName() : null);
    }
}
