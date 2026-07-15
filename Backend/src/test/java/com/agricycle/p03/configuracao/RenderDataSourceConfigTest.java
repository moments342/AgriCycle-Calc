package com.agricycle.p03.configuracao;

import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RenderDataSourceConfigTest {

    @Test
    void converteConnectionStringDoRenderParaJdbcSemExporCredenciaisNaUrl() {
        var dataSource = new RenderDataSourceConfig().renderDataSource(
                "postgresql://usuario:segredo@dpg-exemplo.internal:5432/agricycle?sslmode=require",
                "usuario",
                "segredo"
        );

        assertThat(dataSource).isInstanceOf(HikariDataSource.class);
        try (var hikari = (HikariDataSource) dataSource) {
            assertThat(hikari.getJdbcUrl())
                    .isEqualTo("jdbc:postgresql://dpg-exemplo.internal:5432/agricycle?sslmode=require");
            assertThat(hikari.getUsername()).isEqualTo("usuario");
            assertThat(hikari.getPassword()).isEqualTo("segredo");
        }
    }
}
