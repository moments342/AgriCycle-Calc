package com.agricycle.backend.smoke;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

@EnabledIfEnvironmentVariable(named = "BACKEND_SMOKE_POSTGRES_URL", matches = ".+")
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "app.dev.seed.enabled=true",
                "app.dev.seed.access-token=smoke-dev-seed-token",
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true",
                "spring.flyway.create-schemas=true"
        }
)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class BackendHttpPostgresSmokeTest extends AbstractBackendHttpSmokeTest {

    private static final String SCHEMA = "smoke_" + UUID.randomUUID().toString().replace("-", "");

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> withCurrentSchema(requiredEnv("BACKEND_SMOKE_POSTGRES_URL"), SCHEMA));
        registry.add("spring.datasource.username", () -> envOrDefault("BACKEND_SMOKE_POSTGRES_USERNAME", "postgres"));
        registry.add("spring.datasource.password", () -> envOrDefault("BACKEND_SMOKE_POSTGRES_PASSWORD", ""));
        registry.add("spring.flyway.schemas", () -> SCHEMA);
    }

    @AfterAll
    static void dropSmokeSchema() throws SQLException {
        String baseUrl = System.getenv("BACKEND_SMOKE_POSTGRES_URL");
        if (baseUrl == null || baseUrl.isBlank()) {
            return;
        }

        try (Connection connection = DriverManager.getConnection(
                baseUrl,
                envOrDefault("BACKEND_SMOKE_POSTGRES_USERNAME", "postgres"),
                envOrDefault("BACKEND_SMOKE_POSTGRES_PASSWORD", "")
        );
             Statement statement = connection.createStatement()) {
            statement.execute("drop schema if exists " + SCHEMA + " cascade");
        }
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required environment variable: " + name);
        }
        return value;
    }

    private static String envOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null ? defaultValue : value;
    }

    private static String withCurrentSchema(String jdbcUrl, String schema) {
        String separator = jdbcUrl.contains("?") ? "&" : "?";
        return jdbcUrl + separator + "currentSchema=" + schema;
    }
}
