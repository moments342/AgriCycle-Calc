package com.agricycle.backend.dev;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dev/canonical-scenario")
@ConditionalOnProperty(prefix = "app.dev.seed", name = "enabled", havingValue = "true")
public class DevCanonicalScenarioController {

    private final DevCanonicalScenarioService devCanonicalScenarioService;

    public DevCanonicalScenarioController(DevCanonicalScenarioService devCanonicalScenarioService) {
        this.devCanonicalScenarioService = devCanonicalScenarioService;
    }

    @GetMapping
    public DevCanonicalScenarioResponse getCanonicalScenario() {
        DevCanonicalScenarioService.DevCanonicalScenarioResult result = devCanonicalScenarioService.ensureScenario();
        return new DevCanonicalScenarioResponse(
                result.email(),
                result.password(),
                result.userId(),
                result.farmId(),
                result.plotId(),
                result.cropPeriodId(),
                result.operationalRecordId(),
                result.brCalcRunId(),
                "/api/operational-records/" + result.operationalRecordId(),
                "/api/br-compiled-inputs/" + result.operationalRecordId(),
                "/api/br-calc/runs/" + result.brCalcRunId(),
                "/api/br-calc/runs/" + result.brCalcRunId() + "/modules",
                "/api/br-calc/runs/" + result.brCalcRunId() + "/lci"
        );
    }

    public record DevCanonicalScenarioResponse(
            String email,
            String password,
            java.util.UUID userId,
            java.util.UUID farmId,
            java.util.UUID plotId,
            java.util.UUID cropPeriodId,
            java.util.UUID operationalRecordId,
            java.util.UUID brCalcRunId,
            String operationalRecordPath,
            String compiledInputPath,
            String brCalcRunPath,
            String brCalcRunModulesPath,
            String brCalcRunLciPath
    ) {
    }
}
