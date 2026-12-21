package com.krikbuzz;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.config.AdminInitializer;
import com.krikbuzz.entity.Role;
import com.krikbuzz.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import com.krikbuzz.scheduler.MatchScheduler;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.entity.MatchStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth;MODE=PostgreSQL",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "admin.email=admin@example.test", "admin.password=TestOnlyAdmin123"
})
@AutoConfigureMockMvc
@Transactional
class AuthIntegrationTest {
    private static final String SIMULATE = "/api/matches/demo/simulate";
    private static final String SIGNUP = """
            {"name":"Fan","email":"Fan@example.test","password":"FanPass123","role":"ADMIN"}
            """;

    @MockitoBean MatchScheduler scheduler;
    @Autowired BallRepository balls;
    @Autowired MatchRepository matches;

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired AdminInitializer initializer;
    @Autowired PasswordEncoder encoder;

    private String request(String route, String body, int expected) throws Exception {
        return mvc.perform(post("/api/auth/" + route).contentType("application/json").content(body))
                .andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
    }

    private String token(String response, String role) throws Exception {
        JsonNode data = json.readTree(response);
        assertEquals(role, data.at("/user/role").asText());
        assertFalse(data.get("user").has("password"));
        assertFalse(data.path("token").asText().isBlank());
        return data.get("token").asText();
    }

    @Test
    void signupAlwaysCreatesFanAndRejectsDuplicate() throws Exception {
        token(request("signup", SIGNUP, 200), "FAN");
        var fan = users.findByEmail("fan@example.test").orElseThrow();
        assertEquals(Role.FAN, fan.getRole());
        assertTrue(encoder.matches("FanPass123", fan.getPassword()));
        request("signup", SIGNUP.replace("Fan@", "fan@"), 409);
    }

    @Test
    void rejectsInvalidInputAndCredentials() throws Exception {
        request("signup", "{}", 400);
        request("signup", SIGNUP.replace("FanPass123", "short"), 400);
        request("signup", SIGNUP.replace("Fan@example.test", "invalid"), 400);
        request("login", """
                {"email":"missing@example.test","password":"FanPass123"}
                """, 401);
        request("login", """
                {"email":"admin@example.test","password":"WrongPass123"}
                """, 401);
    }

    @Test
    void simulationRejectsAnonymousInvalidTokenAndFan() throws Exception {
        mvc.perform(post(SIMULATE)).andExpect(status().isUnauthorized());
        mvc.perform(post(SIMULATE).header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        request("signup", SIGNUP, 200);
        String fan = token(request("login", """
                {"email":"fan@example.test","password":"FanPass123"}
                """, 200), "FAN");
        mvc.perform(post(SIMULATE).header("Authorization", "Bearer " + fan))
                .andExpect(status().isForbidden());
        assertEquals(0, balls.count());
    }

    @Test
    void adminIsCreatedOnceAndCanAccessSimulation() throws Exception {
        var admin = users.findByEmail("admin@example.test").orElseThrow();
        assertEquals(Role.ADMIN, admin.getRole());
        long count = users.count();
        initializer.run();
        assertEquals(count, users.count());
        String adminToken = token(request("login", """
                {"email":"admin@example.test","password":"TestOnlyAdmin123"}
                """, 200), "ADMIN");
        mvc.perform(post(SIMULATE).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("ball"))
                .andExpect(jsonPath("$.seq").value(1))
                .andExpect(jsonPath("$.matchId").value("demo"));
        assertEquals(1, balls.count());
        assertEquals(1, matches.findById("demo").orElseThrow().getLastSeq());
    }

    @Test
    void adminCannotSimulateMissingOrFinishedMatch() throws Exception {
        String bearer = "Bearer " + token(request("login", """
                {"email":"admin@example.test","password":"TestOnlyAdmin123"}
                """, 200), "ADMIN");
        mvc.perform(post("/api/matches/missing/simulate").header("Authorization", bearer))
                .andExpect(status().isNotFound());
        matches.findById("demo").orElseThrow().setStatus(MatchStatus.COMPLETED);
        mvc.perform(post(SIMULATE).header("Authorization", bearer)).andExpect(status().isConflict());
        assertEquals(0, balls.count());
    }
}
