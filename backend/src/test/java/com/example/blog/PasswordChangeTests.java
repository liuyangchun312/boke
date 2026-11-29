package com.example.blog;

import com.example.blog.auth.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PasswordChangeTests {
    @Autowired MockMvc mvc;
    @Autowired UserService users;
    @Autowired ObjectMapper json;
    @Autowired com.example.blog.auth.repository.UserRepository repository;

    @Test
    void bootstrapProfileUpdateCannotRestoreAStalePassword() {
        var stale = users.createIfAbsent("stale-profile-owner", "original-password-123", "Owner", "ADMIN");
        users.changePassword(stale.getUsername(), "original-password-123", "changed-password-456", "changed-password-456");
        repository.updateProfile(stale);
        assertThat(users.matches(users.find(stale.getUsername()).orElseThrow(), "changed-password-456")).isTrue();
    }

    @Test
    void passwordChangeChecksCredentialsRevokesSessionsAndSurvivesBootstrap() throws Exception {
        String oldPassword = "original-password-123";
        String newPassword = " new-password-456 ";
        users.createIfAbsent("password-owner", oldPassword, "Owner", "ADMIN");
        String token = login(oldPassword);
        change(null, oldPassword, newPassword, newPassword, 401);
        mvc.perform(post("/api/auth/password").with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("reader").roles("READER"))
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        change(token, "wrong", newPassword, newPassword, 400);
        change(token, oldPassword, "short", "short", 400);
        change(token, oldPassword, "密".repeat(25), "密".repeat(25), 400);
        change(token, oldPassword, newPassword, "different", 400);
        change(token, oldPassword, oldPassword, oldPassword, 400);
        change(token, oldPassword, newPassword, newPassword, 200);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("username", "password-owner", "password", oldPassword))))
                .andExpect(status().isBadRequest());
        String newToken = login(newPassword);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + newToken)).andExpect(status().isOk());
        users.configureBootstrap("password-owner", oldPassword, "Owner", "ADMIN");
        assertThat(users.matches(users.find("password-owner").orElseThrow(), newPassword)).isTrue();
    }

    private String login(String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("username", "password-owner", "password", password))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("data").path("token").asText();
    }

    private void change(String token, String current, String next, String confirmation, int expected) throws Exception {
        var request = post("/api/auth/password").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("currentPassword", current, "newPassword", next, "confirmPassword", confirmation)));
        if (token != null) request.header("Authorization", "Bearer " + token);
        mvc.perform(request).andExpect(status().is(expected));
    }
}
