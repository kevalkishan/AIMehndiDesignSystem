package com.example.MehdiDemoApplication.repository;

import com.example.MehdiDemoApplication.model.PlanType;
import com.example.MehdiDemoApplication.model.PricingPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PricingPlanRepository extends JpaRepository<PricingPlan, Long> {
    Optional<PricingPlan> findByCode(String code);
    List<PricingPlan> findByActiveTrueOrderByPriceInrAsc();
    List<PricingPlan> findByPlanTypeAndActiveTrueOrderByPriceInrAsc(PlanType planType);
}
