package com.example.MehdiDemoApplication.controller;

import com.example.MehdiDemoApplication.Exceptions.InvalidJwtTokenException;
import com.example.MehdiDemoApplication.dto.GenerationResponse;
import com.example.MehdiDemoApplication.dto.PlanResponse;
import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.model.Role;
import com.example.MehdiDemoApplication.security.JwtUtil;
import com.example.MehdiDemoApplication.service.AuthService;
import com.example.MehdiDemoApplication.service.DesignOptionsService;
import com.example.MehdiDemoApplication.service.GenerationService;
import com.example.MehdiDemoApplication.service.PaymentService;
import com.example.MehdiDemoApplication.service.PlanService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private PlanService planService;

    @MockitoBean
    private DesignOptionsService designOptionsService;

    @MockitoBean
    private PaymentService paymentService;

    @MockitoBean
    private GenerationService generationService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @Test
    void publicPlans_shouldReturn401_whenMissingToken() throws Exception {
        mockMvc.perform(get("/api/public/plans"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required"));

        verify(planService, never()).getActivePlans();
    }

    @Test
    void publicPlans_shouldReturn200_whenGuestTokenIsValid() throws Exception {
        when(jwtUtil.getEmail("guest-token")).thenReturn("guest-id-123");
        when(jwtUtil.getRole("guest-token")).thenReturn(Role.GUEST);
        when(planService.getActivePlans()).thenReturn(List.of(
                new PlanResponse("PAY_PER_IMAGE", "Single Image", "ONE_TIME", 1, new BigDecimal("19.00"), true)
        ));

        mockMvc.perform(get("/api/public/plans")
                        .header("X-Guest-Token", "guest-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("PAY_PER_IMAGE"));
    }

    @Test
    void userProfile_shouldReturn403_whenGuestTokenIsUsed() throws Exception {
        when(jwtUtil.getEmail("guest-token")).thenReturn("guest-id-123");
        when(jwtUtil.getRole("guest-token")).thenReturn(Role.GUEST);

        mockMvc.perform(get("/api/user/me")
                        .header("X-Guest-Token", "guest-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));

        verify(authService, never()).requireAuthenticatedUser("guest-id-123");
    }

    @Test
    void userProfile_shouldReturn200_whenUserJwtIsValid() throws Exception {
        AppUser user = new AppUser();
        user.setEmail("user@mehdi.ai");
        user.setRole(Role.USER);
        user.setCredits(5);

        when(jwtUtil.getEmail("user-token")).thenReturn("user@mehdi.ai");
        when(jwtUtil.getRole("user-token")).thenReturn(Role.USER);
        when(authService.requireAuthenticatedUser("user@mehdi.ai")).thenReturn(user);

        mockMvc.perform(get("/api/user/me")
                        .header("Authorization", "Bearer user-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("user@mehdi.ai"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void adminPlans_shouldReturn403_whenUserTokenIsUsed() throws Exception {
        when(jwtUtil.getEmail("user-token")).thenReturn("user@mehdi.ai");
        when(jwtUtil.getRole("user-token")).thenReturn(Role.USER);

        mockMvc.perform(get("/api/admin/plans")
                        .header("Authorization", "Bearer user-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    @Test
    void adminPlans_shouldReturn200_whenAdminTokenIsUsed() throws Exception {
        when(jwtUtil.getEmail("admin-token")).thenReturn("admin@mehdi.ai");
        when(jwtUtil.getRole("admin-token")).thenReturn(Role.ADMIN);
        when(planService.getAllPlans()).thenReturn(List.of(
                new PlanResponse("MONTHLY_499", "Monthly 120 Credits", "SUBSCRIPTION", 120, new BigDecimal("499.00"), true)
        ));

        mockMvc.perform(get("/api/admin/plans")
                        .header("Authorization", "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("MONTHLY_499"));
    }

    @Test
    void publicPlans_shouldReturn401_whenTokenIsInvalid() throws Exception {
        when(jwtUtil.getEmail("bad-token")).thenThrow(new InvalidJwtTokenException("Invalid JWT token"));

        mockMvc.perform(get("/api/public/plans")
                        .header("Authorization", "Bearer bad-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid JWT token"));
    }

    @Test
    void guestGenerate_shouldReturn429_whenGuestExceedsLimit() throws Exception {
        when(jwtUtil.getEmail("rate-guest-token")).thenReturn("rate-guest-123");
        when(jwtUtil.getRole("rate-guest-token")).thenReturn(Role.GUEST);
        when(generationService.generateForGuest(eq("rate-guest-123"), any()))
                .thenReturn(new GenerationResponse(
                        1L,
                        "Bridal floral prompt",
                        "Bridal",
                        "Full Hands",
                        "Heavy",
                        "https://images.example.com/rate-limit.png",
                        LocalDateTime.of(2026, 3, 29, 10, 0)
                ));

        String body = """
                {
                  "prompt": "Bridal floral prompt",
                  "style": "Bridal",
                  "area": "Full Hands",
                  "complexity": "Heavy"
                }
                """;

        for (int attempt = 0; attempt < 3; attempt++) {
            mockMvc.perform(post("/api/public/generate/guest")
                            .header("X-Guest-Token", "rate-guest-token")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/public/generate/guest")
                        .header("X-Guest-Token", "rate-guest-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message").value("Rate limit exceeded. Try again later."));
    }
}
