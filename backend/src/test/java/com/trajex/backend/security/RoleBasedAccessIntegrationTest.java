package com.trajex.backend.security;

import java.util.Map;
import java.util.UUID;

import com.trajex.backend.user.User;
import com.trajex.backend.user.UserRepository;
import com.trajex.backend.security.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.jsonPath;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
@Import(RoleBasedAccessIntegrationTest.AdminTestController.class)
class RoleBasedAccessIntegrationTest {

    // ==================================================
    // 1. Test endpoints
    // ==================================================

    private static final String ADMIN_ENDPOINT =
            "/api/admin/rbac-test";

    private static final String PROFILE_ENDPOINT =
            "/api/users/me";

    // ==================================================
    // 2. Test dependencies
    // ==================================================

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String userToken;

    private String adminToken;

    // ==================================================
    // 3. Temporary admin controller
    // ==================================================

    @TestComponent
    @RestController
    static class AdminTestController {

        @GetMapping(ADMIN_ENDPOINT)
        public Map<String, String> getAdminResource() {

            return Map.of(
                    "message",
                    "Admin access granted"
            );
        }

        @PostMapping(ADMIN_ENDPOINT)
        public Map<String, String> createAdminResource() {

            return Map.of(
                    "message",
                    "Admin operation successful"
            );
        }
    }

    // ==================================================
    // 4. Create temporary test accounts
    // ==================================================

    @BeforeEach
    void setUp() {

        String passwordHash = passwordEncoder.encode(
                UUID.randomUUID().toString()
        );

        User regularUser = new User(
                "TRAJEX Test Student",
                "rbac-test-user-" + UUID.randomUUID()
                        + "@example.com",
                passwordHash
        );

        User administrator = new User(
                "TRAJEX Test Administrator",
                "rbac-test-admin-" + UUID.randomUUID()
                        + "@example.com",
                passwordHash
        );

        ReflectionTestUtils.setField(
                administrator,
                "role",
                User.Role.ADMIN
        );

        regularUser =
                userRepository.saveAndFlush(regularUser);

        administrator =
                userRepository.saveAndFlush(administrator);

        userToken =
                jwtService.generateToken(regularUser);

        adminToken =
                jwtService.generateToken(administrator);
    }

    // ==================================================
    // TEST 1 - Anonymous GET request
    // ==================================================

    @Test
    void anonymousCannotAccessAdminEndpoint()
            throws Exception {

        mockMvc.perform(
                get(ADMIN_ENDPOINT)
        )
        .andExpect(status().isUnauthorized());
    }

    // ==================================================
    // TEST 2 - Regular user GET request
    // ==================================================

    @Test
    void regularUserCannotAccessAdminEndpoint()
            throws Exception {

        mockMvc.perform(
                get(ADMIN_ENDPOINT)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + userToken
                        )
        )
        .andExpect(status().isForbidden());
    }

    // ==================================================
    // TEST 3 - Administrator GET request
    // ==================================================

    @Test
    void administratorCanAccessAdminEndpoint()
            throws Exception {

        mockMvc.perform(
                get(ADMIN_ENDPOINT)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + adminToken
                        )
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.message")
                        .value("Admin access granted")
        );
    }

    // ==================================================
    // TEST 4 - Anonymous POST request
    // ==================================================

    @Test
    void anonymousCannotPerformAdminOperation()
            throws Exception {

        mockMvc.perform(
                post(ADMIN_ENDPOINT)
        )
        .andExpect(status().isUnauthorized());
    }

    // ==================================================
    // TEST 5 - Regular user POST request
    // ==================================================

    @Test
    void regularUserCannotPerformAdminOperation()
            throws Exception {

        mockMvc.perform(
                post(ADMIN_ENDPOINT)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + userToken
                        )
        )
        .andExpect(status().isForbidden());
    }

    // ==================================================
    // TEST 6 - Administrator POST request
    // ==================================================

    @Test
    void administratorCanPerformAdminOperation()
            throws Exception {

        mockMvc.perform(
                post(ADMIN_ENDPOINT)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + adminToken
                        )
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.message")
                        .value("Admin operation successful")
        );
    }

    // ==================================================
    // TEST 7 - Regular user profile access
    // ==================================================

    @Test
    void regularUserCanAccessOwnProfile()
            throws Exception {

        mockMvc.perform(
                get(PROFILE_ENDPOINT)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + userToken
                        )
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.fullName")
                        .value("TRAJEX Test Student")
        );
    }

    // ==================================================
    // TEST 8 - Administrator profile access
    // ==================================================

    @Test
    void administratorCanAccessOwnProfile()
            throws Exception {

        mockMvc.perform(
                get(PROFILE_ENDPOINT)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + adminToken
                        )
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.fullName")
                        .value("TRAJEX Test Administrator")
        );
    }

    // ==================================================
    // TEST 9 - Regular user role verification
    // ==================================================

    @Test
    void regularUserHasUserRole()
            throws Exception {

        mockMvc.perform(
                get(PROFILE_ENDPOINT)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + userToken
                        )
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.role").value("USER")
        );
    }

    // ==================================================
    // TEST 10 - Administrator role verification
    // ==================================================

    @Test
    void administratorHasAdminRole()
            throws Exception {

        mockMvc.perform(
                get(PROFILE_ENDPOINT)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + adminToken
                        )
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.role").value("ADMIN")
        );
    }
}