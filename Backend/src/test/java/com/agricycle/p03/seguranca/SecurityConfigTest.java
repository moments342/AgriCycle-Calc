package com.agricycle.p03.seguranca;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigTest {

    @Test
    void transformaHostDoRenderEmOrigemHttps() {
        assertThat(SecurityConfig.normalizarOrigem("agricycle-web.onrender.com"))
                .isEqualTo("https://agricycle-web.onrender.com");
    }

    @Test
    void preservaOrigemLocalComProtocolo() {
        assertThat(SecurityConfig.normalizarOrigem("http://localhost:5173"))
                .isEqualTo("http://localhost:5173");
    }
}
