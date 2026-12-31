package com.trajex.backend.auth;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import com.trajex.backend.security.JwtService;
import com.trajex.backend.user.User;
import com.trajex.backend.user.UserRepository;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final String dummyPasswordHash;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dummyPasswordHash = passwordEncoder.encode(
                UUID.randomUUID().toString()
        );
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String fullName = request.fullName().strip();
        String email = request.email().strip().toLowerCase(Locale.ROOT);

        if (fullName.length() < 2) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Full name must contain at least 2 characters"
            );
        }

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }

        String hashedPassword = passwordEncoder.encode(
                request.password()
        );

        User user = new User(
                fullName,
                email,
                hashedPassword
        );

        try {
            User savedUser = userRepository.saveAndFlush(user);

            return AuthResponse.registrationSuccess(savedUser);

        } catch (DataIntegrityViolationException ex) {

            if (ex.getCause() instanceof ConstraintViolationException cause
                    && "uq_users_email".equals(cause.getConstraintName())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Email is already registered"
                );
            }

            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        Optional<User> optionalUser = userRepository.findByEmail(email);

                String passwordHash = dummyPasswordHash;

        if (optionalUser.isPresent()) {

            User existingUser = optionalUser.get();

            String storedHash = existingUser.getPasswordHash();

            if (storedHash != null) {
                passwordHash = storedHash;
            }
        }

        boolean passwordMatches = passwordEncoder.matches(
                request.password(),
                passwordHash
        );

        if (optionalUser.isEmpty() || !passwordMatches) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
            );
        }

        User user = optionalUser.get();

        if (!user.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
            );
        }

        String accessToken = jwtService.generateToken(user);

        return AuthResponse.loginSuccess(
                user,
                accessToken,
                jwtService.getExpirationSeconds()
        );
    }
}