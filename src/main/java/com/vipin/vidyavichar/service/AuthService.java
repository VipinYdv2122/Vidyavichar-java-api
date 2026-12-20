package com.vipin.vidyavichar.service;

import com.vipin.vidyavichar.dto.AuthResponse;
import com.vipin.vidyavichar.dto.LoginRequest;
import com.vipin.vidyavichar.dto.RegisterRequest;
import com.vipin.vidyavichar.dto.UserResponse;

/**
 * Handles user registration and JWT-based authentication.
 */
public interface AuthService {

    /**
     * Registers a new student or teacher account with a BCrypt-hashed password.
     *
     * @param request validated registration payload
     * @return safe user profile without password hash
     * @throws com.vipin.vidyavichar.exception.DuplicateEmailException if the email is already registered
     */
    UserResponse register(RegisterRequest request);

    /**
     * Authenticates a user by email and password and issues a signed JWT.
     *
     * @param request validated login credentials
     * @return JWT token metadata and user profile
     */
    AuthResponse login(LoginRequest request);
}
