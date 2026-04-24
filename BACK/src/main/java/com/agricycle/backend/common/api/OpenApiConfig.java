package com.agricycle.backend.common.api;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI agriCycleOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("AgriCycle Backend API")
                        .version("0.1.0")
                        .description("""
                                Backend MVP for AgriCycle.

                                The API follows the planilha-based pipeline:
                                OperationalRecord -> BrCompiledInput -> BrCalcRun -> LciFlowResult.
                                Current BR calculation coverage includes AMMONIA and NO2; the other BR-Calc modules remain documented placeholders until their workbook logic is implemented.
                                """)
                        .contact(new Contact()
                                .name("AgriCycle"))
                        .license(new License()
                                .name("Internal MVP")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Local backend")
                ))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH_SCHEME, new SecurityScheme()
                                .name(BEARER_AUTH_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("opaque session token")
                                .description("Use the accessToken returned by /api/auth/login or /api/auth/register.")))
                .security(List.of(new SecurityRequirement().addList(BEARER_AUTH_SCHEME)))
                .tags(List.of(
                        new Tag().name("Auth").description("Registration, login, logout, and authenticated user identity."),
                        new Tag().name("Users").description("Authenticated user profile."),
                        new Tag().name("Farms").description("Owner-scoped farms."),
                        new Tag().name("Plots").description("Farm plots and productive areas."),
                        new Tag().name("Crop Periods").description("Crop cycles linked to plots."),
                        new Tag().name("Operational Records").description("Planilha-aligned operational input captured from the user."),
                        new Tag().name("Catalogs").description("Planilha-derived technical catalogs for frontend select fields."),
                        new Tag().name("BR Compiled Inputs").description("Canonical BR input generated from operational records."),
                        new Tag().name("BR Calc").description("BR-Calc module execution and LCI projection endpoints."),
                        new Tag().name("Dev").description("Local development canonical scenario.")
                ));
    }
}
