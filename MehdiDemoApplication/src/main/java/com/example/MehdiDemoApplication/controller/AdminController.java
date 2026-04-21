package com.example.MehdiDemoApplication.controller;

import com.example.MehdiDemoApplication.dto.AdminPaymentResponse;
import com.example.MehdiDemoApplication.dto.AdminUserDetailResponse;
import com.example.MehdiDemoApplication.dto.AdminGenerationRecordResponse;
import com.example.MehdiDemoApplication.dto.GenerateDesignRequest;
import com.example.MehdiDemoApplication.dto.GenerationResponse;
import com.example.MehdiDemoApplication.dto.PlanResponse;
import com.example.MehdiDemoApplication.dto.UpdatePlanRequest;
import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.model.GenerationRecord;
import com.example.MehdiDemoApplication.model.PaymentOrder;
import com.example.MehdiDemoApplication.service.AuthService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    private final AuthService authService;
    private final PlanService planService;
    private final PaymentService paymentService;
    private final GenerationService generationService;

    public AdminController(AuthService authService,
                           PlanService planService,
                           PaymentService paymentService,
                           GenerationService generationService) {
        this.authService = authService;
        this.planService = planService;
        this.paymentService = paymentService;
        this.generationService = generationService;
    }

    @GetMapping("/plans")
    public List<PlanResponse> plans() {
        log.info("Admin plans endpoint called");
        return planService.getAllPlans();
    }

    @PutMapping("/plans/{code}")
    public PlanResponse updatePlan(@PathVariable String code,
                                   @Valid @RequestBody UpdatePlanRequest request) {
        log.info("Admin plan update requested for code={}", code);
        return planService.updatePlan(code, request);
    }

    @GetMapping("/payments")
    public List<AdminPaymentResponse> payments() {
        log.info("Admin payments endpoint called");
        return paymentService.listAllOrders().stream().map(this::toResponse).toList();
    }

    @GetMapping("/users")
    public List<AdminUserDetailResponse> users() {
        log.info("Admin users endpoint called");
        return authService.getAllUsers().stream().map(this::toUserResponse).toList();
    }

    @GetMapping("/users/{id}")
    public AdminUserDetailResponse userById(@PathVariable Long id) {
        log.info("Admin user detail endpoint called for userId={}", id);
        return toUserResponse(authService.getUserById(id));
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUserById(@PathVariable Long id) {
        log.info("Admin user delete endpoint called for userId={}", id);
        authService.deleteUserById(id);
    }

    @GetMapping("/generations")
    public List<GenerationResponse> generations() {
        log.info("Admin generations endpoint called");
        return generationService.getAllHistory();
    }

    @GetMapping("/generation-records")
    public List<AdminGenerationRecordResponse> generationRecords() {
        log.info("Admin generation records endpoint called");
        return generationService.getAllRecords().stream().map(this::toGenerationRecordResponse).toList();
    }

    @GetMapping("/generation-records/{id}")
    public AdminGenerationRecordResponse generationRecordById(@PathVariable Long id) {
        log.info("Admin generation record detail endpoint called for recordId={}", id);
        return toGenerationRecordResponse(generationService.getRecordById(id));
    }

    @PostMapping("/generate")
    public GenerationResponse generateForAdmin(Authentication authentication, @Valid @RequestBody GenerateDesignRequest request) {
        AppUser admin = authService.requireAuthenticatedAdmin(authentication.getName());
        log.info("Admin generation requested with style={}, area={}, complexity={}",
                request.style(), request.area(), request.complexity());
        return generationService.generateForAdmin(admin, request);
    }

    @GetMapping("/showThread")
    public String showThread() {
        log.debug("showThread endpoint called");
        return Thread.currentThread().getName();
    }

    private AdminPaymentResponse toResponse(PaymentOrder paymentOrder) {
        return new AdminPaymentResponse(
                paymentOrder.getOrderRef(),
                paymentOrder.getPlanCode(),
                paymentOrder.getPlanType().name(),
                paymentOrder.getQuantity(),
                paymentOrder.getAmountInr(),
                paymentOrder.getStatus().name(),
                paymentOrder.getUser() != null ? paymentOrder.getUser().getEmail() : null,
                paymentOrder.getGuestId(),
                paymentOrder.getCreatedAt(),
                paymentOrder.getPaidAt()
        );
    }

    private AdminUserDetailResponse toUserResponse(AppUser user) {
        return new AdminUserDetailResponse(
                user.getId(),
                user.getEmail(),
                user.getRole().name(),
                user.getCredits(),
                user.getCreatedAt()
        );
    }

    private AdminGenerationRecordResponse toGenerationRecordResponse(GenerationRecord record) {
        AppUser user = record.getUser();
        return new AdminGenerationRecordResponse(
                record.getId(),
                record.getOwnerType().name(),
                user != null ? user.getId() : null,
                user != null ? user.getEmail() : null,
                record.getGuestToken(),
                record.getPrompt(),
                record.getStyle(),
                record.getArea(),
                record.getComplexity(),
                record.getImageStorageKey(),
                record.getCreatedAt()
        );
    }
}
