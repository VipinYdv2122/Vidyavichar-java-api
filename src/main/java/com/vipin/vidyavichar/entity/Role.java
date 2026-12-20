package com.vipin.vidyavichar.entity;

/**
 * Application roles used for authorization checks.
 * Spring Security prefixes these with {@code ROLE_} when building GrantedAuthorities.
 */
public enum Role {
    STUDENT,
    TEACHER
}
