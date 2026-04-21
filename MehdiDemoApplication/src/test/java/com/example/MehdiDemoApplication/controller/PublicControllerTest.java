package com.example.MehdiDemoApplication.controller;

import com.example.MehdiDemoApplication.dto.ConfirmPaymentRequest;
import com.example.MehdiDemoApplication.dto.ConfirmPaymentResponse;
import com.example.MehdiDemoApplication.dto.CreateOrderResponse;
import com.example.MehdiDemoApplication.dto.GenerateDesignRequest;
import com.example.MehdiDemoApplication.dto.GenerationResponse;
import com.example.MehdiDemoApplication.dto.PlanResponse;
import com.example.MehdiDemoApplication.RateLimiter.RateLimitingFilter;
import com.example.MehdiDemoApplication.security.JwtFilter;
import com.example.MehdiDemoApplication.service.DesignOptionsService;
import com.example.MehdiDemoApplication.service.GenerationService;
import com.example.MehdiDemoApplication.service.PaymentService;
import com.example.MehdiDemoApplication.service.PlanService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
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

@WebMvcTest(PublicController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ApiExceptionHandler.class)
class PublicControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PlanService planService;

    @MockitoBean
    private DesignOptionsService designOptionsService;

    @MockitoBean
    private PaymentService paymentService;

    @MockitoBean
    private GenerationService generationService;

    @MockitoBean
    private JwtFilter jwtFilter;

    @MockitoBean
    private RateLimitingFilter rateLimitingFilter;

    @Test
    void activePlans_shouldReturn200_withPublicPlans() throws Exception {
        when(planService.getActivePlans()).thenReturn(List.of(
                new PlanResponse("GUEST_1", "Single Design", "ONE_TIME", 1, new BigDecimal("19.00"), true)
        ));

        mockMvc.perform(get("/api/public/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("GUEST_1"))
                .andExpect(jsonPath("$[0].displayName").value("Single Design"))
                .andExpect(jsonPath("$[0].creditsPerCycle").value(1))
                .andExpect(jsonPath("$[0].active").value(true));

        verify(planService).getActivePlans();
    }

    @Test
    void options_shouldReturn200_withAvailableDesignOptions() throws Exception {
        when(designOptionsService.getOptions()).thenReturn(Map.of(
                "styles", List.of("Bridal", "Arabic"),
                "areas", List.of("Full Hands", "Front Hand")
        ));

        mockMvc.perform(get("/api/public/options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.styles[0]").value("Bridal"))
                .andExpect(jsonPath("$.areas[1]").value("Front Hand"));

        verify(designOptionsService).getOptions();
    }

    @Test
    void createGuestOrder_shouldReturn200_whenRequestIsValid() throws Exception {
        when(paymentService.createGuestOrder("guest-id-123", 2)).thenReturn(new CreateOrderResponse(
                "ORD-1001",
                "order_razorpay_1001",
                "rzp_test_123",
                new BigDecimal("38.00"),
                "GUEST_2",
                2,
                "guest-id-123"
        ));

        mockMvc.perform(post("/api/public/payments/guest/order")
                        .principal(new UsernamePasswordAuthenticationToken("guest-id-123", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "quantity": 2
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderRef").value("ORD-1001"))
                .andExpect(jsonPath("$.planCode").value("GUEST_2"))
                .andExpect(jsonPath("$.creditsOnSuccess").value(2))
                .andExpect(jsonPath("$.guestToken").value("guest-id-123"));

        verify(paymentService).createGuestOrder("guest-id-123", 2);
    }

    @Test
    void createGuestOrder_shouldReturn400_whenQuantityIsOutOfRange() throws Exception {
        mockMvc.perform(post("/api/public/payments/guest/order")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "quantity": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verify(paymentService, never()).createGuestOrder("guest-id-123", 0);
    }

    @Test
    void confirmPayment_shouldReturn200_whenRequestIsValid() throws Exception {
        when(paymentService.confirmGuestPayment(eq("guest-token-123"), any(ConfirmPaymentRequest.class))).thenReturn(
                new ConfirmPaymentResponse("ORD-1001", "SUCCESS", 4, "guest-token-123")
        );

        mockMvc.perform(post("/api/public/payments/confirm")
                        .principal(new UsernamePasswordAuthenticationToken("guest-token-123", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderRef": "ORD-1001",
                                  "razorpayPaymentId": "pay_1001",
                                  "razorpaySignature": "signature_1001"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderRef").value("ORD-1001"))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.creditsBalance").value(4));

        verify(paymentService).confirmGuestPayment(eq("guest-token-123"), any(ConfirmPaymentRequest.class));
    }

    @Test
    void confirmPayment_shouldReturn400_whenOrderRefIsBlank() throws Exception {
        mockMvc.perform(post("/api/public/payments/confirm")
                        .principal(new UsernamePasswordAuthenticationToken("guest-token-123", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderRef": "",
                                  "razorpayPaymentId": "pay_1001"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verify(paymentService, never()).confirmGuestPayment(eq("guest-token-123"), any(ConfirmPaymentRequest.class));
    }

    @Test
    void generateForGuest_shouldReturn200_whenHeaderAndRequestAreValid() throws Exception {
        when(generationService.generateForGuest(eq("guest-id-123"), any(GenerateDesignRequest.class)))
                .thenReturn(new GenerationResponse(
                        11L,
                        "Bridal rose pattern",
                        "Bridal",
                        "Full Hands",
                        "Heavy",
                        "https://images.example.com/guest-11.png",
                        LocalDateTime.of(2026, 2, 1, 11, 15)
                ));

        mockMvc.perform(post("/api/public/generate/guest")
                        .principal(new UsernamePasswordAuthenticationToken("guest-id-123", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prompt": "Bridal rose pattern",
                                  "style": "Bridal",
                                  "area": "Full Hands",
                                  "complexity": "Heavy"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(11))
                .andExpect(jsonPath("$.imageUrl").value("https://images.example.com/guest-11.png"))
                .andExpect(jsonPath("$.style").value("Bridal"));

        verify(generationService).generateForGuest(eq("guest-id-123"), any(GenerateDesignRequest.class));
    }

    @Test
    void generateForGuest_shouldReturn400_whenPromptIsTooShort() throws Exception {
        mockMvc.perform(post("/api/public/generate/guest")
                        .principal(new UsernamePasswordAuthenticationToken("guest-id-123", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prompt": "meh",
                                  "style": "Bridal",
                                  "area": "Full Hands",
                                  "complexity": "Heavy"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verify(generationService, never()).generateForGuest(eq("guest-id-123"), any(GenerateDesignRequest.class));
    }

    @Test
    void guestHistory_shouldReturn200_withGeneratedDesigns() throws Exception {
        when(generationService.getGuestHistory("guest-token-123")).thenReturn(List.of(
                new GenerationResponse(
                        21L,
                        "Arabic floral pattern",
                        "Arabic",
                        "Front Hand",
                        "Medium",
                        "https://images.example.com/history-21.png",
                        LocalDateTime.of(2026, 2, 2, 9, 0)
                )
        ));

        mockMvc.perform(get("/api/public/history/guest/guest-token-123")
                        .principal(new UsernamePasswordAuthenticationToken("guest-token-123", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(21))
                .andExpect(jsonPath("$[0].prompt").value("Arabic floral pattern"))
                .andExpect(jsonPath("$[0].imageUrl").value("https://images.example.com/history-21.png"));

        verify(generationService).getGuestHistory("guest-token-123");
    }

    @Test
    void guestHistory_shouldReturn403_whenPathTokenDoesNotMatchPrincipal() throws Exception {
        mockMvc.perform(get("/api/public/history/guest/guest-token-123")
                        .principal(new UsernamePasswordAuthenticationToken("different-guest", null)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Guest token does not match authenticated user"));

        verify(generationService, never()).getGuestHistory(any());
    }
}
