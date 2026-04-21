package com.example.MehdiDemoApplication.controller;

import com.example.MehdiDemoApplication.dto.ConfirmPaymentRequest;
import com.example.MehdiDemoApplication.dto.ConfirmPaymentResponse;
import com.example.MehdiDemoApplication.dto.CreateOrderResponse;
import com.example.MehdiDemoApplication.dto.GenerateDesignRequest;
import com.example.MehdiDemoApplication.dto.GenerationResponse;
import com.example.MehdiDemoApplication.dto.GuestOrderRequest;
import com.example.MehdiDemoApplication.dto.PlanResponse;
import com.example.MehdiDemoApplication.service.DesignOptionsService;
import com.example.MehdiDemoApplication.service.GenerationService;
import com.example.MehdiDemoApplication.service.PaymentService;
import com.example.MehdiDemoApplication.service.PlanService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    private static final Logger log = LoggerFactory.getLogger(PublicController.class);

    private final PlanService planService;
    private final DesignOptionsService designOptionsService;
    private final PaymentService paymentService;
    private final GenerationService generationService;

    public PublicController(PlanService planService,
                            DesignOptionsService designOptionsService,
                            PaymentService paymentService,
                            GenerationService generationService) {
        this.planService = planService;
        this.designOptionsService = designOptionsService;
        this.paymentService = paymentService;
        this.generationService = generationService;
    }

    @GetMapping("/plans")
    public List<PlanResponse> activePlans() {
        log.info("Public plans endpoint called");
        return planService.getActivePlans();
    }

    @GetMapping("/options")
    public Map<String, List<String>> options() {
        log.info("Public options endpoint called");
        return designOptionsService.getOptions();
    }

    @PostMapping("/payments/guest/order")
    public CreateOrderResponse createGuestOrder(Authentication authentication, @Valid @RequestBody GuestOrderRequest request) {
        log.info("Guest order request received quantity={}", request.quantity());
        String guestId = authentication.getName();
        return paymentService.createGuestOrder(guestId, request.quantity());
    }

    @PostMapping("/payments/confirm")
    public ConfirmPaymentResponse confirmPayment(Authentication authentication, @Valid @RequestBody ConfirmPaymentRequest request) {
        log.info("Payment confirmation requested for orderRef={}", request.orderRef());
        return paymentService.confirmGuestPayment(authentication.getName(), request);
    }

    @PostMapping("/generate/guest")
    public GenerationResponse generateForGuest(
            Authentication authentication,
            @Valid @RequestBody GenerateDesignRequest request
    ) {
        String guestId = authentication.getName();

        log.info("GuestId={} style={} area={} complexity={}",
                guestId, request.style(), request.area(), request.complexity());
        return generationService.generateForGuest(guestId, request);
    }

    @GetMapping("/history/guest/{guestToken}")
    public List<GenerationResponse> guestHistory(Authentication authentication, @PathVariable String guestToken) {
        if (!authentication.getName().equals(guestToken)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Guest token does not match authenticated user");
        }
        log.info("Guest history requested for guestToken={}", maskToken(guestToken));
        return generationService.getGuestHistory(guestToken);
    }

    private String maskToken(String token) {
        if (token == null || token.isBlank()) {
            return "empty";
        }
        String clean = token.trim();
        if (clean.length() <= 8) {
            return clean;
        }
        return clean.substring(0, 8) + "...";
    }
}
