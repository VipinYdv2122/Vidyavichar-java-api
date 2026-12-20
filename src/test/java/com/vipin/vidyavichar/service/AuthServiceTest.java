package com.vipin.vidyavichar.service;

import com.vipin.vidyavichar.dto.AuthResponse;
import com.vipin.vidyavichar.dto.LoginRequest;
import com.vipin.vidyavichar.dto.RegisterRequest;
import com.vipin.vidyavichar.dto.UserResponse;
import com.vipin.vidyavichar.entity.Role;
import com.vipin.vidyavichar.entity.User;
import com.vipin.vidyavichar.exception.DuplicateEmailException;
import com.vipin.vidyavichar.repository.UserRepository;
import com.vipin.vidyavichar.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void register_hashesPasswordAndSavesNormalizedEmail() {
        RegisterRequest request = new RegisterRequest("Asha Rao", "Asha@Example.com", "Passw0rd!", Role.STUDENT);
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Passw0rd!")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });

        UserResponse response = authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("bcrypt-hash", captor.getValue().getPasswordHash());
        assertNotEquals("Passw0rd!", captor.getValue().getPasswordHash());
        assertEquals("asha@example.com", captor.getValue().getEmail());
        assertEquals(1L, response.id());
        assertEquals(Role.STUDENT, response.role());
    }

    @Test
    void register_duplicateEmail_throwsConflictException() {
        RegisterRequest request = new RegisterRequest("Asha Rao", "asha@example.com", "Passw0rd!", Role.STUDENT);
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_validCredentials_returnsTokenAndUser() {
        LoginRequest request = new LoginRequest("asha@example.com", "Passw0rd!");
        User user = new User("Asha Rao", "asha@example.com", "bcrypt-hash", Role.STUDENT);
        ReflectionTestUtils.setField(user, "id", 1L);

        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("signed.jwt.token");
        when(jwtService.getExpirationMs()).thenReturn(3_600_000L);

        AuthResponse response = authService.login(request);

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        assertEquals("signed.jwt.token", response.token());
        assertEquals("Bearer", response.tokenType());
        assertEquals(3_600_000L, response.expiresInMs());
        assertEquals("asha@example.com", response.user().email());
    }

    @Test
    void login_badCredentials_propagatesAuthenticationException() {
        LoginRequest request = new LoginRequest("asha@example.com", "WrongPass!");
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () -> authService.login(request));
        verify(jwtService, never()).generateToken(any());
    }
}
