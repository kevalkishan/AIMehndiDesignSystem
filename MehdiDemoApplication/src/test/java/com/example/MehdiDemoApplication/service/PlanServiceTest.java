package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.dto.PlanResponse;
import com.example.MehdiDemoApplication.dto.UpdatePlanRequest;
import com.example.MehdiDemoApplication.model.PlanType;
import com.example.MehdiDemoApplication.model.PricingPlan;
import com.example.MehdiDemoApplication.repository.PricingPlanRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanServiceTest {

    @Mock
    private PricingPlanRepository pricingPlanRepository;

    @InjectMocks
    private PlanService planService;

    @Test
    void getActivePlans_shouldMapRepositoryResultToPlanResponses() {
        PricingPlan first = pricingPlan("PAY_PER_IMAGE", "Pay As You Go", PlanType.PAY_PER_IMAGE, 1, "99.00", true);
        PricingPlan second = pricingPlan("MONTHLY_499", "Monthly", PlanType.SUBSCRIPTION, 120, "499.00", true);
        when(pricingPlanRepository.findByActiveTrueOrderByPriceInrAsc()).thenReturn(List.of(first, second));

        List<PlanResponse> result = planService.getActivePlans();

        assertEquals(2, result.size());
        assertEquals("PAY_PER_IMAGE", result.get(0).code());
        assertEquals("PAY_PER_IMAGE", result.get(0).planType());
        assertEquals(new BigDecimal("99.00"), result.get(0).priceInr());
        assertEquals("MONTHLY_499", result.get(1).code());
        assertEquals("SUBSCRIPTION", result.get(1).planType());
    }

    @Test
    void getAllPlans_shouldMapAllRepositoryResults() {
        PricingPlan disabledPlan = pricingPlan("LEGACY_299", "Legacy", PlanType.SUBSCRIPTION, 50, "299.00", false);
        when(pricingPlanRepository.findAll()).thenReturn(List.of(disabledPlan));

        List<PlanResponse> result = planService.getAllPlans();

        assertEquals(1, result.size());
        assertEquals("LEGACY_299", result.getFirst().code());
        assertEquals("Legacy", result.getFirst().displayName());
        assertEquals(false, result.getFirst().active());
    }

    @Test
    void updatePlan_shouldUpdateOnlyProvidedFields() {
        PricingPlan existing = pricingPlan("MONTHLY_499", "Monthly", PlanType.SUBSCRIPTION, 120, "499.00", true);
        when(pricingPlanRepository.findByCode("MONTHLY_499")).thenReturn(Optional.of(existing));
        when(pricingPlanRepository.save(any(PricingPlan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdatePlanRequest request = new UpdatePlanRequest("  Premium Monthly  ", 200, null, false);
        PlanResponse response = planService.updatePlan("MONTHLY_499", request);

        assertEquals("Premium Monthly", existing.getDisplayName());
        assertEquals(200, existing.getCreditsPerCycle());
        assertEquals(new BigDecimal("499.00"), existing.getPriceInr());
        assertEquals(false, existing.isActive());
        assertEquals("Premium Monthly", response.displayName());
        assertEquals(200, response.creditsPerCycle());
        verify(pricingPlanRepository).save(existing);
    }

    @Test
    void updatePlan_shouldThrowNotFound_whenCodeDoesNotExist() {
        when(pricingPlanRepository.findByCode("MISSING")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> planService.updatePlan("MISSING", new UpdatePlanRequest("Name", 10, new BigDecimal("10.00"), true))
        );

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
        assertEquals("Plan not found", exception.getReason());
    }

    private PricingPlan pricingPlan(
            String code,
            String displayName,
            PlanType planType,
            int creditsPerCycle,
            String priceInr,
            boolean active
    ) {
        PricingPlan plan = new PricingPlan();
        plan.setCode(code);
        plan.setDisplayName(displayName);
        plan.setPlanType(planType);
        plan.setCreditsPerCycle(creditsPerCycle);
        plan.setPriceInr(new BigDecimal(priceInr));
        plan.setActive(active);
        return plan;
    }
}
