package com.agricycle.p03.emissoes.pesticidaspestlci;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MotorPesticidasPestLciTest {

    private final MotorPesticidasPestLci motor = new MotorPesticidasPestLci();

    @Test
    void calculaCompartimentosComFallbackInicialOuSecundarioEFatorRegional() {
        EntradaPesticidasPestLciRequest entrada = new EntradaPesticidasPestLciRequest(
                "AGRESTE ALAGOANO",
                List.of(new PesticidaPestLciAplicacaoRequest(
                        "Herbicida A",
                        "Atrazine",
                        TipoCatalogoPesticidaPestLci.INVENTORIED,
                        new BigDecimal("2.5"),
                        "kg/ha",
                        "PestLCI importado",
                        new PestLciDistribuicaoInicialRequest(
                                null,
                                new BigDecimal("1.2"),
                                BigDecimal.ZERO,
                                new BigDecimal("0.4")
                        ),
                        new PestLciEmissoesSecundariasRequest(
                                new BigDecimal("0.3"),
                                new BigDecimal("9"),
                                new BigDecimal("8"),
                                new BigDecimal("0.2"),
                                new BigDecimal("0.1"),
                                new BigDecimal("7"),
                                new BigDecimal("0.05")
                        )
                ))
        );

        PesticidasPestLciResultado resultado = motor.calcular(
                entrada,
                new BigDecimal("10"),
                new BigDecimal("50")
        );

        assertThat(resultado.versaoMotor()).isEqualTo("pesticidas-pestlci-br");
        assertThat(resultado.fatorRegional()).isEqualByComparingTo(new BigDecimal("0.833798813155"));
        assertThat(resultado.origemFatorRegional()).isEqualTo("BR_CALC_VLOOKUP_INDEX_14_AGRICULTURAL_SOIL_FACTOR");
        assertThat(resultado.aplicacoes()).hasSize(1);

        PesticidaPestLciResultado aplicacao = resultado.aplicacoes().getFirst();
        assertThat(aplicacao.substancia()).isEqualTo("Atrazine");
        assertThat(aplicacao.totalKgHa()).isEqualByComparingTo(new BigDecimal("2.409008279076"));
        assertThat(aplicacao.totalKgTalhao()).isEqualByComparingTo(new BigDecimal("24.090082790760"));
        assertThat(aplicacao.totalKgPorKgProduto()).isEqualByComparingTo(new BigDecimal("0.000048180166"));

        assertCompartimento(
                aplicacao,
                CompartimentoPestLci.AIR,
                "EMISSAO_SECUNDARIA",
                new BigDecimal("0.3"),
                new BigDecimal("0.250139643947")
        );
        assertCompartimento(
                aplicacao,
                CompartimentoPestLci.FIELD_SOIL_SURFACE,
                "DISTRIBUICAO_INICIAL_CAMPO_MAIS_OFF_FIELD",
                new BigDecimal("1.6"),
                new BigDecimal("1.533519525262")
        );
        assertCompartimento(
                aplicacao,
                CompartimentoPestLci.LEAF_SURFACE,
                "DISTRIBUICAO_INICIAL",
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );
        assertCompartimento(
                aplicacao,
                CompartimentoPestLci.OFF_FIELD_SURFACE,
                "DISTRIBUICAO_INICIAL",
                new BigDecimal("0.4"),
                new BigDecimal("0.333519525262")
        );
    }

    @Test
    void semUnidadeTerritorialRetornaZeroConformeSelectDaPlanilhaECarregaAlerta() {
        EntradaPesticidasPestLciRequest entrada = new EntradaPesticidasPestLciRequest(
                "[Select]",
                List.of(new PesticidaPestLciAplicacaoRequest(
                        "Inseticida B",
                        "Substancia B",
                        TipoCatalogoPesticidaPestLci.NON_INVENTORIED,
                        null,
                        null,
                        null,
                        new PestLciDistribuicaoInicialRequest(new BigDecimal("1"), null, null, null),
                        null
                ))
        );

        PesticidasPestLciResultado resultado = motor.calcular(entrada, new BigDecimal("5"), new BigDecimal("20"));

        assertThat(resultado.fatorRegional()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(resultado.totalKgHa()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(resultado.alertas()).contains("Unidade territorial regional nao informada; fator PestLCI regional ficou zero como no [Select] da planilha.");
    }

    @Test
    void calculaSoloComoCampoDiretoMaisOffFieldRegionalizado() {
        EntradaPesticidasPestLciRequest entrada = new EntradaPesticidasPestLciRequest(
                "AGRESTE ALAGOANO",
                List.of(new PesticidaPestLciAplicacaoRequest(
                        "Herbicida C",
                        "Substancia C",
                        TipoCatalogoPesticidaPestLci.OTHER,
                        null,
                        null,
                        null,
                        new PestLciDistribuicaoInicialRequest(
                                null,
                                new BigDecimal("2"),
                                null,
                                new BigDecimal("3")
                        ),
                        new PestLciEmissoesSecundariasRequest(
                                null,
                                new BigDecimal("20"),
                                null,
                                null,
                                null,
                                new BigDecimal("30"),
                                null
                        )
                ))
        );

        PesticidasPestLciResultado resultado = motor.calcular(entrada, new BigDecimal("1"), new BigDecimal("10"));

        PesticidaPestLciResultado aplicacao = resultado.aplicacoes().getFirst();
        assertCompartimento(
                aplicacao,
                CompartimentoPestLci.FIELD_SOIL_SURFACE,
                "DISTRIBUICAO_INICIAL_CAMPO_MAIS_OFF_FIELD",
                new BigDecimal("5"),
                new BigDecimal("4.501396439466")
        );
    }

    @Test
    void rejeitaValoresPestLciNegativos() {
        EntradaPesticidasPestLciRequest entrada = new EntradaPesticidasPestLciRequest(
                "AGRESTE ALAGOANO",
                List.of(new PesticidaPestLciAplicacaoRequest(
                        "Herbicida A",
                        "Atrazine",
                        TipoCatalogoPesticidaPestLci.INVENTORIED,
                        null,
                        null,
                        null,
                        new PestLciDistribuicaoInicialRequest(new BigDecimal("-0.1"), null, null, null),
                        null
                ))
        );

        assertThatThrownBy(() -> motor.calcular(entrada, new BigDecimal("10"), new BigDecimal("50")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("distribuicaoInicial.airKgHa");
    }

    private void assertCompartimento(
            PesticidaPestLciResultado aplicacao,
            CompartimentoPestLci compartimento,
            String origem,
            BigDecimal valorBase,
            BigDecimal emissaoKgHa
    ) {
        PestLciCompartimentoResultado resultado = aplicacao.compartimentos().stream()
                .filter(item -> item.compartimento() == compartimento)
                .findFirst()
                .orElseThrow();

        assertThat(resultado.origemValorBase()).isEqualTo(origem);
        assertThat(resultado.valorBaseKgHa()).isEqualByComparingTo(valorBase);
        assertThat(resultado.emissaoKgHa()).isEqualByComparingTo(emissaoKgHa);
    }
}
