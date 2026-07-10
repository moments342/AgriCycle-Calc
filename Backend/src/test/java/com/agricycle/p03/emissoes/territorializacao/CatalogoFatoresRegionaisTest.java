package com.agricycle.p03.emissoes.territorializacao;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogoFatoresRegionaisTest {

    private final CatalogoFatoresRegionais catalogo = CatalogoFatoresRegionais.padrao();

    @Test
    void resolveFatoresDaMesorregiaoPeloNomeDaPlanilha() {
        UnidadeTerritorialRegional unidade = catalogo.buscar("AGRESTE ALAGOANO").orElseThrow();

        assertThat(unidade.nome()).isEqualTo("AGRESTE ALAGOANO");
        assertThat(unidade.ecozonaPredominante()).isEqualTo("Tropical Dry");
        assertThat(unidade.areaHa()).isEqualByComparingTo(new BigDecimal("576972.794592"));
        assertThat(unidade.fator(FatorRegional.CARBON_CONTENT_UPPER_30CM)).isEqualByComparingTo(new BigDecimal("34"));
        assertThat(unidade.fator(FatorRegional.CROP_FACTOR)).isEqualByComparingTo(new BigDecimal("0.10363079360897907"));
        assertThat(unidade.fator(FatorRegional.PRECIPITATION_FACTOR)).isEqualByComparingTo(new BigDecimal("877.526315789474"));
        assertThat(unidade.fator(FatorRegional.CLAY_CONTENT)).isEqualByComparingTo(new BigDecimal("34.22222211956978"));
        assertThat(unidade.fator(FatorRegional.CORG)).isEqualByComparingTo(new BigDecimal("30.24047148983602"));
    }

    @Test
    void trataSelectComoZeroERejeitaRegiaoDesconhecidaQuandoFatorEObrigatorio() {
        assertThat(catalogo.fatorOpcionalOuZero("[Select]", FatorRegional.CLAY_CONTENT))
                .isEqualByComparingTo(BigDecimal.ZERO);

        assertThatThrownBy(() -> catalogo.exigirFator("MESORREGIAO INEXISTENTE", FatorRegional.CLAY_CONTENT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("MESORREGIAO INEXISTENTE");
    }

    @Test
    void resolveLinhaAgregadaDoBrasilComMediaPonderadaDaPlanilha() {
        UnidadeTerritorialRegional brasil = catalogo.buscar("whole brazil").orElseThrow();

        assertThat(brasil.nome()).isEqualTo("WHOLE BRAZIL");
        assertThat(brasil.fator(FatorRegional.CARBON_CONTENT_UPPER_30CM)).isEqualByComparingTo(new BigDecimal("50.16329635"));
        assertThat(brasil.fator(FatorRegional.CROP_FACTOR)).isEqualByComparingTo(new BigDecimal("0.03726252269"));
        assertThat(brasil.fator(FatorRegional.ERODIBILITY_FACTOR)).isEqualByComparingTo(new BigDecimal("0.01950848297"));
        assertThat(brasil.fator(FatorRegional.PRECIPITATION_FACTOR)).isEqualByComparingTo(new BigDecimal("1753.813582"));
        assertThat(brasil.fator(FatorRegional.EROSIVITY_FACTOR)).isEqualByComparingTo(new BigDecimal("7591.36348"));
    }
}
