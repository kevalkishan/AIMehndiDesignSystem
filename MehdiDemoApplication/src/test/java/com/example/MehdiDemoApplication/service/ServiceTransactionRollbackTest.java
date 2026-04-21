package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.dto.ConfirmPaymentRequest;
import com.example.MehdiDemoApplication.dto.GenerateDesignRequest;
import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.model.GuestWallet;
import com.example.MehdiDemoApplication.model.PaymentOrder;
import com.example.MehdiDemoApplication.model.PaymentStatus;
import com.example.MehdiDemoApplication.model.PlanType;
import com.example.MehdiDemoApplication.model.PricingPlan;
import com.example.MehdiDemoApplication.model.Role;
import com.example.MehdiDemoApplication.repository.AppUserRepository;
import com.example.MehdiDemoApplication.repository.GenerationRecordRepository;
import com.example.MehdiDemoApplication.repository.GuestWalletRepository;
import com.example.MehdiDemoApplication.repository.PaymentOrderRepository;
import com.example.MehdiDemoApplication.repository.PricingPlanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:txrollback;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.ai.provider=mock",
        "app.storage.s3.enabled=false",
        "app.razorpay.enabled=false",
        "app.razorpay.signature-validation-enabled=false"
})
class ServiceTransactionRollbackTest {

    @Autowired
    private GenerationService generationService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private AuthService authService;

    @Autowired
    private GuestWalletRepository guestWalletRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private GenerationRecordRepository generationRecordRepository;

    @Autowired
    private PricingPlanRepository pricingPlanRepository;

    @MockitoBean
    private AiImageService aiImageService;

    @MockitoBean
    private PaymentOrderRepository paymentOrderRepository;

    @BeforeEach
    void setUp() {
        generationRecordRepository.deleteAll();
        guestWalletRepository.deleteAll();
        appUserRepository.deleteAll();
        pricingPlanRepository.deleteAll();
    }

    @Test
    void generateForGuest_shouldRollbackWalletCreditDeduction_whenAiCallFails() {
        GuestWallet wallet = new GuestWallet();
        wallet.setGuestId("GST-TX-1");
        wallet.setCredits(2);
        guestWalletRepository.save(wallet);

        when(aiImageService.generateImage(anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI provider unavailable"));

        assertThrows(
                ResponseStatusException.class,
                () -> generationService.generateForGuest("GST-TX-1", request())
        );

        GuestWallet reloaded = guestWalletRepository.findByGuestId("GST-TX-1").orElseThrow();
        assertEquals(2, reloaded.getCredits());
        assertEquals(0, generationRecordRepository.count());
    }

    @Test
    void generateForUser_shouldRollbackUserCreditDeduction_whenAiCallFails() {
        AppUser user = new AppUser();
        user.setEmail("tx-user@mehdi.ai");
        user.setPasswordHash("hashed");
        user.setRole(Role.USER);
        user.setCredits(3);
        AppUser savedUser = appUserRepository.save(user);

        when(aiImageService.generateImage(anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI provider unavailable"));

        assertThrows(
                ResponseStatusException.class,
                () -> generationService.generateForUser(savedUser, request())
        );

        AppUser reloaded = appUserRepository.findById(savedUser.getId()).orElseThrow();
        assertEquals(3, reloaded.getCredits());
        assertEquals(0, generationRecordRepository.count());
    }

    @Test
    void confirmPayment_shouldRollbackWalletCreditUpdate_whenOrderSaveFails() {
        PricingPlan plan = new PricingPlan();
        plan.setCode("PAY_PER_IMAGE");
        plan.setDisplayName("Pay Per Image");
        plan.setPlanType(PlanType.PAY_PER_IMAGE);
        plan.setCreditsPerCycle(2);
        plan.setPriceInr(new BigDecimal("10.00"));
        plan.setActive(true);
        pricingPlanRepository.save(plan);

        GuestWallet wallet = new GuestWallet();
        wallet.setGuestId("GST-TX-2");
        wallet.setCredits(5);
        guestWalletRepository.save(wallet);

        PaymentOrder order = new PaymentOrder();
        order.setOrderRef("ORD-TX-ROLLBACK");
        order.setRazorpayOrderId("rzp_order_tx_1");
        order.setPlanCode("PAY_PER_IMAGE");
        order.setPlanType(PlanType.PAY_PER_IMAGE);
        order.setQuantity(1);
        order.setAmountInr(new BigDecimal("10.00"));
        order.setStatus(PaymentStatus.CREATED);
        order.setGuestId("GST-TX-2");

        when(paymentOrderRepository.findByOrderRef("ORD-TX-ROLLBACK")).thenReturn(Optional.of(order));
        when(paymentOrderRepository.save(any(PaymentOrder.class)))
                .thenThrow(new RuntimeException("Simulated order persistence failure"));

        assertThrows(
                RuntimeException.class,
                () -> paymentService.confirmPayment(new ConfirmPaymentRequest("ORD-TX-ROLLBACK", "pay_tx_1", null))
        );

        GuestWallet reloaded = guestWalletRepository.findByGuestId("GST-TX-2").orElseThrow();
        assertEquals(5, reloaded.getCredits());
    }

    @Test
    void deleteUserById_shouldDeleteOnlyTargetUser_andKeepOtherUsers() {
        AppUser firstUser = new AppUser();
        firstUser.setEmail("delete-target@mehdi.ai");
        firstUser.setPasswordHash("hashed");
        firstUser.setRole(Role.USER);
        firstUser.setCredits(0);
        AppUser savedFirst = appUserRepository.save(firstUser);

        AppUser secondUser = new AppUser();
        secondUser.setEmail("keep-user@mehdi.ai");
        secondUser.setPasswordHash("hashed");
        secondUser.setRole(Role.USER);
        secondUser.setCredits(0);
        AppUser savedSecond = appUserRepository.save(secondUser);

        authService.deleteUserById(savedFirst.getId());

        assertEquals(1, appUserRepository.count());
        assertFalse(appUserRepository.findById(savedFirst.getId()).isPresent());
        assertTrue(appUserRepository.findById(savedSecond.getId()).isPresent());
    }

    private GenerateDesignRequest request() {
        return new GenerateDesignRequest("Bridal flower pattern", "Bridal", "Full Hands", "Heavy");
    }
}
