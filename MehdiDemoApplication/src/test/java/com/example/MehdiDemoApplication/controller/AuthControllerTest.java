package com.example.MehdiDemoApplication.controller;

import com.example.MehdiDemoApplication.dto.AuthResponse;
import com.example.MehdiDemoApplication.dto.GuestSessionResponse;
import com.example.MehdiDemoApplication.RateLimiter.RateLimitingFilter;
import com.example.MehdiDemoApplication.security.JwtFilter;
import com.example.MehdiDemoApplication.security.JwtUtil;
import com.example.MehdiDemoApplication.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ApiExceptionHandler.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private JwtFilter jwtFilter;

    @MockitoBean
    private RateLimitingFilter rateLimitingFilter;

    @Test
    void register_shouldReturn200_whenRequestIsValid() throws Exception {
        AuthResponse response = new AuthResponse("token123", 1L, "user@mehdi.ai", "USER", 0);
        when(authService.register(any())).thenReturn(response);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "user@mehdi.ai",
                                  "password": "password123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token123"))
                .andExpect(jsonPath("$.email").value("user@mehdi.ai"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.credits").value(0));

        verify(authService).register(any());
    }

    @Test
    void login_shouldReturn400_whenRequestIsInvalid() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "invalid-email",
                                  "password": "123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verify(authService, never()).loginViaJWTAuthMechanism(any());
    }

    @Test
    void login_shouldReturn401_whenAuthServiceRejectsCredentials() throws Exception {
        when(authService.loginViaJWTAuthMechanism(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "user@mehdi.ai",
                                  "password": "wrong-password"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid credentials"));
    }

    @Test
    void guestSession_shouldReturn200_whenRequestedWithoutAuthentication() throws Exception {
        when(authService.createGuestToken()).thenReturn(new GuestSessionResponse(
                "guest-jwt-token",
                "guest-id-123",
                "GUEST",
                null
        ));

        mockMvc.perform(post("/api/auth/guest/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("guest-jwt-token"))
                .andExpect(jsonPath("$.guestId").value("guest-id-123"))
                .andExpect(jsonPath("$.role").value("GUEST"));

        verify(authService).createGuestToken();
    }
}
