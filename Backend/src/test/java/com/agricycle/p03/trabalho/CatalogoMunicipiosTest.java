package com.agricycle.p03.trabalho;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogoMunicipiosTest {
    private final CatalogoRegioes regioes = new CatalogoRegioes();
    private final CatalogoMunicipios catalogo = new CatalogoMunicipios(regioes);

    @Test
    void cobreTodaTabelaSemDuplicarIdentidadesEComFatoresDisponiveis() {
        assertThat(catalogo.listar()).hasSize(5571);
        assertThat(catalogo.listar().stream().map(CatalogoMunicipios.Municipio::id).distinct()).hasSize(5571);
        assertThat(catalogo.listar().stream().map(CatalogoMunicipios.Municipio::uf).distinct()).hasSize(27);
        assertThat(catalogo.listar().stream().map(CatalogoMunicipios.Municipio::regiaoId).distinct()).hasSize(137);
        for (var municipio : catalogo.listar()) {
            assertThat(municipio.versaoCatalogo()).matches("municipios-ibge-v1:[0-9a-f]{64}");
            assertThat(regioes.exigir(municipio.regiaoId()).nivel()).isEqualTo("MESORREGIAO");
        }
        catalogo.listar().stream().map(CatalogoMunicipios.Municipio::regiaoId).distinct()
                .forEach(id -> assertThat(regioes.fatores(id)).isNotEmpty());
    }

    @Test
    void preservaHierarquiaDoDistritoFederalAcentosEComplementoDaTabela() {
        assertThat(catalogo.exigir("5300108").regiaoId()).isEqualTo("MESORREGIAO:DISTRITO FEDERAL");
        var dourados = catalogo.exigir("5003702");
        assertThat(dourados.nome()).isEqualTo("Dourados");
        assertThat(dourados.uf()).isEqualTo("MS");
        assertThat(dourados.regiaoId()).isEqualTo("MESORREGIAO:SUDOESTE DE MATO GROSSO DO SUL");
        assertThat(catalogo.exigir("5101837").observacao()).contains("SUDECO");
        assertThat(catalogo.exigir("5101837").regiaoId()).isEqualTo("MESORREGIAO:NORTE MATO-GROSSENSE");
        assertThatThrownBy(() -> catalogo.exigir("Dourados")).hasMessageContaining("Município");
        assertThatThrownBy(() -> catalogo.exigir(null)).hasMessageContaining("Município");
    }
}
