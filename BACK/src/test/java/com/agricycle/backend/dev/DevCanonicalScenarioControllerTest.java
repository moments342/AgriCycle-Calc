package com.agricycle.backend.dev;

import com.agricycle.backend.common.api.UnauthorizedException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DevCanonicalScenarioControllerTest {

    @Test
    void getCanonicalScenarioShouldRequireDevAccessTokenAndExposeUsefulPaths() {
        DevCanonicalScenarioService devCanonicalScenarioService = mock(DevCanonicalScenarioService.class);
        DevCanonicalScenarioController controller =
                new DevCanonicalScenarioController(devCanonicalScenarioService, "dev-seed-token");
        UUID recordId = UUID.randomUUID();
        UUID runId = UUID.randomUUID();

        when(devCanonicalScenarioService.ensureScenario()).thenReturn(
                new DevCanonicalScenarioService.DevCanonicalScenarioResult(
                        "demo@agricycle.local",
                        "AgriCycle123!",
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        recordId,
                        runId
                )
        );

        DevCanonicalScenarioController.DevCanonicalScenarioResponse response =
                controller.getCanonicalScenario("dev-seed-token");

        assertThat(response.email()).isEqualTo("demo@agricycle.local");
        assertThat(response.operationalRecordPath()).isEqualTo("/api/operational-records/" + recordId);
        assertThat(response.compiledInputPath()).isEqualTo("/api/br-compiled-inputs/" + recordId);
        assertThat(response.brCalcRunPath()).isEqualTo("/api/br-calc/runs/" + runId);
        assertThat(response.brCalcRunModulesPath()).isEqualTo("/api/br-calc/runs/" + runId + "/modules");
        assertThat(response.brCalcRunLciPath()).isEqualTo("/api/br-calc/runs/" + runId + "/lci");
    }

    @Test
    void getCanonicalScenarioShouldRejectMissingOrInvalidDevAccessToken() {
        DevCanonicalScenarioService devCanonicalScenarioService = mock(DevCanonicalScenarioService.class);
        DevCanonicalScenarioController controller =
                new DevCanonicalScenarioController(devCanonicalScenarioService, "dev-seed-token");

        assertThatThrownBy(() -> controller.getCanonicalScenario(null))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid dev seed access token");

        assertThatThrownBy(() -> controller.getCanonicalScenario("wrong-token"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid dev seed access token");
    }
}
