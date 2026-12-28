package com.route.lms.auth;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs against the real database. @Transactional rolls every test back, so no data is left behind.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthFlowTest {

    private static final String EMAIL = "auth.flow@example.com";
    private static final String PASSWORD = "secret123";

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void registerStudent() throws Exception {
        postJson("/api/v1/auth/register", registerBody(EMAIL), null).andExpect(status().isCreated());
    }

    @Test
    void loginRefreshAndLogout() throws Exception {
        String login = postJson("/api/v1/auth/login", loginBody(EMAIL, PASSWORD), null)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String accessToken = JsonPath.read(login, "$.accessToken");
        String refreshBody = """
                {"refreshToken": "%s"}""".formatted(JsonPath.<String>read(login, "$.refreshToken"));

        mockMvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.password").doesNotExist());

        postJson("/api/v1/auth/refresh", refreshBody, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        postJson("/api/v1/auth/logout", "", accessToken).andExpect(status().isNoContent());

        postJson("/api/v1/auth/refresh", refreshBody, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void wrongEmailAndWrongPasswordGiveTheSameAnswer() throws Exception {
        for (String body : new String[]{loginBody(EMAIL, "wrong1234"), loginBody("nobody@example.com", PASSWORD)}) {
            postJson("/api/v1/auth/login", body, null)
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                    .andExpect(jsonPath("$.message").value("Wrong email or password"));
        }
    }

    @Test
    void requestWithoutTokenGets401() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.path").value("/api/v1/users/me"));
    }

    @Test
    void studentCannotCreateInstructor() throws Exception {
        postJson("/api/v1/admin/users", registerBody("teacher@example.com"), tokenOf(EMAIL, PASSWORD))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    // Uses the admin created by DevDataSeeder.
    @Test
    void adminCreatesInstructor() throws Exception {
        postJson("/api/v1/admin/users", registerBody("teacher@example.com"), tokenOf("admin@route.dev", "Password123"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("INSTRUCTOR"));
    }

    @Test
    void corsAllowsOnlyTheConfiguredOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/users/me")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"));
        mockMvc.perform(options("/api/v1/users/me")
                        .header(HttpHeaders.ORIGIN, "http://evil.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }

    private String tokenOf(String email, String password) throws Exception {
        String login = postJson("/api/v1/auth/login", loginBody(email, password), null)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(login, "$.accessToken");
    }

    private ResultActions postJson(String path, String body, String token) throws Exception {
        var request = post(path).contentType(MediaType.APPLICATION_JSON).content(body);
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return mockMvc.perform(request);
    }

    private String loginBody(String email, String password) {
        return """
                {"email": "%s", "password": "%s"}""".formatted(email, password);
    }

    private String registerBody(String email) {
        return """
                {"fullName": "Test User", "email": "%s", "password": "%s", "phone": "01012345678"}"""
                .formatted(email, PASSWORD);
    }
}
