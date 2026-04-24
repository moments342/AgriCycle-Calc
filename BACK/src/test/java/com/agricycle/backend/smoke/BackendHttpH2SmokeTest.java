package com.agricycle.backend.smoke;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "app.dev.seed.enabled=true",
                "spring.datasource.url=jdbc:h2:mem:backend-http-smoke;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
                "spring.datasource.driverClassName=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=validate",
                "app.dev.seed.access-token=smoke-dev-seed-token",
                "spring.flyway.enabled=true",
                "spring.flyway.locations=classpath:db/migration-h2"
        }
)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class BackendHttpH2SmokeTest extends AbstractBackendHttpSmokeTest {
}
