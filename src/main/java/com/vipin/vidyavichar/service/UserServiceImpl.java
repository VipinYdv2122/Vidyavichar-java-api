package com.vipin.vidyavichar.service;

import com.vipin.vidyavichar.dto.UserResponse;
import com.vipin.vidyavichar.entity.User;
import com.vipin.vidyavichar.exception.ResourceNotFoundException;
import com.vipin.vidyavichar.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        return UserResponse.from(user);
    }
}
