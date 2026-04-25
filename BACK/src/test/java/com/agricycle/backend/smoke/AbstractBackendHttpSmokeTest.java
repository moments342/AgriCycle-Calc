package com.agricycle.backend.smoke;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

abstract class AbstractBackendHttpSmokeTest {

    private static final String DEV_SEED_ACCESS_TOKEN = "smoke-dev-seed-token";
    private static final String DEV_CANONICAL_PASSWORD = "AgriCycle123!";

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void canonicalHttpFlowShouldStayFunctional() throws Exception {
        ResponseEntity<String> swaggerUi = exchange("/swagger-ui.html", HttpMethod.GET, null, null);
        assertThat(swaggerUi.getStatusCode().is2xxSuccessful() || swaggerUi.getStatusCode().is3xxRedirection()).isTrue();

        JsonNode openApi = getJson("/v3/api-docs");
        assertThat(openApi.path("info").path("title").asText()).isEqualTo("AgriCycle Backend API");
        assertThat(openApi.path("components").path("securitySchemes").path("bearerAuth").path("type").asText()).isEqualTo("http");

        JsonNode canonicalScenario = getJson("/api/dev/canonical-scenario", devSeedHeaders());

        assertThat(canonicalScenario.path("email").asText()).isEqualTo("demo@agricycle.local");

        JsonNode login = postJson(
                "/api/auth/login",
                Map.of(
                        "email", canonicalScenario.path("email").asText(),
                        "password", DEV_CANONICAL_PASSWORD
                ),
                null
        );

        assertThat(login.path("accessToken").asText()).isNotBlank();

        HttpHeaders authHeaders = bearerHeaders(login.path("accessToken").asText());
        JsonNode me = getJson("/api/auth/me", authHeaders);
        JsonNode farms = getJson("/api/farms", authHeaders);
        JsonNode itemCategories = getJson("/api/catalogs/item-categories", authHeaders);
        JsonNode treatedWaterCatalog = getJson("/api/catalogs/treated-water", authHeaders);
        JsonNode electricityCatalog = getJson("/api/catalogs/electricity-heat", authHeaders);
        JsonNode plots = getJson("/api/plots?farmId=" + canonicalScenario.path("farmId").asText(), authHeaders);
        JsonNode cropPeriods = getJson("/api/crop-periods?plotId=" + canonicalScenario.path("plotId").asText(), authHeaders);
        JsonNode operationalRecord = getJson(canonicalScenario.path("operationalRecordPath").asText(), authHeaders);
        JsonNode compiledInput = getJson(canonicalScenario.path("compiledInputPath").asText(), authHeaders);
        JsonNode run = getJson(canonicalScenario.path("brCalcRunPath").asText(), authHeaders);
        JsonNode modules = getJson(canonicalScenario.path("brCalcRunModulesPath").asText(), authHeaders);
        JsonNode lci = getJson(canonicalScenario.path("brCalcRunLciPath").asText(), authHeaders);
        JsonNode dashboardSummary = getJson("/api/dashboard/summary?year=2026", authHeaders);
        JsonNode dashboardMonthly = getJson("/api/dashboard/monthly?year=2026", authHeaders);

        assertThat(me.path("id").asText()).isEqualTo(canonicalScenario.path("userId").asText());
        assertThat(me.path("email").asText()).isEqualTo("demo@agricycle.local");

        assertThat(farms).hasSizeGreaterThanOrEqualTo(2);
        assertThat(farms.findValuesAsText("id")).contains(canonicalScenario.path("farmId").asText());

        assertThat(itemCategories).hasSize(11);
        assertThat(treatedWaterCatalog.findValuesAsText("displayName")).contains("Tap water");
        assertThat(electricityCatalog.findValuesAsText("displayName")).contains("Electricity, high voltage, market group {BR}");

        assertThat(plots).hasSize(1);
        assertThat(plots.get(0).path("id").asText()).isEqualTo(canonicalScenario.path("plotId").asText());

        assertThat(cropPeriods).hasSize(1);
        assertThat(cropPeriods.get(0).path("id").asText()).isEqualTo(canonicalScenario.path("cropPeriodId").asText());

        assertThat(operationalRecord.path("id").asText()).isEqualTo(canonicalScenario.path("operationalRecordId").asText());
        assertThat(operationalRecord.path("items")).hasSize(11);
        assertThat(operationalRecord.path("items").findValuesAsText("category"))
                .contains("TREATED_WATER", "ELECTRICITY_AND_HEAT", "VEHICLE_FUEL");
        assertThat(operationalRecord.path("applicationDate").asText()).isEqualTo("2026-02-10");

        assertThat(compiledInput.path("sourceRecordId").asText()).isEqualTo(canonicalScenario.path("operationalRecordId").asText());
        assertThat(compiledInput.path("items")).hasSize(11);
        assertThat(compiledInput.path("plotName").asText()).isEqualTo("Main Demo Plot");
        assertThat(compiledInput.path("cropName").asText()).isEqualTo("Soy");

        assertThat(run.path("id").asText()).isEqualTo(canonicalScenario.path("brCalcRunId").asText());
        assertThat(run.path("status").asText()).isEqualTo("COMPLETED");
        assertThat(run.path("totalModules").asInt()).isEqualTo(3);
        assertThat(run.path("completedModules").asInt()).isEqualTo(3);
        assertThat(run.path("pendingModules").asInt()).isZero();

        assertThat(modules).hasSize(3);
        assertThat(java.util.stream.StreamSupport.stream(modules.spliterator(), false)
                .map(module -> module.path("moduleCode").asText())
                .toList()).containsExactly("AMMONIA", "NO2", "N2O");

        assertThat(lci.path("contractVersion").asText()).isEqualTo("2026-04-23");
        assertThat(lci.path("technosphereCategories")).hasSize(11);
        assertThat(lci.path("biosphereModules")).hasSize(14);
        assertThat(lci.path("summary").path("totalSourceItems").asInt()).isEqualTo(11);
        assertThat(lci.path("summary").path("projectedTechnosphereFlows").asInt()).isGreaterThanOrEqualTo(10);
        assertThat(dashboardSummary.path("farmsWithResults").asInt()).isGreaterThanOrEqualTo(2);
        assertThat(dashboardSummary.path("biosphereTotals")).isNotEmpty();
        assertThat(dashboardMonthly).isNotEmpty();
    }

    private JsonNode getJson(String path) throws Exception {
        return getJson(path, null);
    }

    private JsonNode getJson(String path, HttpHeaders headers) throws Exception {
        ResponseEntity<String> response = exchange(path, HttpMethod.GET, null, headers);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return objectMapper.readTree(response.getBody());
    }

    private JsonNode postJson(String path, Object body, HttpHeaders headers) throws Exception {
        ResponseEntity<String> response = exchange(path, HttpMethod.POST, body, headers);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return objectMapper.readTree(response.getBody());
    }

    private ResponseEntity<String> exchange(String path, HttpMethod method, Object body, HttpHeaders headers) {
        HttpHeaders requestHeaders = headers != null ? new HttpHeaders(headers) : new HttpHeaders();
        if (body != null) {
            requestHeaders.setContentType(MediaType.APPLICATION_JSON);
        }
        HttpEntity<Object> request = new HttpEntity<>(body, requestHeaders);
        return restTemplate.exchange(url(path), method, request, String.class);
    }

    private HttpHeaders bearerHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    private HttpHeaders devSeedHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Dev-Seed-Token", DEV_SEED_ACCESS_TOKEN);
        return headers;
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
