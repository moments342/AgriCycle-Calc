package com.agricycle.p03;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "app.seguranca.token-ttl=PT2S")
class ExpiracaoMeuTrabalhoIntegrationTest extends IntegrationTestSupport {
    @Test
    void tokenExpiradoNaoConsultaMeuTrabalho() throws Exception {
        String token = tokenAdmin();
        assertThat(getResponse("/api/trabalho/projetos", token).getStatusCode()).isEqualTo(HttpStatus.OK);
        Thread.sleep(2100);
        assertThat(getResponse("/api/trabalho/projetos", token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
