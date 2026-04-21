package com.example.MehdiDemoApplication.controller;

import com.example.MehdiDemoApplication.dto.CreateOrderResponse;
import com.example.MehdiDemoApplication.dto.ConfirmPaymentResponse;
import com.example.MehdiDemoApplication.dto.GenerationResponse;
import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.model.Role;
import com.example.MehdiDemoApplication.RateLimiter.RateLimitingFilter;
import com.example.MehdiDemoApplication.security.JwtFilter;
import com.example.MehdiDemoApplication.service.AuthService;
import com.example.MehdiDemoApplication.service.GenerationService;
import com.example.MehdiDemoApplication.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ApiExceptionHandler.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private PaymentService paymentService;

    @MockitoBean
    private GenerationService generationService;

    @MockitoBean
    private JwtFilter jwtFilter;

    @MockitoBean
    private RateLimitingFilter rateLimitingFilter;

    @Test
    void me_shouldReturn200_whenTokenIsValid() throws Exception {
        AppUser user = user(1L, "user@mehdi.ai", Role.USER, 9);
        when(authService.requireAuthenticatedUser("user@mehdi.ai")).thenReturn(user);

        mockMvc.perform(get("/api/user/me")
                        .principal(new UsernamePasswordAuthenticationToken("user@mehdi.ai", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("user@mehdi.ai"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.credits").value(9));
    }

    @Test
    void me_shouldReturn401_whenTokenIsRejected() throws Exception {
        when(authService.requireAuthenticatedUser(anyString()))
                .thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user not found"));

        mockMvc.perform(get("/api/user/me")
                        .principal(new UsernamePasswordAuthenticationToken("ghost@mehdi.ai", null)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authenticated user not found"));
    }

    @Test
    void createSubscriptionOrder_shouldReturn200_whenRequestIsValid() throws Exception {
        AppUser user = user(2L, "member@mehdi.ai", Role.USER, 4);
        when(authService.requireAuthenticatedUser("member@mehdi.ai")).thenReturn(user);
        when(paymentService.createSubscriptionOrder(any(), anyString()))
                .thenReturn(new CreateOrderResponse(
                        "ORD-SUB-1",
                        "rzp_order_1",
                        "rzp_test_key",
                        new BigDecimal("499.00"),
                        "MONTHLY_499",
                        120,
                        null
                ));

        mockMvc.perform(post("/api/user/payments/subscription/order")
                        .principal(new UsernamePasswordAuthenticationToken("member@mehdi.ai", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "planCode": "MONTHLY_499",
                                  "quantity": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderRef").value("ORD-SUB-1"))
                .andExpect(jsonPath("$.planCode").value("MONTHLY_499"))
                .andExpect(jsonPath("$.creditsOnSuccess").value(120));
    }

    @Test
    void createSubscriptionOrder_shouldReturn400_whenPlanCodeIsBlank() throws Exception {
        mockMvc.perform(post("/api/user/payments/subscription/order")
                        .header("X-Auth-Token", "member-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "planCode": "  ",
                                  "quantity": 1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verify(authService, never()).requireAuthenticatedUser(anyString());
        verify(paymentService, never()).createSubscriptionOrder(any(), anyString());
    }

    @Test
    void confirmSubscriptionPayment_shouldReturn200_whenRequestIsValid() throws Exception {
        AppUser user = user(2L, "member@mehdi.ai", Role.USER, 4);
        when(authService.requireAuthenticatedUser("member@mehdi.ai")).thenReturn(user);
        when(paymentService.confirmUserPayment(any(), any()))
                .thenReturn(new ConfirmPaymentResponse("ORD-SUB-1", "PAID", 120, null));

        mockMvc.perform(post("/api/user/payments/confirm")
                        .principal(new UsernamePasswordAuthenticationToken("member@mehdi.ai", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderRef": "ORD-SUB-1",
                                  "razorpayPaymentId": "pay_123",
                                  "razorpaySignature": "sig_123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderRef").value("ORD-SUB-1"))
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.creditsBalance").value(120));
    }

    @Test
    void generate_shouldReturn200_whenRequestIsValid() throws Exception {
        AppUser user = user(3L, "creator@mehdi.ai", Role.USER, 2);
        when(authService.requireAuthenticatedUser("creator@mehdi.ai")).thenReturn(user);
        when(generationService.generateForUser(any(), any()))
                .thenReturn(new GenerationResponse(
                        10L,
                        "Bridal floral prompt",
                        "Bridal",
                        "Full Hands",
                        "Heavy",
                        "https://images.example.com/user.png",
                        LocalDateTime.of(2026, 3, 18, 12, 30)
                ));

        mockMvc.perform(post("/api/user/generate")
                        .principal(new UsernamePasswordAuthenticationToken("creator@mehdi.ai", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prompt": "Bridal floral prompt",
                                  "style": "Bridal",
                                  "area": "Full Hands",
                                  "complexity": "Heavy"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.imageUrl").value("https://images.example.com/user.png"));
    }

    @Test
    void generate_shouldReturn400_whenPromptIsTooShort() throws Exception {
        mockMvc.perform(post("/api/user/generate")
                        .header("X-Auth-Token", "creator-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prompt": "bad",
                                  "style": "Bridal",
                                  "area": "Full Hands",
                                  "complexity": "Heavy"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verify(generationService, never()).generateForUser(any(), any());
    }

    @Test
    void history_shouldReturn200_whenTokenIsValid() throws Exception {
        AppUser user = user(4L, "history@mehdi.ai", Role.USER, 1);
        when(authService.requireAuthenticatedUser("history@mehdi.ai")).thenReturn(user);
        when(generationService.getUserHistory(user)).thenReturn(List.of(
                new GenerationResponse(
                        11L,
                        "Prompt A",
                        "Arabic",
                        "Back Hand",
                        "Medium",
                        "https://images.example.com/history-a.png",
                        LocalDateTime.of(2026, 3, 18, 13, 0)
                )
        ));

        mockMvc.perform(get("/api/user/history")
                        .principal(new UsernamePasswordAuthenticationToken("history@mehdi.ai", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(11))
                .andExpect(jsonPath("$[0].prompt").value("Prompt A"));
    }

    private AppUser user(Long id, String email, Role role, int credits) {
        AppUser user = new AppUser();
        org.springframework.test.util.ReflectionTestUtils.setField(user, "id", id);
        user.setEmail(email);
        user.setRole(role);
        user.setCredits(credits);
        return user;
    }
}
