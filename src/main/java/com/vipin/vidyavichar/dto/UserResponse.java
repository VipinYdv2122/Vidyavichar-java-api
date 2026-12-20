package com.vipin.vidyavichar.dto;

import com.vipin.vidyavichar.entity.Role;
import com.vipin.vidyavichar.entity.User;

/**
 * Safe public representation of a user (never exposes {@code passwordHash}).
 */
public record UserResponse(
        Long id,
        String name,
        String email,
        Role role
) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
