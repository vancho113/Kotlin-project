package ru.etu.hotel.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import ru.etu.hotel.dto.RegisterUserRequest;
import ru.etu.hotel.model.enums.Role;
import ru.etu.hotel.service.UserService;

/**
 * Интеграционные тесты аутентификации, авторизации по ролям и сессий.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthIntegrationTest {

    private static final String PASSWORD = "secret123";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserService userService;

    @BeforeEach
    void setUp() {
        userService.register(new RegisterUserRequest("test_admin", PASSWORD, Role.ADMIN, null));
        userService.register(new RegisterUserRequest("test_maid", PASSWORD, Role.HOUSEKEEPER, null));
    }

    @Test
    void protectedEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/bookings")).andExpect(status().isUnauthorized());
    }

    @Test
    void httpBasicWithValidCredentials() throws Exception {
        mockMvc.perform(get("/api/auth/me").with(httpBasic("test_admin", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("test_admin"))
                .andExpect(jsonPath("$.authorities", hasItem("ROLE_ADMIN")));
    }

    @Test
    void httpBasicWithWrongPassword() throws Exception {
        mockMvc.perform(get("/api/auth/me").with(httpBasic("test_admin", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void housekeeperHasNoAccessToBookings() throws Exception {
        mockMvc.perform(get("/api/bookings").with(httpBasic("test_maid", PASSWORD)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/cleaning-tasks").with(httpBasic("test_maid", PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void passwordIsStoredAsHash() {
        assertThat(userService.loadUserByUsername("test_admin").getPassword())
                .isNotEqualTo(PASSWORD)
                .startsWith("$2");
    }

    @Test
    void jsonLoginCreatesSession() throws Exception {
        MockHttpSession session = login("test_admin");

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("test_admin"))
                .andExpect(jsonPath("$.sessionId").value(session.getId()));

        mockMvc.perform(get("/api/auth/sessions").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", hasItem("test_admin")));
    }

    @Test
    void loginWithWrongPasswordFails() throws Exception {
        mockMvc.perform(loginRequest("test_admin", "wrong"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Неверный логин или пароль"));
    }

    @Test
    void loginWithoutPasswordReturnsValidationError() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"test_admin\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void secondLoginExpiresFirstSession() throws Exception {
        MockHttpSession first = login("test_admin");
        MockHttpSession second = login("test_admin");

        mockMvc.perform(get("/api/auth/me").session(first)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/auth/me").session(second)).andExpect(status().isOk());
    }

    @Test
    void blockedUserLosesSessionAndCannotLogin() throws Exception {
        MockHttpSession session = login("test_maid");
        Long maidId = userService.findByUsername("test_maid").id();

        mockMvc.perform(put("/api/auth/users/{id}", maidId).with(httpBasic("test_admin", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\": \"HOUSEKEEPER\", \"enabled\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
        mockMvc.perform(loginRequest("test_maid", PASSWORD)).andExpect(status().isUnauthorized());
    }

    @Test
    void adminDeletesUserButNotHimself() throws Exception {
        Long maidId = userService.findByUsername("test_maid").id();
        Long adminId = userService.findByUsername("test_admin").id();

        mockMvc.perform(delete("/api/auth/users/{id}", maidId).with(httpBasic("test_admin", PASSWORD)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/users/{id}", maidId).with(httpBasic("test_admin", PASSWORD)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/auth/users/{id}", adminId).with(httpBasic("test_admin", PASSWORD)))
                .andExpect(status().isConflict());
    }

    @Test
    void userManagementIsOnlyForAdmin() throws Exception {
        mockMvc.perform(get("/api/auth/users").with(httpBasic("test_maid", PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutInvalidatesSession() throws Exception {
        MockHttpSession session = login("test_maid");

        mockMvc.perform(post("/api/auth/logout").session(session)).andExpect(status().isOk());

        assertThat(session.isInvalid()).isTrue();
        mockMvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    private MockHttpSession login(String username) throws Exception {
        MvcResult result = mockMvc.perform(loginRequest(username, PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username))
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        return session;
    }

    private static MockHttpServletRequestBuilder loginRequest(String username, String password) {
        return post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"username": "%s", "password": "%s"}
                """.formatted(username, password));
    }
}
