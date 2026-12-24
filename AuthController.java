package com.courseqa.controller;

import com.courseqa.dto.AuthResponse;
import com.courseqa.dto.LoginRequest;
import com.courseqa.dto.UserSummary;
import com.courseqa.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserSummary me(Authentication authentication) {
        return authService.me(authentication);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        // The JWT is stateless. The browser deletes it; this endpoint gives the
        // frontend a consistent, authenticated logout request.
        return ResponseEntity.noContent().build();
    }
}
