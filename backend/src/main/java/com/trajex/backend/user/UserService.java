package com.trajex.backend.user;

import com.trajex.backend.jobrole.JobRole;
import com.trajex.backend.jobrole.JobRoleRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final JobRoleRepository jobRoleRepository;

    public UserService(
            UserRepository userRepository,
            JobRoleRepository jobRoleRepository) {

        this.userRepository = userRepository;
        this.jobRoleRepository = jobRoleRepository;
    }

    private User getAuthenticatedUser(String subject) {

        Long userId;

        try {
            userId = Long.valueOf(subject);
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid authentication token"
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User account not found"
                ));

        if (!user.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User account is disabled"
            );
        }

        return user;
    }

    public UserResponse getCurrentUser(String subject) {

        User user = getAuthenticatedUser(subject);

        return UserResponse.fromEntity(user);
    }

    @Transactional
    public UserResponse updateCurrentUser(
            String subject,
            UpdateUserRequest request) {

        User user = getAuthenticatedUser(subject);

        user.setFullName(request.fullName());

        User updatedUser = userRepository.saveAndFlush(user);

        return UserResponse.fromEntity(updatedUser);
    }

    @Transactional
    public UserResponse updateTargetRole(
            String subject,
            UpdateTargetRoleRequest request) {

        User user = getAuthenticatedUser(subject);

        JobRole jobRole = jobRoleRepository.findById(request.jobRoleId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Job role not found"
                ));

        user.setTargetJobRole(jobRole);

        User updatedUser = userRepository.saveAndFlush(user);

        return UserResponse.fromEntity(updatedUser);
    }
}