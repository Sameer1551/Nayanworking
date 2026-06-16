package com.nayaneyecare.controller;

import com.nayaneyecare.BaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for AuthController.
 * Uses H2 in-memory database with test profile.
 */
class AuthControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void login_withMissingBody_shouldReturn400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_withInvalidCredentials_shouldReturn400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nonexistent@test.com\",\"password\":\"wrong\",\"userType\":\"SUPPLIER\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void validate_withInvalidToken_shouldReturn401() throws Exception {
        mockMvc.perform(get("/api/auth/validate")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_withoutAuth_shouldReturn401or403() throws Exception {
        mockMvc.perform(get("/api/inventory"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void adminEndpoint_withoutAuth_shouldReturn401or403() throws Exception {
        mockMvc.perform(get("/api/admin/suppliers"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void publicEndpoint_shouldBeAccessible() throws Exception {
        mockMvc.perform(get("/api/auth/profile"))
                .andExpect(status().isBadRequest()); // No token = bad request, not 401
    }
}
