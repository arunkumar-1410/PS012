package com.klu.auth_service.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.klu.auth_service.dto.RegisterRequest;
import com.klu.auth_service.dto.UserResponse;
import com.klu.auth_service.entity.User;
import com.klu.auth_service.service.UserService;

import jakarta.annotation.PostConstruct;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth/teachers")
@Validated
@ConditionalOnProperty(name = "teacher.provisioning.enabled", havingValue = "true")
public class TeacherProvisioningController {

    private final UserService userService;
    private final String provisioningKey;

    public TeacherProvisioningController(
            UserService userService,
            @Value("${teacher.provisioning.key:}") String provisioningKey) {
        this.userService = userService;
        this.provisioningKey = provisioningKey;
    }

    @PostConstruct
    void validateConfiguration() {
        if (!StringUtils.hasText(provisioningKey)) {
            throw new IllegalStateException(
                    "Teacher provisioning requires TEACHER_PROVISIONING_KEY");
        }
    }

    @PostMapping("/provision")
    public ResponseEntity<UserResponse> provision(
            @RequestHeader(name = "X-Teacher-Provisioning-Key", required = false) String suppliedKey,
            @Valid @RequestBody RegisterRequest request) {
        if (!matchesProvisioningKey(suppliedKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword());
        User savedUser = userService.registerTeacher(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(savedUser));
    }

    private boolean matchesProvisioningKey(String suppliedKey) {
        return suppliedKey != null && MessageDigest.isEqual(
                provisioningKey.getBytes(StandardCharsets.UTF_8),
                suppliedKey.getBytes(StandardCharsets.UTF_8));
    }
}
