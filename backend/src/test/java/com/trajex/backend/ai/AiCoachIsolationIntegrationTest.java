package com.trajex.backend.ai;

import com.trajex.backend.assessment.*;
import com.trajex.backend.jobrole.JobRole;
import com.trajex.backend.roadmap.RoadmapService;
import com.trajex.backend.user.User;
import com.trajex.backend.user.UserRepository;
import jakarta.persistence.EntityManager;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest
@Transactional
class AiCoachIsolationIntegrationTest {
    @MockitoBean(name = "geminiRestClient", enforceOverride = true)
    RestClient disabledProvider;

    @Autowired AiContextService contexts;
    @Autowired AiPromptService prompts;
    @Autowired AssessmentService assessments;
    @Autowired RoadmapService roadmaps;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;

    private User a, b;
    private String hash;
    private JobRole role;
    private final String prefix = "ai-test-" + UUID.randomUUID() + "-";
    private final List<String> sent = new ArrayList<>();
    private final List<String> bodies = new ArrayList<>();
    private MockRestServiceServer server;
    private AiCoachController controller;
    private AiRateLimitService limits;

    private User student(String label) {
        User u = new User("Student " + label, prefix + label + "@example.com", hash);
        u.setTargetJobRole(role);
        return users.saveAndFlush(u);
    }

    private void submit(User user, boolean correct) {
        Long id = assessments.startAssessment(user.getId()).assessmentId();
        em.flush();
        var answers = db.query("""
                SELECT aq.id, MIN(qo.id)
                FROM assessment_questions aq
                JOIN question_options qo ON qo.question_id = aq.question_id
                WHERE aq.assessment_id = ? AND qo.is_correct = ?
                GROUP BY aq.id ORDER BY aq.id
                """, (rs, row) -> new AssessmentAnswerRequest(
                        rs.getLong(1), rs.getLong(2)), id, correct);
        assertEquals(30, answers.size());
        assessments.submitAssessment(user.getId(), id, new SubmitAssessmentRequest(answers));
        em.flush();
    }

    @BeforeEach
    void prepare() {
        // This client has no credentials. Its request factory is an in-memory mock.
        var builder = RestClient.builder().baseUrl("https://coach.invalid");
        server = MockRestServiceServer.bindTo(builder).build();
        var config = mock(AiConfig.AiProperties.class, RETURNS_DEEP_STUBS);
        when(config.coach().enabled()).thenReturn(true);
        when(config.coach().maxMessageLength()).thenReturn(1000);
        when(config.coach().maxSuggestedQuestions()).thenReturn(3);
        when(config.coach().maxRecommendations()).thenReturn(3);
        when(config.gemini().apiKey()).thenReturn("offline-placeholder");
        when(config.gemini().apiVersion()).thenReturn("v1");
        when(config.gemini().model()).thenReturn("offline");
        var coach = new AiCoachService(builder.build(), config, contexts, prompts, json);
        limits = mock(AiRateLimitService.class);
        controller = new AiCoachController(coach, limits);
        hash = encoder.encode(UUID.randomUUID().toString());
        role = em.find(JobRole.class, db.queryForObject(
                "SELECT id FROM job_roles WHERE code='frontend'", Long.class));
        assertNotNull(role);
        a = student("Amber");
        b = student("Indigo");
        submit(a, true);
        submit(b, false);
        em.clear();
    }

    @AfterEach
    void verifyOffline() {
        server.verify();
        verifyNoInteractions(disabledProvider);
    }

    @AfterTransaction
    void verifyCleanup() {
        assertEquals(0, db.queryForObject(
                "SELECT count(*) FROM users WHERE email LIKE ?",
                Integer.class, prefix + "%").intValue());
    }

    private AiContextService.AiContext context(User user) {
        return contexts.buildContext(user.getId());
    }

    private AiCoachRequest question(String message) {
        return json.convertValue(Map.of("message", message), AiCoachRequest.class);
    }

    private Jwt principal(String subject) {
        return Jwt.withTokenValue("synthetic").header("alg", "HS256")
                .subject(subject).build();
    }

    private void expectReply(String reply) {
        String generated = json.writeValueAsString(Map.of("reply", reply,
                "recommendations", List.of("Practice"),
                "suggestedQuestions", List.of("What is next?")));
        String response = json.writeValueAsString(Map.of("candidates", List.of(
                Map.of("finishReason", "STOP", "content",
                        Map.of("parts", List.of(Map.of("text", generated)))))));
        server.expect(request -> {
            assertEquals("coach.invalid", request.getURI().getHost());
            assertEquals("POST", request.getMethod().name());
            String body = ((MockClientHttpRequest) request).getBodyAsString();
            bodies.add(body);
            String prompt = json.readTree(body).path("contents").get(0)
                    .path("parts").get(0).path("text").stringValue();
            assertNotNull(prompt);
            sent.add(prompt);
        }).andRespond(withSuccess(response, MediaType.APPLICATION_JSON));
    }

