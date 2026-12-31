package com.trajex.backend.user;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(
            @AuthenticationPrincipal Jwt jwt) {

        UserResponse response = userService.getCurrentUser(
                jwt.getSubject()
        );

        return ResponseEntity.ok(response);
    }

    @PutMapping("/me")
    public ResponseEntity<UserResponse> updateCurrentUser(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateUserRequest request) {

        UserResponse response = userService.updateCurrentUser(
                jwt.getSubject(),
                request
        );

        return ResponseEntity.ok(response);
    }

    @PutMapping("/me/target-role")
    public ResponseEntity<UserResponse> updateTargetRole(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateTargetRoleRequest request) {

        UserResponse response = userService.updateTargetRole(
                jwt.getSubject(),
                request
        );

        return ResponseEntity.ok(response);
    }
}