package com.vipin.vidyavichar.service;

import com.vipin.vidyavichar.dto.UserResponse;

/**
 * Provides read access to user profiles.
 */
public interface UserService {

    /**
     * Returns the profile of the specified user.
     *
     * @param userId ID of the user to look up
     * @return public user representation
     * @throws com.vipin.vidyavichar.exception.ResourceNotFoundException if no user exists with that ID
     */
    UserResponse getProfile(Long userId);
}
