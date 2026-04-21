package com.example.MehdiDemoApplication.Seeder;

import com.example.MehdiDemoApplication.model.PricingPlan;
import com.example.MehdiDemoApplication.repository.PricingPlanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PricingPlanSeederTest {

    @Mock
    private PricingPlanRepository pricingPlanRepository;

    private PricingPlanSeeder pricingPlanSeeder;

    @BeforeEach
    void setUp() {
        pricingPlanSeeder = new PricingPlanSeeder(pricingPlanRepository);
    }

    @Test
    void seed_shouldCreateAllDefaultPlans_whenMissing() {
        when(pricingPlanRepository.findByCode(anyString())).thenReturn(java.util.Optional.empty());

        pricingPlanSeeder.seed();

        ArgumentCaptor<PricingPlan> planCaptor = ArgumentCaptor.forClass(PricingPlan.class);
        verify(pricingPlanRepository, times(5)).save(planCaptor.capture());
        Set<String> createdCodes = planCaptor.getAllValues().stream()
                .map(PricingPlan::getCode)
                .collect(java.util.stream.Collectors.toSet());
        assertEquals(Set.of("PAY_PER_IMAGE", "TIER1", "TIER2", "TIER3", "TIER4"), createdCodes);
    }

    @Test
    void seed_shouldBeIdempotent_whenPlansAlreadyExist() {
        when(pricingPlanRepository.findByCode(anyString())).thenReturn(java.util.Optional.of(new PricingPlan()));

        pricingPlanSeeder.seed();

        verify(pricingPlanRepository, never()).save(any(PricingPlan.class));
    }

    @Test
    void seed_shouldCreateOnlyMissingPlans_whenPartiallySeeded() {
        when(pricingPlanRepository.findByCode(anyString())).thenAnswer(invocation -> {
            String code = invocation.getArgument(0);
            if ("PAY_PER_IMAGE".equals(code)) {
                return java.util.Optional.of(new PricingPlan());
            }
            return java.util.Optional.empty();
        });

        pricingPlanSeeder.seed();

        ArgumentCaptor<PricingPlan> planCaptor = ArgumentCaptor.forClass(PricingPlan.class);
        verify(pricingPlanRepository, times(4)).save(planCaptor.capture());
        Set<String> createdCodes = planCaptor.getAllValues().stream()
                .map(PricingPlan::getCode)
                .collect(java.util.stream.Collectors.toSet());
        assertFalse(createdCodes.contains("PAY_PER_IMAGE"));
        assertEquals(4, createdCodes.size());
    }
}
