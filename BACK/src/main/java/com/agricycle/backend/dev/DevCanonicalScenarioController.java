package com.agricycle.backend.dev;

import com.agricycle.backend.common.api.UnauthorizedException;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dev/canonical-scenario")
@ConditionalOnProperty(prefix = "app.dev.seed", name = "enabled", havingValue = "true")
@Tag(name = "Dev")
public class DevCanonicalScenarioController {

    private final DevCanonicalScenarioService devCanonicalScenarioService;
    private final String accessToken;

    public DevCanonicalScenarioController(
            DevCanonicalScenarioService devCanonicalScenarioService,
            @Value("${app.dev.seed.access-token:}") String accessToken
    ) {
        this.devCanonicalScenarioService = devCanonicalScenarioService;
        this.accessToken = accessToken;
    }

    @GetMapping
    public DevCanonicalScenarioResponse getCanonicalScenario(
            @RequestHeader(value = "X-Dev-Seed-Token", required = false) String providedAccessToken
    ) {
        validateAccessToken(providedAccessToken);
        DevCanonicalScenarioService.DevCanonicalScenarioResult result = devCanonicalScenarioService.ensureScenario();
        return new DevCanonicalScenarioResponse(
                result.email(),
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

    private void validateAccessToken(String providedAccessToken) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new UnauthorizedException("Dev seed access token is not configured");
        }
        if (!accessToken.equals(providedAccessToken)) {
            throw new UnauthorizedException("Invalid dev seed access token");
        }
    }

    public record DevCanonicalScenarioResponse(
            String email,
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
