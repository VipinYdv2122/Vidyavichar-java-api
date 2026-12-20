package com.vipin.vidyavichar.controller;

import com.vipin.vidyavichar.dto.AuthResponse;
import com.vipin.vidyavichar.dto.LoginRequest;
import com.vipin.vidyavichar.dto.RegisterRequest;
import com.vipin.vidyavichar.dto.UserResponse;
import com.vipin.vidyavichar.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public endpoints for account registration and JWT login.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Register accounts and obtain JWT bearer tokens")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new student or teacher account")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse created = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate credentials and return a JWT token")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
