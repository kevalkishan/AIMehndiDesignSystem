package com.example.MehdiDemoApplication.Seeder;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SeedOrchestratorTest {

    @Mock
    private PricingPlanSeeder pricingPlanSeeder;

    @Mock
    private DesignOptionSeeder designOptionSeeder;

    @Mock
    private AdminUserSeeder adminUserSeeder;

    private SeedOrchestrator seedOrchestrator;

    @BeforeEach
    void setUp() {
        seedOrchestrator = new SeedOrchestrator(
                pricingPlanSeeder,
                designOptionSeeder,
                adminUserSeeder,
                ""
        );
    }

    @Test
    void run_shouldDelegateToAllSeeders() {
        seedOrchestrator.run();

        verify(pricingPlanSeeder).seed();
        verify(designOptionSeeder).seed();
        verify(adminUserSeeder).seed();
    }
}
