package com.example.MehdiDemoApplication.Seeder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class SeedOrchestrator implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedOrchestrator.class);

    private final PricingPlanSeeder pricingPlanSeeder;
    private final DesignOptionSeeder designOptionSeeder;
    private final AdminUserSeeder adminUserSeeder;
    private final String apiKey;

    public SeedOrchestrator(PricingPlanSeeder pricingPlanSeeder,
                            DesignOptionSeeder designOptionSeeder,
                            AdminUserSeeder adminUserSeeder,
                            @Value("${app.ai.openai.api-key:${OPENAI_API_KEY:}}") String apiKey) {
        this.pricingPlanSeeder = pricingPlanSeeder;
        this.designOptionSeeder = designOptionSeeder;
        this.adminUserSeeder = adminUserSeeder;
        this.apiKey = apiKey;
    }

    @Override
    public void run(String... args) {
        String fromEnv = System.getenv("OPENAI_API_KEY");
        String fromSystemProperty = System.getProperty("OPENAI_API_KEY");

        log.info("OPENAI_API_KEY env set: {}", hasText(fromEnv));
        log.info("OPENAI_API_KEY system property set: {}", hasText(fromSystemProperty));
        log.info("Resolved app.ai.openai.api-key set: {}", hasText(apiKey));

        pricingPlanSeeder.seed();
        designOptionSeeder.seed();
        adminUserSeeder.seed();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
