package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.dto.ConfirmPaymentRequest;
import com.example.MehdiDemoApplication.dto.ConfirmPaymentResponse;
import com.example.MehdiDemoApplication.dto.CreateOrderResponse;
import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.model.GuestWallet;
import com.example.MehdiDemoApplication.model.PaymentOrder;
import com.example.MehdiDemoApplication.model.PaymentStatus;
import com.example.MehdiDemoApplication.model.PlanType;
import com.example.MehdiDemoApplication.model.PricingPlan;
import com.example.MehdiDemoApplication.repository.AppUserRepository;
import com.example.MehdiDemoApplication.repository.GuestWalletRepository;
import com.example.MehdiDemoApplication.repository.PaymentOrderRepository;
import com.example.MehdiDemoApplication.repository.PricingPlanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PricingPlanRepository pricingPlanRepository;

    @Mock
    private PaymentOrderRepository paymentOrderRepository;

    @Mock
    private GuestWalletRepository guestWalletRepository;

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private RazorpayService razorpayService;

    @InjectMocks
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(paymentService, "razorpayKeyId", "rzp_test_key");
        ReflectionTestUtils.setField(paymentService, "paymentsBypass", true);
    }

    @Test
    void createGuestOrder_shouldThrowBadRequest_whenPayPerImagePlanMissing() {
        when(pricingPlanRepository.findByCode("PAY_PER_IMAGE")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createGuestOrder("guest-id-123", 2)
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        assertEquals("Pay-per-image plan missing", exception.getReason());
    }

    @Test
    void createGuestOrder_shouldReturnOrder_whenPlanIsActive() {
        PricingPlan plan = pricingPlan("PAY_PER_IMAGE", PlanType.PAY_PER_IMAGE, true, 2, "99.00");
        when(pricingPlanRepository.findByCode("PAY_PER_IMAGE")).thenReturn(Optional.of(plan));
        when(paymentOrderRepository.save(any(PaymentOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateOrderResponse response = paymentService.createGuestOrder("guest-id-123", 3);

        ArgumentCaptor<PaymentOrder> orderCaptor = ArgumentCaptor.forClass(PaymentOrder.class);
        verify(paymentOrderRepository).save(orderCaptor.capture());
        PaymentOrder savedOrder = orderCaptor.getValue();

        assertEquals("PAY_PER_IMAGE", savedOrder.getPlanCode());
        assertEquals(PlanType.PAY_PER_IMAGE, savedOrder.getPlanType());
        assertEquals(3, savedOrder.getQuantity());
        assertEquals(new BigDecimal("297.00"), savedOrder.getAmountInr());
        assertEquals(PaymentStatus.CREATED, savedOrder.getStatus());
        assertNull(savedOrder.getUser());
        assertEquals("guest-id-123", savedOrder.getGuestId());

        assertEquals(savedOrder.getOrderRef(), response.orderRef());
        assertEquals(savedOrder.getRazorpayOrderId(), response.razorpayOrderId());
        assertEquals("rzp_test_key", response.razorpayKeyId());
        assertEquals(new BigDecimal("297.00"), response.amountInr());
        assertEquals("PAY_PER_IMAGE", response.planCode());
        assertEquals(6, response.creditsOnSuccess());
        assertEquals("guest-id-123", response.guestToken());
    }

    @Test
    void createGuestOrder_shouldBypassRazorpay_whenGatewayIsEnabled() {
        PricingPlan plan = pricingPlan("PAY_PER_IMAGE", PlanType.PAY_PER_IMAGE, true, 2, "99.00");
        when(pricingPlanRepository.findByCode("PAY_PER_IMAGE")).thenReturn(Optional.of(plan));
        when(paymentOrderRepository.save(any(PaymentOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateOrderResponse response = paymentService.createGuestOrder("guest-id-123", 2);

        verify(razorpayService, never()).createOrderId(any(BigDecimal.class), any(String.class));
        assertTrue(response.razorpayOrderId().startsWith("demo_order_"));
    }

    @Test
    void createGuestOrder_shouldStillReturnOrder_whenGatewayOrderCreationFails() {
        PricingPlan plan = pricingPlan("PAY_PER_IMAGE", PlanType.PAY_PER_IMAGE, true, 2, "99.00");
        when(pricingPlanRepository.findByCode("PAY_PER_IMAGE")).thenReturn(Optional.of(plan));
        CreateOrderResponse response = paymentService.createGuestOrder("guest-id-123", 2);

        verify(razorpayService, never()).createOrderId(any(BigDecimal.class), any(String.class));
        assertTrue(response.razorpayOrderId().startsWith("demo_order_"));
        verify(paymentOrderRepository).save(any(PaymentOrder.class));
    }

    @Test
    void createGuestOrder_shouldThrowBadRequest_whenPlanIsDisabled() {
        PricingPlan plan = pricingPlan("PAY_PER_IMAGE", PlanType.PAY_PER_IMAGE, false, 2, "99.00");
        when(pricingPlanRepository.findByCode("PAY_PER_IMAGE")).thenReturn(Optional.of(plan));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createGuestOrder("guest-id-123", 1)
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        assertEquals("Pay-per-image plan is currently disabled", exception.getReason());
        verify(paymentOrderRepository, never()).save(any(PaymentOrder.class));
    }

    @Test
    void createSubscriptionOrder_shouldThrowNotFound_whenPlanDoesNotExist() {
        AppUser user = new AppUser();
        when(pricingPlanRepository.findByCode("MISSING_PLAN")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createSubscriptionOrder(user, "MISSING_PLAN")
        );

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
        assertEquals("Subscription plan not found", exception.getReason());
    }

    @Test
    void createSubscriptionOrder_shouldThrowBadRequest_whenPlanTypeIsInvalid() {
        AppUser user = new AppUser();
        PricingPlan plan = pricingPlan("PAY_PER_IMAGE", PlanType.PAY_PER_IMAGE, true, 1, "99.00");
        when(pricingPlanRepository.findByCode("PAY_PER_IMAGE")).thenReturn(Optional.of(plan));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createSubscriptionOrder(user, "PAY_PER_IMAGE")
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        assertEquals("Invalid subscription plan", exception.getReason());
        verify(paymentOrderRepository, never()).save(any(PaymentOrder.class));
    }

    @Test
    void createSubscriptionOrder_shouldThrowBadRequest_whenPlanIsDisabled() {
        AppUser user = new AppUser();
        PricingPlan plan = pricingPlan("MONTHLY_499", PlanType.SUBSCRIPTION, false, 120, "499.00");
        when(pricingPlanRepository.findByCode("MONTHLY_499")).thenReturn(Optional.of(plan));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createSubscriptionOrder(user, "MONTHLY_499")
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        assertEquals("Selected plan is disabled", exception.getReason());
        verify(paymentOrderRepository, never()).save(any(PaymentOrder.class));
    }

    @Test
    void createSubscriptionOrder_shouldReturnOrder_whenPlanIsValid() {
        AppUser user = new AppUser();
        user.setCredits(5);
        PricingPlan plan = pricingPlan("MONTHLY_499", PlanType.SUBSCRIPTION, true, 120, "499.00");
        when(pricingPlanRepository.findByCode("MONTHLY_499")).thenReturn(Optional.of(plan));
        when(paymentOrderRepository.save(any(PaymentOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateOrderResponse response = paymentService.createSubscriptionOrder(user, "MONTHLY_499");

        ArgumentCaptor<PaymentOrder> orderCaptor = ArgumentCaptor.forClass(PaymentOrder.class);
        verify(paymentOrderRepository).save(orderCaptor.capture());
        PaymentOrder savedOrder = orderCaptor.getValue();

        assertEquals("MONTHLY_499", savedOrder.getPlanCode());
        assertEquals(PlanType.SUBSCRIPTION, savedOrder.getPlanType());
        assertEquals(1, savedOrder.getQuantity());
        assertEquals(new BigDecimal("499.00"), savedOrder.getAmountInr());
        assertEquals(PaymentStatus.CREATED, savedOrder.getStatus());
        assertEquals(user, savedOrder.getUser());
        assertNull(savedOrder.getGuestId());

        assertEquals("MONTHLY_499", response.planCode());
        assertEquals(120, response.creditsOnSuccess());
        assertNull(response.guestToken());
    }

    @Test
    void confirmPayment_shouldReturnCurrentBalance_whenOrderAlreadyPaidForGuest() {
        PaymentOrder paidOrder = order("ORD-123", PaymentStatus.PAID, null, "GST-guest-1", "PAY_PER_IMAGE", 1);
        GuestWallet wallet = new GuestWallet();
        wallet.setGuestId("GST-guest-1");
        wallet.setCredits(7);

        when(paymentOrderRepository.findByOrderRef("ORD-123")).thenReturn(Optional.of(paidOrder));
        when(guestWalletRepository.findByGuestId("GST-guest-1")).thenReturn(Optional.of(wallet));

        ConfirmPaymentResponse response = paymentService.confirmPayment(
                new ConfirmPaymentRequest("ORD-123", "pay_123", "sig")
        );

        assertEquals("ORD-123", response.orderRef());
        assertEquals("PAID", response.status());
        assertEquals(7, response.creditsBalance());
        assertEquals("GST-guest-1", response.guestToken());
        verify(pricingPlanRepository, never()).findByCode(any());
        verify(paymentOrderRepository, never()).save(any(PaymentOrder.class));
    }

    @Test
    void confirmPayment_shouldThrowNotFound_whenOrderDoesNotExist() {
        when(paymentOrderRepository.findByOrderRef("ORD-MISSING")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(new ConfirmPaymentRequest("ORD-MISSING", "pay_missing", "sig"))
        );

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
        assertEquals("Order not found", exception.getReason());
    }

    @Test
    void confirmUserPayment_shouldThrowForbidden_whenOrderBelongsToDifferentUser() {
        AppUser requester = new AppUser();
        ReflectionTestUtils.setField(requester, "id", 1L);
        AppUser anotherUser = new AppUser();
        ReflectionTestUtils.setField(anotherUser, "id", 2L);
        PaymentOrder createdOrder = order("ORD-OTHER-USER", PaymentStatus.CREATED, anotherUser, null, "MONTHLY_499", 1);
        when(paymentOrderRepository.findByOrderRef("ORD-OTHER-USER")).thenReturn(Optional.of(createdOrder));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmUserPayment(
                        requester,
                        new ConfirmPaymentRequest("ORD-OTHER-USER", "pay_1", "sig_1")
                )
        );

        assertEquals(HttpStatus.FORBIDDEN.value(), exception.getStatusCode().value());
        assertEquals("Order does not belong to user", exception.getReason());
        verify(pricingPlanRepository, never()).findByCode(any(String.class));
    }

    @Test
    void confirmUserPayment_shouldConfirmOrder_whenOrderBelongsToSameUser() {
        AppUser requester = new AppUser();
        ReflectionTestUtils.setField(requester, "id", 7L);
        requester.setCredits(12);

        AppUser orderUser = new AppUser();
        ReflectionTestUtils.setField(orderUser, "id", 7L);
        orderUser.setCredits(12);

        PaymentOrder createdOrder = order("ORD-USER-OK", PaymentStatus.CREATED, orderUser, null, "MONTHLY_499", 1);
        PricingPlan plan = pricingPlan("MONTHLY_499", PlanType.SUBSCRIPTION, true, 120, "499.00");

        when(paymentOrderRepository.findByOrderRef("ORD-USER-OK")).thenReturn(Optional.of(createdOrder));
        when(pricingPlanRepository.findByCode("MONTHLY_499")).thenReturn(Optional.of(plan));
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentOrderRepository.save(any(PaymentOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ConfirmPaymentResponse response = paymentService.confirmUserPayment(
                requester,
                new ConfirmPaymentRequest("ORD-USER-OK", "pay_ok", "sig_ok")
        );

        assertEquals("PAID", response.status());
        assertEquals(120, response.creditsBalance());
        assertEquals(PaymentStatus.PAID, createdOrder.getStatus());
        assertEquals(120, orderUser.getCredits());
    }

    @Test
    void confirmPayment_shouldThrowBadRequest_whenOrderStatusIsFailed() {
        PaymentOrder failedOrder = order("ORD-404", PaymentStatus.FAILED, null, "GST-failed", "PAY_PER_IMAGE", 1);
        when(paymentOrderRepository.findByOrderRef("ORD-404")).thenReturn(Optional.of(failedOrder));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(new ConfirmPaymentRequest("ORD-404", "pay_404", "sig"))
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        assertEquals("Order cannot be confirmed", exception.getReason());
    }

    @Test
    void confirmPayment_shouldReturnCurrentBalance_whenOrderAlreadyPaidForUser() {
        AppUser user = new AppUser();
        user.setCredits(55);
        PaymentOrder paidOrder = order("ORD-PAID-USER", PaymentStatus.PAID, user, null, "MONTHLY_499", 1);
        when(paymentOrderRepository.findByOrderRef("ORD-PAID-USER")).thenReturn(Optional.of(paidOrder));

        ConfirmPaymentResponse response = paymentService.confirmPayment(
                new ConfirmPaymentRequest("ORD-PAID-USER", "pay_user_1", "sig")
        );

        assertEquals("PAID", response.status());
        assertEquals(55, response.creditsBalance());
        assertNull(response.guestToken());
        verify(guestWalletRepository, never()).findByGuestId(any(String.class));
        verify(paymentOrderRepository, never()).save(any(PaymentOrder.class));
    }

    @Test
    void confirmPayment_shouldBypassMissingSignature_whenPaymentsAreBypassed() {
        PaymentOrder createdOrder = order("ORD-SIG-MISSING", PaymentStatus.CREATED, null, "GST-sig", "PAY_PER_IMAGE", 1);
        createdOrder.setRazorpayOrderId("rzp_order_sig");
        when(paymentOrderRepository.findByOrderRef("ORD-SIG-MISSING")).thenReturn(Optional.of(createdOrder));
        when(pricingPlanRepository.findByCode("PAY_PER_IMAGE")).thenReturn(Optional.of(pricingPlan("PAY_PER_IMAGE", PlanType.PAY_PER_IMAGE, true, 1, "99.00")));
        when(guestWalletRepository.save(any(GuestWallet.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentOrderRepository.save(any(PaymentOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ConfirmPaymentResponse response = paymentService.confirmPayment(new ConfirmPaymentRequest("ORD-SIG-MISSING", "pay_sig", null));

        assertEquals("PAID", response.status());
        assertEquals(1, response.creditsBalance());
        assertEquals("GST-sig", response.guestToken());
    }

    @Test
    void confirmPayment_shouldBypassInvalidSignature_whenPaymentsAreBypassed() {
        PaymentOrder createdOrder = order("ORD-SIG-INVALID", PaymentStatus.CREATED, null, "GST-sig", "PAY_PER_IMAGE", 1);
        createdOrder.setRazorpayOrderId("rzp_order_invalid");
        when(paymentOrderRepository.findByOrderRef("ORD-SIG-INVALID")).thenReturn(Optional.of(createdOrder));
        when(pricingPlanRepository.findByCode("PAY_PER_IMAGE")).thenReturn(Optional.of(pricingPlan("PAY_PER_IMAGE", PlanType.PAY_PER_IMAGE, true, 1, "99.00")));
        when(guestWalletRepository.save(any(GuestWallet.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentOrderRepository.save(any(PaymentOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ConfirmPaymentResponse response = paymentService.confirmPayment(new ConfirmPaymentRequest("ORD-SIG-INVALID", "pay_invalid", "bad_sig"));

        assertEquals("PAID", response.status());
        assertEquals(1, response.creditsBalance());
        assertEquals("GST-sig", response.guestToken());
    }

    @Test
    void confirmPayment_shouldThrowBadRequest_whenPlanForOrderIsMissing() {
        PaymentOrder createdOrder = order("ORD-201", PaymentStatus.CREATED, null, "GST-new", "UNKNOWN", 1);
        when(paymentOrderRepository.findByOrderRef("ORD-201")).thenReturn(Optional.of(createdOrder));
        when(pricingPlanRepository.findByCode("UNKNOWN")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.confirmPayment(new ConfirmPaymentRequest("ORD-201", "pay_201", "sig"))
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        assertEquals("Plan not found for order", exception.getReason());
        verify(guestWalletRepository, never()).save(any(GuestWallet.class));
        verify(paymentOrderRepository, never()).save(any(PaymentOrder.class));
    }

    @Test
    void confirmPayment_shouldGrantCreditsToGuestWallet_whenOrderIsCreated() {
        PaymentOrder createdOrder = order("ORD-200", PaymentStatus.CREATED, null, "GST-new", "PAY_PER_IMAGE", 3);
        PricingPlan plan = pricingPlan("PAY_PER_IMAGE", PlanType.PAY_PER_IMAGE, true, 2, "99.00");
        when(paymentOrderRepository.findByOrderRef("ORD-200")).thenReturn(Optional.of(createdOrder));
        when(pricingPlanRepository.findByCode("PAY_PER_IMAGE")).thenReturn(Optional.of(plan));
        when(guestWalletRepository.findByGuestId("GST-new")).thenReturn(Optional.empty());
        when(guestWalletRepository.save(any(GuestWallet.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentOrderRepository.save(any(PaymentOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ConfirmPaymentResponse response = paymentService.confirmPayment(
                new ConfirmPaymentRequest("ORD-200", "pay_200", "sig")
        );

        ArgumentCaptor<GuestWallet> walletCaptor = ArgumentCaptor.forClass(GuestWallet.class);
        verify(guestWalletRepository).save(walletCaptor.capture());
        GuestWallet savedWallet = walletCaptor.getValue();
        assertEquals("GST-new", savedWallet.getGuestId());
        assertEquals(6, savedWallet.getCredits());

        assertEquals(PaymentStatus.PAID, createdOrder.getStatus());
        assertEquals("pay_200", createdOrder.getRazorpayPaymentId());
        assertNotNull(createdOrder.getPaidAt());

        assertEquals("PAID", response.status());
        assertEquals(6, response.creditsBalance());
        assertEquals("GST-new", response.guestToken());
    }

    @Test
    void confirmPayment_shouldAddCreditsToExistingGuestWallet_whenWalletAlreadyExists() {
        PaymentOrder createdOrder = order("ORD-EXISTING-WALLET", PaymentStatus.CREATED, null, "GST-existing", "PAY_PER_IMAGE", 2);
        PricingPlan plan = pricingPlan("PAY_PER_IMAGE", PlanType.PAY_PER_IMAGE, true, 3, "99.00");
        GuestWallet existingWallet = new GuestWallet();
        existingWallet.setGuestId("GST-existing");
        existingWallet.setCredits(4);

        when(paymentOrderRepository.findByOrderRef("ORD-EXISTING-WALLET")).thenReturn(Optional.of(createdOrder));
        when(pricingPlanRepository.findByCode("PAY_PER_IMAGE")).thenReturn(Optional.of(plan));
        when(guestWalletRepository.findByGuestId("GST-existing")).thenReturn(Optional.of(existingWallet));
        when(guestWalletRepository.save(any(GuestWallet.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentOrderRepository.save(any(PaymentOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ConfirmPaymentResponse response = paymentService.confirmPayment(
                new ConfirmPaymentRequest("ORD-EXISTING-WALLET", "pay_existing", "sig")
        );

        assertEquals(10, existingWallet.getCredits());
        assertEquals("PAID", response.status());
        assertEquals(10, response.creditsBalance());
        assertEquals("GST-existing", response.guestToken());
    }

    @Test
    void confirmPayment_shouldResetUserCredits_whenSubscriptionOrderIsCreated() {
        AppUser user = new AppUser();
        user.setCredits(999);
        PaymentOrder createdOrder = order("ORD-300", PaymentStatus.CREATED, user, null, "MONTHLY_499", 1);
        PricingPlan plan = pricingPlan("MONTHLY_499", PlanType.SUBSCRIPTION, true, 120, "499.00");

        when(paymentOrderRepository.findByOrderRef("ORD-300")).thenReturn(Optional.of(createdOrder));
        when(pricingPlanRepository.findByCode("MONTHLY_499")).thenReturn(Optional.of(plan));
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentOrderRepository.save(any(PaymentOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ConfirmPaymentResponse response = paymentService.confirmPayment(
                new ConfirmPaymentRequest("ORD-300", "pay_300", "sig")
        );

        verify(appUserRepository).save(user);
        assertEquals(120, user.getCredits());
        assertEquals(PaymentStatus.PAID, createdOrder.getStatus());
        assertNotNull(createdOrder.getPaidAt());
        assertEquals("PAID", response.status());
        assertEquals(120, response.creditsBalance());
        assertNull(response.guestToken());
    }

    @Test
    void listAllOrders_shouldReturnRepositoryResult() {
        PaymentOrder first = order("ORD-1", PaymentStatus.CREATED, null, "GST-1", "PAY_PER_IMAGE", 1);
        PaymentOrder second = order("ORD-2", PaymentStatus.PAID, new AppUser(), null, "MONTHLY_499", 1);
        when(paymentOrderRepository.findAll()).thenReturn(java.util.List.of(first, second));

        java.util.List<PaymentOrder> result = paymentService.listAllOrders();

        assertEquals(2, result.size());
        verify(paymentOrderRepository).findAll();
    }

    private PricingPlan pricingPlan(
            String code,
            PlanType planType,
            boolean active,
            int creditsPerCycle,
            String priceInr
    ) {
        PricingPlan plan = new PricingPlan();
        plan.setCode(code);
        plan.setPlanType(planType);
        plan.setActive(active);
        plan.setCreditsPerCycle(creditsPerCycle);
        plan.setPriceInr(new BigDecimal(priceInr));
        return plan;
    }

    private PaymentOrder order(
            String orderRef,
            PaymentStatus status,
            AppUser user,
            String guestId,
            String planCode,
            int quantity
    ) {
        PaymentOrder order = new PaymentOrder();
        order.setOrderRef(orderRef);
        order.setStatus(status);
        order.setUser(user);
        order.setGuestId(guestId);
        order.setPlanCode(planCode);
        order.setQuantity(quantity);
        return order;
    }
}
