package com.agricycle.backend.dev;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DevCanonicalScenarioControllerTest {

    @Test
    void getCanonicalScenarioShouldExposeIdsCredentialsAndUsefulPaths() {
        DevCanonicalScenarioService devCanonicalScenarioService = mock(DevCanonicalScenarioService.class);
        DevCanonicalScenarioController controller = new DevCanonicalScenarioController(devCanonicalScenarioService);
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

        DevCanonicalScenarioController.DevCanonicalScenarioResponse response = controller.getCanonicalScenario();

        assertThat(response.email()).isEqualTo("demo@agricycle.local");
        assertThat(response.password()).isEqualTo("AgriCycle123!");
        assertThat(response.operationalRecordPath()).isEqualTo("/api/operational-records/" + recordId);
        assertThat(response.compiledInputPath()).isEqualTo("/api/br-compiled-inputs/" + recordId);
        assertThat(response.brCalcRunPath()).isEqualTo("/api/br-calc/runs/" + runId);
        assertThat(response.brCalcRunModulesPath()).isEqualTo("/api/br-calc/runs/" + runId + "/modules");
        assertThat(response.brCalcRunLciPath()).isEqualTo("/api/br-calc/runs/" + runId + "/lci");
    }
}
