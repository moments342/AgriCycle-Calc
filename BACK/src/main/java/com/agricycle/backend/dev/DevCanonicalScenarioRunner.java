package com.agricycle.backend.dev;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DevCanonicalScenarioRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(DevCanonicalScenarioRunner.class);

    @Bean
    @ConditionalOnProperty(prefix = "app.dev.seed", name = "enabled", havingValue = "true")
    ApplicationRunner canonicalScenarioApplicationRunner(DevCanonicalScenarioService devCanonicalScenarioService) {
        return args -> {
            DevCanonicalScenarioService.DevCanonicalScenarioResult result = devCanonicalScenarioService.ensureScenario();
            LOGGER.info("Canonical dev scenario ready for email {}", result.email());
            LOGGER.info("Canonical dev password {}", result.password());
            LOGGER.info(
                    "Canonical ids user={} farm={} plot={} cropPeriod={} record={} run={}",
                    result.userId(),
                    result.farmId(),
                    result.plotId(),
                    result.cropPeriodId(),
                    result.operationalRecordId(),
                    result.brCalcRunId()
            );
        };
    }
}
