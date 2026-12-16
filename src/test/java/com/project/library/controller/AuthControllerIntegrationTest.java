package com.project.library.controller;

import com.project.library.entity.User;
import com.project.library.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuthControllerIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    private User testUser;

    private static final String EMAIL =
            "test@library.test";

    private static final String PASSWORD =
            "test-password123";

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        // Create an enabled account with a real BCrypt hash
        testUser = userRepository.save(
                new User(
                        EMAIL,
                        passwordEncoder.encode(PASSWORD),
                        "Тест",
                        "Пользователь"
                )
        );

        // Create a disabled demonstration account
        userRepository.save(
                new User(
                        "disabled@library.test",
                        "NOT_CONFIGURED",
                        "Отключённый",
                        "Пользователь"
                )
        );
    }

    @Test
    void api_WithoutAuthentication_ShouldReturnUnauthorized()
            throws Exception {

        mockMvc.perform(get("/api/books"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_WithCorrectCredentials_ShouldCreateSession()
            throws Exception {

        MvcResult result = mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(loginJson(
                                        "TEST@LIBRARY.TEST",
                                        PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Успешный вход в систему"))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.userId")
                        .value(testUser.getId().intValue()))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();

        MockHttpSession session = (MockHttpSession)
                result.getRequest().getSession(false);

        assertThat(session).isNotNull();

        mockMvc.perform(get("/api/books").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/users").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].password").doesNotExist())
                .andExpect(jsonPath("$[1].password").doesNotExist());
    }

    @Test
    void login_WithWrongPassword_ShouldReturnUnauthorized()
            throws Exception {

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(
                                EMAIL,
                                "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Неверный email или пароль"));
    }

    @Test
    void login_WithUnknownEmail_ShouldReturnUnauthorized()
            throws Exception {

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(
                                "unknown@library.test",
                                PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Неверный email или пароль"));
    }

    @Test
    void login_WithDisabledUser_ShouldReturnUnauthorized()
            throws Exception {

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(
                                "disabled@library.test",
                                PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Неверный email или пароль"));
    }

    @Test
    void login_WithEmptyPassword_ShouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(EMAIL, "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void login_WithInvalidEmail_ShouldReturnBadRequest()
            throws Exception {

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(
                                "invalid-email",
                                PASSWORD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void logout_ShouldInvalidateSessionAndRevokeAccess()
            throws Exception {

        MockHttpSession session = loginSuccessfully();

        mockMvc.perform(get("/api/books").session(session))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Успешный выход из системы"))
                .andExpect(cookie().maxAge("JSESSIONID", 0));

        assertThat(session.isInvalid()).isTrue();

        mockMvc.perform(get("/api/books"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_WithExistingSession_ShouldChangeSessionId()
            throws Exception {

        MockHttpSession existingSession =
                new MockHttpSession();

        String oldSessionId = existingSession.getId();

        MvcResult result = mockMvc.perform(
                        post("/api/auth/login")
                                .session(existingSession)
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(loginJson(
                                        EMAIL,
                                        PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession newSession = (MockHttpSession)
                result.getRequest().getSession(false);

        assertThat(newSession).isNotNull();

        assertThat(newSession.getId())
                .isNotEqualTo(oldSessionId);

        mockMvc.perform(get("/api/books").session(newSession))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "GUEST")
    void api_WithInsufficientRole_ShouldReturnForbidden()
            throws Exception {

        mockMvc.perform(get("/api/books"))
                .andExpect(status().isForbidden());
    }

    private MockHttpSession loginSuccessfully()
            throws Exception {

        MvcResult result = mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(loginJson(
                                        EMAIL,
                                        PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession session = (MockHttpSession)
                result.getRequest().getSession(false);

        assertThat(session).isNotNull();

        return session;
    }

    private String loginJson(
            String email,
            String password) {

        return """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, password);
    }
}