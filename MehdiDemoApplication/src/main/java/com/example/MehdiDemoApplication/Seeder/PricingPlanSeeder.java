package com.example.MehdiDemoApplication.Seeder;

import com.example.MehdiDemoApplication.model.PlanType;
import com.example.MehdiDemoApplication.model.PricingPlan;
import com.example.MehdiDemoApplication.repository.PricingPlanRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class PricingPlanSeeder {

    private final PricingPlanRepository pricingPlanRepository;

    public PricingPlanSeeder(PricingPlanRepository pricingPlanRepository) {
        this.pricingPlanRepository = pricingPlanRepository;
    }

    public void seed() {
        for (PlanSeed planSeed : defaultPlans()) {
            createPlanIfMissing(
                    planSeed.code(),
                    planSeed.displayName(),
                    planSeed.planType(),
                    planSeed.credits(),
                    planSeed.priceInr(),
                    planSeed.active()
            );
        }
    }

    private void createPlanIfMissing(String code,
                                     String displayName,
                                     PlanType planType,
                                     int credits,
                                     BigDecimal priceInr,
                                     boolean active) {
        if (pricingPlanRepository.findByCode(code).isPresent()) {
            return;
        }

        PricingPlan plan = new PricingPlan();
        plan.setCode(code);
        plan.setDisplayName(displayName);
        plan.setPlanType(planType);
        plan.setCreditsPerCycle(credits);
        plan.setPriceInr(priceInr);
        plan.setActive(active);
        pricingPlanRepository.save(plan);
    }

    private List<PlanSeed> defaultPlans() {
        return List.of(
                new PlanSeed("PAY_PER_IMAGE", "Pay Per Image", PlanType.PAY_PER_IMAGE, 1, new BigDecimal("10.00"), true),
                new PlanSeed("TIER1", "Monthly 20 Images", PlanType.SUBSCRIPTION, 20, new BigDecimal("149.00"), true),
                new PlanSeed("TIER2", "Monthly 50 Images", PlanType.SUBSCRIPTION, 50, new BigDecimal("299.00"), true),
                new PlanSeed("TIER3", "Monthly 100 Images", PlanType.SUBSCRIPTION, 100, new BigDecimal("499.00"), true),
                new PlanSeed("TIER4", "Monthly 500 Images", PlanType.SUBSCRIPTION, 500, new BigDecimal("1999.00"), true)
        );
    }

    private record PlanSeed(String code,
                            String displayName,
                            PlanType planType,
                            int credits,
                            BigDecimal priceInr,
                            boolean active) {
    }
}
