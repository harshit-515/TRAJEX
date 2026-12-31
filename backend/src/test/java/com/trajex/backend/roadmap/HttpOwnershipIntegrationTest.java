package com.trajex.backend.roadmap;

import com.trajex.backend.assessment.AssessmentAnswerRequest;
import com.trajex.backend.assessment.AssessmentService;
import com.trajex.backend.assessment.SubmitAssessmentRequest;
import com.trajex.backend.jobrole.JobRole;
import com.trajex.backend.user.User;
import com.trajex.backend.user.UserRepository;
import com.trajex.backend.security.JwtService;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
@Transactional
class HttpOwnershipIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired AssessmentService assessments;
    @Autowired RoadmapService roadmaps;
    @Autowired RoadmapRepository plans;
    @Autowired RoadmapStepRepository steps;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate db;

    private final String prefix = "http-owner-" + UUID.randomUUID() + "-";
    private String owner, other;
    private long assessment, plan, step;
    private static final String AUTH = HttpHeaders.AUTHORIZATION;

    @BeforeEach
    void prepare() throws Exception {
        Long id = db.queryForObject("SELECT id FROM job_roles WHERE code='frontend'", Long.class);
        JobRole role = em.find(JobRole.class, id);
        assertNotNull(role);
        String hash = encoder.encode(UUID.randomUUID().toString());
        User a = new User("Test Amber", prefix + "a@example.com", hash);
        User b = new User("Test Indigo", prefix + "b@example.com", hash);
        a.setTargetJobRole(role);
        b.setTargetJobRole(role);
        a = users.saveAndFlush(a);
        b = users.saveAndFlush(b);
        owner = "Bearer " + jwt.generateToken(a);
        other = "Bearer " + jwt.generateToken(b);

        // Prove that both tokens identify the intended users before testing access.
        mvc.perform(get("/api/users/me").header(AUTH, owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(a.getEmail()));
        mvc.perform(get("/api/users/me").header(AUTH, other))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(b.getEmail()));

        // Both students have valid assessments and active plans for the same role.
        assessment = preparePlan(a);
        long second = preparePlan(b);
        assertNotEquals(assessment, second);
        plan = plans.findByAssessment_Id(assessment).orElseThrow().getId();
        assertNotEquals(plan, plans.findByAssessment_Id(second).orElseThrow().getId().longValue());
        step = steps.findByRoadmap_IdOrderByStepOrderAsc(plan).stream()
                .filter(s -> s.getSkill() != null).findFirst().orElseThrow().getId();
        em.flush();
        em.clear();
    }

    private long preparePlan(User u) {
        Long id = assessments.startAssessment(u.getId()).assessmentId();
        em.flush();
        var answers = db.query("""
                SELECT aq.id, MIN(qo.id)
                FROM assessment_questions aq JOIN question_options qo
                ON qo.question_id = aq.question_id
                WHERE aq.assessment_id = ? AND qo.is_correct = false
                GROUP BY aq.id ORDER BY aq.id
                """, (rs,n) -> new AssessmentAnswerRequest(rs.getLong(1),rs.getLong(2)), id);
        assertEquals(30, answers.size());
        assessments.submitAssessment(u.getId(), id, new SubmitAssessmentRequest(answers));
        em.flush();
        roadmaps.generateRoadmap(u.getId());
        em.flush();
        return id;
    }

    @AfterTransaction
    void noRemainingAccounts() {
        assertEquals(0, db.queryForObject("SELECT count(*) FROM users WHERE email LIKE ?",
                Integer.class, prefix + "%").intValue());
    }

    private void denied(int code) {
        assertTrue(code == 403 || code == 404, "Expected 403 or 404, received " + code);
    }

    private void readOnlyByOwner(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(get(path).header(AUTH, owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$").exists());
        denied(mvc.perform(get(path).header(AUTH, other))
                .andReturn().getResponse().getStatus());
    }

    @Test void assessmentDetails() throws Exception {
        readOnlyByOwner("/api/assessments/" + assessment);
    }
    @Test void assessmentResults() throws Exception {
        readOnlyByOwner("/api/assessments/" + assessment + "/results");
    }
    @Test void skillGaps() throws Exception {
        readOnlyByOwner("/api/skill-gaps/assessment/" + assessment);
    }
    @Test void personalRoadmap() throws Exception {
        readOnlyByOwner("/api/roadmaps/" + plan);
    }
    @Test void learningSteps() throws Exception {
        readOnlyByOwner("/api/roadmaps/" + plan + "/steps");
    }
    @Test void stepResources() throws Exception {
        readOnlyByOwner("/api/roadmaps/steps/" + step + "/resources");
    }
    @Test void individualProgress() throws Exception {
        readOnlyByOwner("/api/progress/steps/" + step);
    }
    @Test void overallProgress() throws Exception {
        readOnlyByOwner("/api/progress/roadmaps/" + plan);
    }

    private String snapshot() {
        em.flush();
        em.clear();
        return db.queryForObject("SELECT to_jsonb(s)::text FROM roadmap_steps s WHERE id=?",
                String.class, step);
    }
    private void ownerUpdate(String action, String expected) throws Exception {
        mvc.perform(put("/api/progress/steps/" + step + "/" + action).header(AUTH, owner))
                .andExpect(status().isOk());
        em.flush();
        em.clear();
        assertEquals(expected, db.queryForObject("SELECT status FROM roadmap_steps WHERE id=?",
                String.class, step));
    }
    private void checkUpdate(String action, String expected) throws Exception {
        String path = "/api/progress/steps/" + step + "/" + action;
        String original = snapshot();
        assertNotNull(original);
        mvc.perform(put(path)).andExpect(status().isUnauthorized());
        assertTrue(original.equals(snapshot()), "Anonymous update changed the step");
        // Do the valid control last so the denied requests see a valid transition.
        denied(mvc.perform(put(path).header(AUTH, other)).andReturn().getResponse().getStatus());
        assertTrue(original.equals(snapshot()), "Cross-account update changed the step");
        ownerUpdate(action, expected);
    }
    @Test void onlyOwnerCanStart() throws Exception {
        checkUpdate("start", "IN_PROGRESS");
    }
    @Test void onlyOwnerCanComplete() throws Exception {
        ownerUpdate("start", "IN_PROGRESS");
        checkUpdate("complete", "COMPLETED");
    }
}