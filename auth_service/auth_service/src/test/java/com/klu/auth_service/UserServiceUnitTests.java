package com.klu.auth_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.klu.auth_service.entity.User;
import com.klu.auth_service.repository.UserRepository;
import com.klu.auth_service.service.UserService;

@ExtendWith(MockitoExtension.class)
class UserServiceUnitTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void registrationNormalizesEmailHashesPasswordAndForcesStudentRole() {
        User request = user("  STUDENT@example.com ", "plain-password", "ADMIN");
        when(userRepository.findByEmail("student@example.com")).thenReturn(null);
        when(passwordEncoder.encode("plain-password")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User saved = userService.registerUser(request);

        assertSame(request, saved);
        assertEquals("student@example.com", saved.getEmail());
        assertEquals("bcrypt-hash", saved.getPassword());
        assertEquals("STUDENT", saved.getRole());
        verify(userRepository).save(request);
    }

    @Test
    void trustedTeacherRegistrationAssignsTeacherRole() {
        User request = user("teacher@example.com", "plain-password", "STUDENT");
        when(userRepository.findByEmail("teacher@example.com")).thenReturn(null);
        when(passwordEncoder.encode("plain-password")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User saved = userService.registerTeacher(request);

        assertEquals("TEACHER", saved.getRole());
        assertEquals("bcrypt-hash", saved.getPassword());
    }

    @Test
    void duplicateEmailIsRejectedBeforePasswordHashingOrSaving() {
        User request = user("person@example.com", "plain-password", null);
        when(userRepository.findByEmail("person@example.com")).thenReturn(new User());

        assertThrows(IllegalArgumentException.class, () -> userService.registerUser(request));

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void authenticationNormalizesEmailAndChecksPassword() {
        User existing = user("person@example.com", "bcrypt-hash", "STUDENT");
        when(userRepository.findByEmail("person@example.com")).thenReturn(existing);
        when(passwordEncoder.matches("plain-password", "bcrypt-hash")).thenReturn(true);

        User authenticated = userService.authenticateUser(" PERSON@example.com ", "plain-password");

        assertSame(existing, authenticated);
        verify(passwordEncoder).matches("plain-password", "bcrypt-hash");
    }

    @Test
    void invalidPasswordIsRejected() {
        User existing = user("person@example.com", "bcrypt-hash", "STUDENT");
        when(userRepository.findByEmail("person@example.com")).thenReturn(existing);
        when(passwordEncoder.matches("wrong-password", "bcrypt-hash")).thenReturn(false);

        assertThrows(
                BadCredentialsException.class,
                () -> userService.authenticateUser("person@example.com", "wrong-password"));
    }

    private static User user(String email, String password, String role) {
        User user = new User();
        user.setEmail(email);
        user.setPassword(password);
        user.setRole(role);
        return user;
    }
}
