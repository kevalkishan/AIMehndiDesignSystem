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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PricingPlanRepository pricingPlanRepository;
    private final PaymentOrderRepository paymentOrderRepository;
    private final GuestWalletRepository guestWalletRepository;
    private final AppUserRepository appUserRepository;
    private final RazorpayService razorpayService;

    @Value("${app.razorpay.key-id:${app.mock.razorpay.key-id}}")
    private String razorpayKeyId;

    @Value("${app.razorpay.signature-validation-enabled:${app.mock.razorpay.signature-validation-enabled:false}}")
    private boolean signatureValidationEnabled;

    @Value("${app.payments.bypass:true}")
    private boolean paymentsBypass;

    public PaymentService(PricingPlanRepository pricingPlanRepository,
                          PaymentOrderRepository paymentOrderRepository,
                          GuestWalletRepository guestWalletRepository,
                          AppUserRepository appUserRepository,
                          RazorpayService razorpayService) {
        this.pricingPlanRepository = pricingPlanRepository;
        this.paymentOrderRepository = paymentOrderRepository;
        this.guestWalletRepository = guestWalletRepository;
        this.appUserRepository = appUserRepository;
        this.razorpayService = razorpayService;
    }

    @Transactional
    public CreateOrderResponse createGuestOrder(String guestId,int quantity) {
        log.info("Creating guest order quantity={}", quantity);
        PricingPlan plan = pricingPlanRepository.findByCode("PAY_PER_IMAGE")
                .orElseThrow(() -> {
                    log.error("Guest order failed because PAY_PER_IMAGE plan is missing");
                    return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pay-per-image plan missing");
                });
        if (!plan.isActive()) {
            log.warn("Guest order failed because PAY_PER_IMAGE plan is disabled");
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pay-per-image plan is currently disabled");
        }

        PaymentOrder order = buildOrder(plan, quantity, null);
        order.setGuestId(guestId);
        order.setRazorpayOrderId(createRazorpayOrderId(order));
        paymentOrderRepository.save(order);
        log.info("Guest order created orderRef={} guestId={} amountInr={}",
                order.getOrderRef(), maskToken(order.getGuestId()), order.getAmountInr());
        return toCreateOrderResponse(order, plan, quantity * plan.getCreditsPerCycle());
    }

    @Transactional
    public CreateOrderResponse createSubscriptionOrder(AppUser user, String planCode) {
        log.info("Creating subscription order userId={} planCode={}", user.getId(), planCode);
        PricingPlan plan = pricingPlanRepository.findByCode(planCode)
                .orElseThrow(() -> {
                    log.warn("Subscription order failed userId={} planCode={} because plan was not found", user.getId(), planCode);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Subscription plan not found");
                });
        if (plan.getPlanType() != PlanType.SUBSCRIPTION) {
            log.warn("Subscription order failed userId={} planCode={} because plan type is {}",
                    user.getId(), planCode, plan.getPlanType());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid subscription plan");
        }
        if (!plan.isActive()) {
            log.warn("Subscription order failed userId={} planCode={} because plan is disabled", user.getId(), planCode);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected plan is disabled");
        }

        PaymentOrder order = buildOrder(plan, 1, user);
        order.setRazorpayOrderId(createRazorpayOrderId(order));
        paymentOrderRepository.save(order);
        log.info("Subscription order created orderRef={} userId={} amountInr={}",
                order.getOrderRef(), user.getId(), order.getAmountInr());
        return toCreateOrderResponse(order, plan, plan.getCreditsPerCycle());
    }

    @Transactional
    public ConfirmPaymentResponse confirmPayment(ConfirmPaymentRequest request) {
        log.info("Confirming payment for orderRef={}", request.orderRef());
        return confirmOrder(findOrderOrThrow(request.orderRef()), request);
    }

    @Transactional
    public ConfirmPaymentResponse confirmGuestPayment(String guestId, ConfirmPaymentRequest request) {
        log.info("Confirming guest payment guestId={} orderRef={}", maskToken(guestId), request.orderRef());
        PaymentOrder order = findOrderOrThrow(request.orderRef());
        if (order.getUser() != null || order.getGuestId() == null || !order.getGuestId().equals(guestId)) {
            log.warn("Guest payment confirmation rejected guestId={} orderRef={} orderGuestId={}",
                    maskToken(guestId), request.orderRef(), maskToken(order.getGuestId()));
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Order does not belong to guest");
        }
        return confirmOrder(order, request);
    }

    @Transactional
    public ConfirmPaymentResponse confirmUserPayment(AppUser user, ConfirmPaymentRequest request) {
        log.info("Confirming user payment userId={} orderRef={}", user.getId(), request.orderRef());
        PaymentOrder order = findOrderOrThrow(request.orderRef());
        Long requesterId = user.getId();
        Long orderUserId = order.getUser() != null ? order.getUser().getId() : null;
        if (orderUserId == null || requesterId == null || !orderUserId.equals(requesterId)) {
            log.warn("User payment confirmation rejected userId={} orderRef={} orderUserId={}",
                    requesterId, request.orderRef(), orderUserId);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Order does not belong to user");
        }
        return confirmOrder(order, request);
    }

    private PaymentOrder findOrderOrThrow(String orderRef) {
        return paymentOrderRepository.findByOrderRef(orderRef)
                .orElseThrow(() -> {
                    log.warn("Payment confirmation failed because orderRef={} was not found", orderRef);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found");
                });
    }

    private ConfirmPaymentResponse confirmOrder(PaymentOrder order, ConfirmPaymentRequest request) {
        if (order.getStatus() == PaymentStatus.PAID) {
            int currentBalance = currentCredits(order);
            log.info("Payment already confirmed for orderRef={} currentBalance={}", order.getOrderRef(), currentBalance);
            return new ConfirmPaymentResponse(order.getOrderRef(), order.getStatus().name(), currentBalance, order.getGuestId());
        }

        if (order.getStatus() != PaymentStatus.CREATED) {
            log.warn("Payment confirmation rejected for orderRef={} because status={}", order.getOrderRef(), order.getStatus());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order cannot be confirmed");
        }
        validateSignatureIfNeeded(order, request);

        PricingPlan plan = pricingPlanRepository.findByCode(order.getPlanCode())
                .orElseThrow(() -> {
                    log.error("Payment confirmation failed for orderRef={} because planCode={} not found",
                            order.getOrderRef(), order.getPlanCode());
                    return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Plan not found for order");
                });
        int creditsToGrant = order.getQuantity() * plan.getCreditsPerCycle();

        order.setRazorpayPaymentId(request.razorpayPaymentId());
        order.setStatus(PaymentStatus.PAID);
        order.setPaidAt(LocalDateTime.now());

        int creditsBalance;
        if (order.getUser() == null) {
            GuestWallet wallet = guestWalletRepository.findByGuestId(order.getGuestId())
                    .orElseGet(() -> {
                        GuestWallet newWallet = new GuestWallet();
                        newWallet.setGuestId(order.getGuestId());
                        newWallet.setCredits(0);
                        log.info("Creating new guest wallet for guestId={}", maskToken(order.getGuestId()));
                        return newWallet;
                    });
            wallet.setCredits(wallet.getCredits() + creditsToGrant);
            guestWalletRepository.save(wallet);
            creditsBalance = wallet.getCredits();
            log.info("Guest credits updated guestId={} creditsBalance={} orderRef={}",
                    maskToken(order.getGuestId()), creditsBalance, order.getOrderRef());
        } else {
            AppUser user = order.getUser();
            // Subscription cycles do not roll over: each successful cycle resets available credits.
            user.setCredits(creditsToGrant);
            appUserRepository.save(user);
            creditsBalance = user.getCredits();
            log.info("User credits reset userId={} creditsBalance={} orderRef={}",
                    user.getId(), creditsBalance, order.getOrderRef());
        }
        paymentOrderRepository.save(order);
        log.info("Payment confirmed orderRef={} status={} creditsGranted={}",
                order.getOrderRef(), order.getStatus(), creditsToGrant);
        return new ConfirmPaymentResponse(order.getOrderRef(), order.getStatus().name(), creditsBalance, order.getGuestId());
    }

    @Transactional(readOnly = true)
    public List<PaymentOrder> listAllOrders() {
        List<PaymentOrder> orders = paymentOrderRepository.findAll();
        log.info("Fetched all payment orders count={}", orders.size());
        return orders;
    }

    private PaymentOrder buildOrder(PricingPlan plan, int quantity, AppUser user) {
        PaymentOrder order = new PaymentOrder();
        order.setOrderRef("ORD-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        order.setPlanCode(plan.getCode());
        order.setPlanType(plan.getPlanType());
        order.setQuantity(quantity);
        order.setAmountInr(plan.getPriceInr().multiply(BigDecimal.valueOf(quantity)));
        order.setStatus(PaymentStatus.CREATED);
        order.setUser(user);
        return order;
    }

    private CreateOrderResponse toCreateOrderResponse(PaymentOrder order, PricingPlan plan, int creditsOnSuccess) {
        return new CreateOrderResponse(
                order.getOrderRef(),
                order.getRazorpayOrderId(),
                razorpayKeyId,
                order.getAmountInr(),
                plan.getCode(),
                creditsOnSuccess,
                order.getGuestId()
        );
    }

    private int currentCredits(PaymentOrder order) {
        if (order.getUser() != null) {
            return order.getUser().getCredits();
        }
        return guestWalletRepository.findByGuestId(order.getGuestId()).map(GuestWallet::getCredits).orElse(0);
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

    private void validateSignatureIfNeeded(PaymentOrder order, ConfirmPaymentRequest request) {
        if (paymentsBypass) {
            log.info("Payment bypass enabled for orderRef={}", order.getOrderRef());
            return;
        }
        if (!signatureValidationEnabled && !razorpayService.isEnabled()) {
            return;
        }
        if (request.razorpaySignature() == null || request.razorpaySignature().isBlank()) {
            log.warn("Payment confirmation rejected for orderRef={} due to missing razorpaySignature", order.getOrderRef());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing Razorpay signature");
        }
        boolean validSignature = razorpayService.verifyPaymentSignature(
                order.getRazorpayOrderId(),
                request.razorpayPaymentId(),
                request.razorpaySignature()
        );
        if (!validSignature) {
            log.warn("Payment confirmation rejected for orderRef={} due to signature mismatch", order.getOrderRef());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Razorpay signature");
        }
    }

    private String createRazorpayOrderId(PaymentOrder order) {
        if (paymentsBypass) {
            return "demo_order_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        }
        if (!razorpayService.isEnabled()) {
            return "rzp_order_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        }
        try {
            return razorpayService.createOrderId(order.getAmountInr(), order.getOrderRef());
        } catch (ResponseStatusException ex) {
            log.error("Failed to create Razorpay order for orderRef={} amountInr={}", order.getOrderRef(), order.getAmountInr());
            throw ex;
        }
    }
}