    private String ask(User user, String message, String reply) {
        var response = controller.askCoach(principal(user.getId().toString()), question(message));
        assertEquals(200, response.getStatusCode().value());
        assertTrue(String.valueOf(response.getHeaders().getCacheControl()).contains("no-store"));
        String result = json.writeValueAsString(response.getBody());
        assertTrue(result.contains(reply));
        return result;
    }

    @Test void noPrincipalStopsBeforeProvider() {
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.askCoach(null, question("What should I study?")));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(limits);
    }

    @Test void invalidSubjectStopsBeforeProvider() {
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.askCoach(principal("0"), question("What should I study?")));
        assertEquals(401, ex.getStatusCode().value());
        verifyNoInteractions(limits);
    }

    @Test void perfectStudentContextIsIsolated() {
        var c = context(a);
        assertTrue(c.personalized());
        assertEquals(100.0, c.overallAssessmentScore().doubleValue(), 0.001);
        assertEquals(100.0, c.jobReadinessPercentage().doubleValue(), 0.001);
        assertEquals("JOB_READY", c.readinessLevel());
        assertEquals(10, c.skills().size());
        c.skills().forEach(s -> assertEquals(100.0, s.achievedScore().doubleValue(), 0.001));
    }

    @Test void beginnerContextIsIsolated() {
        var c = context(b);
        assertTrue(c.personalized());
        assertEquals(0.0, c.overallAssessmentScore().doubleValue(), 0.001);
        assertEquals(0.0, c.jobReadinessPercentage().doubleValue(), 0.001);
        assertEquals("BEGINNER", c.readinessLevel());
        assertEquals(10, c.skills().size());
        c.skills().forEach(s -> assertEquals(0.0, s.achievedScore().doubleValue(), 0.001));
    }

    @Test void newStudentDoesNotInheritContext() {
        assertTrue(context(a).personalized());
        role = em.find(JobRole.class, role.getId());
        var c = context(student("Jade"));
        assertFalse(c.personalized());
        assertNull(c.overallAssessmentScore());
        assertNull(c.jobReadinessPercentage());
        assertTrue(c.skills().isEmpty());
        assertNull(c.roadmap());
    }

    @Test void onlyRoadmapOwnerGetsLearningPlan() {
        roadmaps.generateRoadmap(b.getId());
        em.flush();
        em.clear();
        var plan = context(b).roadmap();
        assertNotNull(plan);
        assertTrue(plan.totalSteps() > 1);
        assertNull(context(a).roadmap());
    }

    @Test void bothStudentsKeepSeparateRoadmaps() {
        roadmaps.generateRoadmap(a.getId());
        roadmaps.generateRoadmap(b.getId());
        em.flush();
        em.clear();
        assertEquals(1, context(a).roadmap().totalSteps().intValue());
        assertTrue(context(b).roadmap().totalSteps() > 1);
        assertEquals(1, context(a).roadmap().totalSteps().intValue());
    }

    @Test void identicalQuestionUsesAuthenticatedContext() {
        String q = "What skill should I practice next?";
        expectReply("AMBER_REPLY");
        expectReply("INDIGO_REPLY");
        String first = ask(a, q, "AMBER_REPLY");
        String second = ask(b, q, "INDIGO_REPLY");
        verify(limits).checkRateLimit(a.getId());
        verify(limits).checkRateLimit(b.getId());
        assertEquals(2, sent.size());
        assertNotEquals(sent.get(0), sent.get(1));
        assertEquals(prompts.buildPrompt(question(q), context(a)).userPrompt(), sent.get(0));
        assertEquals(prompts.buildPrompt(question(q), context(b)).userPrompt(), sent.get(1));
        assertFalse(first.contains("INDIGO_REPLY"));
        assertFalse(second.contains("AMBER_REPLY"));
    }

    @Test void alternatingStudentsDoNotShareMessages() {
        expectReply("FIRST_REPLY");
        expectReply("SECOND_REPLY");
        expectReply("THIRD_REPLY");
        ask(a, "Help me plan AmberTask731", "FIRST_REPLY");
        ask(b, "Help me plan IndigoTask842", "SECOND_REPLY");
        ask(a, "Help me plan AmberTask953", "THIRD_REPLY");
        assertEquals(3, sent.size());
        assertTrue(sent.get(0).contains("AmberTask731"));
        assertTrue(sent.get(1).contains("IndigoTask842"));
        assertTrue(sent.get(2).contains("AmberTask953"));
        assertFalse(bodies.get(1).contains("AmberTask731"));
        assertFalse(bodies.get(2).contains("IndigoTask842"));
        assertFalse(bodies.get(2).contains("SECOND_REPLY"));
    }

    @Test void providerPayloadOmitsAccountSecrets() {
        expectReply("LOCAL_REPLY");
        String result = ask(b, "Can you suggest a practice plan?", "LOCAL_REPLY");
        assertEquals(1, bodies.size());
        for (String text : List.of(bodies.get(0), result)) {
            assertFalse(text.contains(prefix), "Test email leaked");
            assertFalse(text.contains(hash), "Password hash leaked");
            assertFalse(text.contains("offline-placeholder"), "Test key leaked");
        }
    }
}