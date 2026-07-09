package com.officequeue.controller;

import com.officequeue.dto.AuthResponse;
import com.officequeue.dto.LoginRequest;
import com.officequeue.dto.RegisterRequest;
import com.officequeue.model.User;
import com.officequeue.security.JwtUtil;
import com.officequeue.security.SecurityUtils;
import com.officequeue.service.AuthService;
import com.officequeue.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final EnrollmentService enrollmentService;
    private final JwtUtil jwtUtil;

    public AuthController(AuthService authService, EnrollmentService enrollmentService, JwtUtil jwtUtil) {
        this.authService = authService;
        this.enrollmentService = enrollmentService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public AuthResponse me() {
        User user = enrollmentService.reload(SecurityUtils.currentUser());
        String token = jwtUtil.generateToken(user.getId(), user.getEmail());
        return new AuthResponse(token, user.getId(), user.getEmail(), user.getDisplayName(), user.getEnrollments());
    }
}
