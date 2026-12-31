package com.trajex.backend.security;

import java.util.UUID;

import jakarta.persistence.EntityManager;

import com.trajex.backend.user.User;
import com.trajex.backend.user.UserRepository;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.put;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.jsonPath;

import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class AuthorizationIntegrationTest {

    // ==================================================
    // 1. Endpoint constants
    // ==================================================

    private static final String HEALTH =
            "/api/health";

    private static final String ROLES =
            "/api/roles";

    private static final String SKILLS =
            "/api/skills";

    private static final String PROFILE =
            "/api/users/me";

    // ==================================================
    // 2. Dependencies
    // ==================================================

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    // ==================================================
    // 3. Create temporary test account
    // ==================================================

    private User createStudent(String fullName) {

        String email =
                "authz-test-"
                + UUID.randomUUID()
                + "@example.com";

        String passwordHash = passwordEncoder.encode(
                UUID.randomUUID().toString()
        );

        User user = new User(
                fullName,
                email,
                passwordHash
        );

        return userRepository.saveAndFlush(user);
    }

    // ==================================================
    // 4. Generate authenticated request header
    // ==================================================

    private String bearerToken(User user) {

        return "Bearer " + jwtService.generateToken(user);
    }

    // ==================================================
    // Test 1. Public health endpoint
    // ==================================================

    @Test
    void healthEndpointShouldBePublic()
            throws Exception {

        mockMvc.perform(
                get(HEALTH)
                        .accept(MediaType.APPLICATION_JSON)
        )
        .andExpect(status().isOk());
    }

    // ==================================================
    // Test 2. Public job roles endpoint
    // ==================================================

    @Test
    void jobRolesShouldBePublic()
            throws Exception {

        mockMvc.perform(
                get(ROLES)
                        .accept(MediaType.APPLICATION_JSON)
        )
        .andExpect(status().isOk());
    }

    // ==================================================
    // Test 3. Public skills endpoint
    // ==================================================

    @Test
    void skillsShouldBePublic()
            throws Exception {

        mockMvc.perform(
                get(SKILLS)
                        .accept(MediaType.APPLICATION_JSON)
        )
        .andExpect(status().isOk());
    }

    // ==================================================
    // Test 4. Profile requires authentication
    // ==================================================

    @Test
    void profileShouldRequireAuthentication()
            throws Exception {

        mockMvc.perform(
                get(PROFILE)
                        .accept(MediaType.APPLICATION_JSON)
        )
        .andExpect(status().isUnauthorized());
    }

    // ==================================================
    // Test 5. Profile update requires authentication
    // ==================================================

    @Test
    void profileUpdateShouldRequireAuthentication()
            throws Exception {

        String body = """
                {
                    "fullName": "Test Student"
                }
                """;

        mockMvc.perform(
                put(PROFILE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(body)
        )
        .andExpect(status().isUnauthorized());
    }

    // ==================================================
    // Test 6. Student A retrieves own profile
    // ==================================================

    @Test
    void studentAShouldReceiveOwnProfile()
            throws Exception {

        User studentA = createStudent(
                "Aarav Sharma"
        );

        mockMvc.perform(
                get(PROFILE)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearerToken(studentA)
                        )
                        .accept(MediaType.APPLICATION_JSON)
        )
        .andExpect(status().isOk())

        .andExpect(
                jsonPath("$.fullName")
                        .value(studentA.getFullName())
        )

        .andExpect(
                jsonPath("$.email")
                        .value(studentA.getEmail())
        );
    }

    // ==================================================
    // Test 7. Student B retrieves own profile
    // ==================================================

    @Test
    void studentBShouldReceiveOwnProfile()
            throws Exception {

        User studentB = createStudent(
                "Ananya Verma"
        );

        mockMvc.perform(
                get(PROFILE)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearerToken(studentB)
                        )
                        .accept(MediaType.APPLICATION_JSON)
        )
        .andExpect(status().isOk())

        .andExpect(
                jsonPath("$.fullName")
                        .value(studentB.getFullName())
        )

        .andExpect(
                jsonPath("$.email")
                        .value(studentB.getEmail())
        );
    }

    // ==================================================
    // Test 8. Independent student profiles
    // ==================================================

    @Test
    void studentProfilesShouldRemainIsolated()
            throws Exception {

        User studentA = createStudent(
                "Aarav Sharma"
        );

        User studentB = createStudent(
                "Ananya Verma"
        );

        assertNotEquals(
                studentA.getId(),
                studentB.getId()
        );

        assertNotEquals(
                studentA.getEmail(),
                studentB.getEmail()
        );

        String tokenA = bearerToken(studentA);

        String tokenB = bearerToken(studentB);

        mockMvc.perform(
                get(PROFILE)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tokenA
                        )
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.email")
                        .value(studentA.getEmail())
        )
        .andExpect(
                jsonPath("$.fullName")
                        .value("Aarav Sharma")
        );

        mockMvc.perform(
                get(PROFILE)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tokenB
                        )
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.email")
                        .value(studentB.getEmail())
        )
        .andExpect(
                jsonPath("$.fullName")
                        .value("Ananya Verma")
        );

        mockMvc.perform(
                get(PROFILE)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                tokenA
                        )
        )
        .andExpect(status().isOk())
        .andExpect(
                jsonPath("$.email")
                        .value(studentA.getEmail())
        );
    }

    // ==================================================
    // Test 9. Sensitive fields excluded from profile
    // ==================================================

    @Test
    void profileShouldExcludeSensitiveFields()
            throws Exception {

        User student = createStudent(
                "TRAJEX Test Student"
        );

        mockMvc.perform(
                get(PROFILE)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearerToken(student)
                        )
                        .accept(MediaType.APPLICATION_JSON)
        )
        .andExpect(status().isOk())

        .andExpect(
                jsonPath("$.password")
                        .doesNotHaveJsonPath()
        )

        .andExpect(
                jsonPath("$.passwordHash")
                        .doesNotHaveJsonPath()
        )

        .andExpect(
                jsonPath("$.tokenVersion")
                        .doesNotHaveJsonPath()
        )

        .andExpect(
                jsonPath("$.tokenHash")
                        .doesNotHaveJsonPath()
        )

        .andExpect(
                jsonPath("$.accessToken")
                        .doesNotHaveJsonPath()
        )

        .andExpect(
                jsonPath("$.resetToken")
                        .doesNotHaveJsonPath()
        );
    }

    // ==================================================
    // Test 10. Independent profile updates
    // ==================================================

    @Test
    void updatingStudentAShouldNotChangeStudentB()
            throws Exception {

        User studentA = createStudent(
                "Aarav Sharma"
        );

        User studentB = createStudent(
                "Ananya Verma"
        );

        Long studentAId = studentA.getId();

        Long studentBId = studentB.getId();

        String studentBEmail = studentB.getEmail();

        String body = """
                {
                    "fullName": "Aarav Updated"
                }
                """;

        mockMvc.perform(
                put(PROFILE)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearerToken(studentA)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content(body)
        )
        .andExpect(status().isOk());

        entityManager.flush();

        entityManager.clear();

        User updatedStudentA = userRepository
                .findById(studentAId)
                .orElseThrow();

        User unchangedStudentB = userRepository
                .findById(studentBId)
                .orElseThrow();

        assertEquals(
                "Aarav Updated",
                updatedStudentA.getFullName()
        );

        assertEquals(
                "Ananya Verma",
                unchangedStudentB.getFullName()
        );

        assertEquals(
                studentBEmail,
                unchangedStudentB.getEmail()
        );
    }
}