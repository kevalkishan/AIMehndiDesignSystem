package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.dto.PlanResponse;
import com.example.MehdiDemoApplication.dto.UpdatePlanRequest;
import com.example.MehdiDemoApplication.model.PricingPlan;
import com.example.MehdiDemoApplication.repository.PricingPlanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PlanService {

    private static final Logger log = LoggerFactory.getLogger(PlanService.class);

    private final PricingPlanRepository pricingPlanRepository;

    public PlanService(PricingPlanRepository pricingPlanRepository) {
        this.pricingPlanRepository = pricingPlanRepository;
    }
    //TODO use Redis Cache Here
    @Transactional(readOnly = true)
    public List<PlanResponse> getActivePlans() {
        List<PlanResponse> plans = pricingPlanRepository.findByActiveTrueOrderByPriceInrAsc()
                .stream()
                .map(this::toResponse)
                .toList();
        log.info("Fetched active plans count={}", plans.size());
        return plans;
    }

    @Transactional(readOnly = true)
    public List<PlanResponse> getAllPlans() {
        List<PlanResponse> plans = pricingPlanRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
        log.info("Fetched all plans count={}", plans.size());
        return plans;
    }

    @Transactional
    public PlanResponse updatePlan(String code, UpdatePlanRequest request) {
        log.info("Updating plan code={}", code);
        PricingPlan plan = pricingPlanRepository.findByCode(code)
                .orElseThrow(() -> {
                    log.warn("Plan update failed because code={} was not found", code);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found");
                });

        if (request.displayName() != null && !request.displayName().isBlank()) {
            plan.setDisplayName(request.displayName().trim());
        }
        if (request.creditsPerCycle() != null) {
            plan.setCreditsPerCycle(request.creditsPerCycle());
        }
        if (request.priceInr() != null) {
            plan.setPriceInr(request.priceInr());
        }
        if (request.active() != null) {
            plan.setActive(request.active());
        }
        pricingPlanRepository.save(plan);
        log.info("Plan updated code={} displayName={} creditsPerCycle={} active={}",
                plan.getCode(), plan.getDisplayName(), plan.getCreditsPerCycle(), plan.isActive());
        return toResponse(plan);
    }

    private PlanResponse toResponse(PricingPlan p) {
        return new PlanResponse(
                p.getCode(),
                p.getDisplayName(),
                p.getPlanType().name(),
                p.getCreditsPerCycle(),
                p.getPriceInr(),
                p.isActive()
        );
    }
}
