package com.bsptp.server.controller;

import com.bsptp.server.model.ApiModels;
import com.bsptp.server.security.JwtService;
import com.bsptp.server.service.PlatformService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final PlatformService platformService;
    private final JwtService jwtService;

    public AuthController(PlatformService platformService, JwtService jwtService) {
        this.platformService = platformService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ApiModels.UserProfile register(@Valid @RequestBody ApiModels.RegisterRequest request) {
        return platformService.register(request);
    }

    @PostMapping("/login")
    public ApiModels.AuthResponse login(@Valid @RequestBody ApiModels.LoginRequest request) {
        ApiModels.AuthResponse response = platformService.login(request);
        String token = jwtService.generateToken(response.user().id(), response.user().username(), response.user().role());
        return new ApiModels.AuthResponse(token, response.user());
    }

    @GetMapping("/me")
    public ApiModels.UserProfile me(Principal principal) {
        return platformService.getProfile(principal.getName());
    }
}
