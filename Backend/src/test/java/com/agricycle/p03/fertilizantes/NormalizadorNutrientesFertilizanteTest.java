package com.agricycle.p03.fertilizantes;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NormalizadorNutrientesFertilizanteTest {

    private final CatalogoComposicaoFertilizantes catalogo = new CatalogoComposicaoFertilizantes();
    private final NormalizadorNutrientesFertilizante normalizador = new NormalizadorNutrientesFertilizante(catalogo);

    @Test
    void disponibilizaAsDezoitoComposicoesPadraoDaPlanilha() {
        assertThat(catalogo.listar()).containsExactly(
                c("Ammonium nitrate (AN)", ".32", "0", "0", "MAPA"),
                c("Ammonium sulphate (AS)", ".20", "0", "0", "MAPA"),
                c("Calcium ammonium nitrate (CAN)", ".20", "0", "0", "MAPA"),
                c("Calcium Nitrate", ".14", "0", "0", "MAPA"),
                c("Di-Ammonium Phosphate (DAP)", ".17", ".45", "0", "MAPA"),
                c("Hyperphosphate", "0", ".26", "0", "WFLDB"),
                c("Magnesium ammonium nitrate", ".10", "0", "0", "MAPA"),
                c("Mono-ammonium phosphate (MAP)", ".09", ".48", "0", "MAPA"),
                c("Potassium chloride (KCl)", "0", "0", ".50", "MAPA"),
                c("Potassium nitrate", ".12", "0", ".44", "MAPA"),
                c("Potassium sulphate", "0", "0", ".48", "MAPA"),
                c("Raw potassium", "0", "0", ".26", "WFLDB"),
                c("Single Superphosphate (SSP)", "0", ".18", "0", "MAPA"),
                c("Thomas meal", "0", ".16", "0", "WFLDB"),
                c("Triple superphosphate (TSP)", "0", ".41", "0", "MAPA"),
                c("Urea", ".45", "0", "0", "MAPA"),
                c("Urea Ammonium Nitrate (UAN)", ".30", "0", "0", "Crop Nutrition"),
                c("Urea Ammonium Sulphate (UAS)", ".38", "0", "0", "fonte web indicada na planilha")
        );
        assertThat(catalogo.exigir("Urea"))
                .extracting(ComposicaoFertilizante::fracaoNitrogenio,
                        ComposicaoFertilizante::fracaoP2o5,
                        ComposicaoFertilizante::fracaoK2o,
                        ComposicaoFertilizante::fonte)
                .containsExactly(new BigDecimal("0.45"), BigDecimal.ZERO, BigDecimal.ZERO, "MAPA");
        assertThat(catalogo.exigir("Di-Ammonium Phosphate (DAP)"))
                .extracting(ComposicaoFertilizante::fracaoNitrogenio,
                        ComposicaoFertilizante::fracaoP2o5,
                        ComposicaoFertilizante::fracaoK2o)
                .containsExactly(new BigDecimal("0.17"), new BigDecimal("0.45"), BigDecimal.ZERO);
        assertThat(catalogo.exigir("Potassium chloride (KCl)"))
                .extracting(ComposicaoFertilizante::fracaoNitrogenio,
                        ComposicaoFertilizante::fracaoP2o5,
                        ComposicaoFertilizante::fracaoK2o)
                .containsExactly(BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("0.50"));
    }

    @Test
    void normalizaNutrientesSemConverterOxidosParaElementos() {
        NutrientesFertilizanteResultado ureia = normalizador.normalizar(
                new AplicacaoFertilizante("Ureia", new BigDecimal("100"), null, null, null));
        NutrientesFertilizanteResultado dap = normalizador.normalizar(
                new AplicacaoFertilizante("DAP", new BigDecimal("200"), null, null, null));
        NutrientesFertilizanteResultado kcl = normalizador.normalizar(
                new AplicacaoFertilizante("KCl", new BigDecimal("80"), null, null, null));

        assertThat(ureia.nitrogenioKgHa()).isEqualByComparingTo("45.00");
        assertThat(dap.nitrogenioKgHa()).isEqualByComparingTo("34.00");
        assertThat(dap.p2o5KgHa()).isEqualByComparingTo("90.00");
        assertThat(kcl.k2oKgHa()).isEqualByComparingTo("40.00");
    }

    @Test
    void exigeComposicaoManualValidaParaProdutoNaoEspecificado() {
        assertThatThrownBy(() -> normalizador.normalizar(
                new AplicacaoFertilizante("Unspecified", BigDecimal.TEN, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("composição de N, P2O5 e K2O manualmente");

        assertThatThrownBy(() -> normalizador.normalizar(
                new AplicacaoFertilizante("NPK customizado", BigDecimal.TEN, new BigDecimal("1.01"), BigDecimal.ZERO, BigDecimal.ZERO)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entre 0 e 1");

        NutrientesFertilizanteResultado customizado = normalizador.normalizar(
                new AplicacaoFertilizante("NPK customizado", new BigDecimal("50"), new BigDecimal("0.10"), new BigDecimal("0.20"), new BigDecimal("0.30")));

        assertThat(customizado.nitrogenioKgHa()).isEqualByComparingTo("5.00");
        assertThat(customizado.p2o5KgHa()).isEqualByComparingTo("10.00");
        assertThat(customizado.k2oKgHa()).isEqualByComparingTo("15.00");
        assertThat(customizado.origem()).isEqualTo(OrigemComposicaoFertilizante.COMPOSICAO_MANUAL);
    }

    private ComposicaoFertilizante c(String nome, String n, String p2o5, String k2o, String fonte) {
        return new ComposicaoFertilizante(nome, new BigDecimal(n), new BigDecimal(p2o5), new BigDecimal(k2o), fonte);
    }
}
