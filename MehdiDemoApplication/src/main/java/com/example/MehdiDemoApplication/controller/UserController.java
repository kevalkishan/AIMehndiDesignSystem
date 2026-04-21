package com.example.MehdiDemoApplication.controller;

import com.example.MehdiDemoApplication.dto.CreateOrderRequest;
import com.example.MehdiDemoApplication.dto.CreateOrderResponse;
import com.example.MehdiDemoApplication.dto.ConfirmPaymentRequest;
import com.example.MehdiDemoApplication.dto.ConfirmPaymentResponse;
import com.example.MehdiDemoApplication.dto.GenerateDesignRequest;
import com.example.MehdiDemoApplication.dto.GenerationResponse;
import com.example.MehdiDemoApplication.dto.UserProfileResponse;
import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.service.AuthService;
import com.example.MehdiDemoApplication.service.GenerationService;
import com.example.MehdiDemoApplication.service.PaymentService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final AuthService authService;
    private final PaymentService paymentService;
    private final GenerationService generationService;

    public UserController(AuthService authService,
                          PaymentService paymentService,
                          GenerationService generationService) {
        this.authService = authService;
        this.paymentService = paymentService;
        this.generationService = generationService;
    }

    @GetMapping("/me")
    public UserProfileResponse me(Authentication authentication) {
        AppUser user = authService.requireAuthenticatedUser(authentication.getName());
        log.info("User profile requested for userId={}", user.getId());
        return new UserProfileResponse(user.getId(), user.getEmail(), user.getRole().name(), user.getCredits());
    }

    @PostMapping("/payments/subscription/order")
    public CreateOrderResponse createSubscriptionOrder(
            Authentication authentication,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        AppUser user = authService.requireAuthenticatedUser(authentication.getName());
        log.info("Subscription order request for userId={} planCode={}", user.getId(), request.planCode());
        return paymentService.createSubscriptionOrder(user, request.planCode());
    }

    @PostMapping("/payments/confirm")
    public ConfirmPaymentResponse confirmSubscriptionPayment(
            Authentication authentication,
            @Valid @RequestBody ConfirmPaymentRequest request
    ) {
        AppUser user = authService.requireAuthenticatedUser(authentication.getName());
        log.info("Subscription payment confirmation request for userId={} orderRef={}", user.getId(), request.orderRef());
        return paymentService.confirmUserPayment(user, request);
    }

    @PostMapping("/generate")
    public GenerationResponse generate(
            Authentication authentication,
            @Valid @RequestBody GenerateDesignRequest request
    ) {
        AppUser user = authService.requireAuthenticatedUser(authentication.getName());
        log.info("User generation request for userId={} style={} area={} complexity={}",
                user.getId(), request.style(), request.area(), request.complexity());
        return generationService.generateForUser(user, request);
    }

    @GetMapping("/history")
    public List<GenerationResponse> history(Authentication authentication) {
        AppUser user = authService.requireAuthenticatedUser(authentication.getName());
        log.info("User history requested for userId={}", user.getId());
        return generationService.getUserHistory(user);
    }
}
