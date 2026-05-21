package com.github.houbb.sensitive.word.server.controller;

import com.github.houbb.sensitive.word.server.auth.AuthService;
import com.github.houbb.sensitive.word.server.auth.AuthSupport;
import com.github.houbb.sensitive.word.server.common.ApiResponse;
import com.github.houbb.sensitive.word.server.common.UserRole;
import com.github.houbb.sensitive.word.server.dto.auth.AuthRequest;
import com.github.houbb.sensitive.word.server.dto.auth.AuthResponse;
import com.github.houbb.sensitive.word.server.dto.auth.UserAccountResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    private final AuthService authService;
    private final AuthSupport authSupport;

    public AdminAuthController(AuthService authService, AuthSupport authSupport) {
        this.authService = authService;
        this.authSupport = authSupport;
    }

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@RequestBody AuthRequest request) {
        return ApiResponse.ok(authService.register(request, UserRole.ADMIN));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@RequestBody AuthRequest request) {
        return ApiResponse.ok(authService.login(request, UserRole.ADMIN));
    }

    @GetMapping("/me")
    public ApiResponse<UserAccountResponse> me() {
        return ApiResponse.ok(authService.currentUser(authSupport.requireAdmin(), UserRole.ADMIN));
    }
}
