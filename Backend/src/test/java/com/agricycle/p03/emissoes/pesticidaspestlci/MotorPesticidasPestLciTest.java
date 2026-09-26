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
        assertThat(resultado.alertas()).contains("A região não foi informada e o fator regional do PestLCI ficou em zero pela regra desta referência. Esse zero não comprova ausência de emissões. Selecione a região e confira os resultados externos.");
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
    void somaMultiplasAplicacoesEAgregaTotais() {
        EntradaPesticidasPestLciRequest entrada = new EntradaPesticidasPestLciRequest(
                "AGRESTE ALAGOANO",
                List.of(
                        new PesticidaPestLciAplicacaoRequest(
                                "Herbicida A",
                                "Atrazine",
                                TipoCatalogoPesticidaPestLci.INVENTORIED,
                                null,
                                null,
                                null,
                                new PestLciDistribuicaoInicialRequest(new BigDecimal("1"), null, null, null),
                                null
                        ),
                        new PesticidaPestLciAplicacaoRequest(
                                "Herbicida B",
                                "Glyphosate",
                                TipoCatalogoPesticidaPestLci.NON_INVENTORIED,
                                null,
                                null,
                                null,
                                null,
                                new PestLciEmissoesSecundariasRequest(new BigDecimal("2"), null, null, null, null, null, null)
                        )
                )
        );

        PesticidasPestLciResultado resultado = motor.calcular(entrada, new BigDecimal("3"), new BigDecimal("10"));

        assertThat(resultado.aplicacoes()).hasSize(2);
        assertThat(resultado.aplicacoes().get(0).totalKgHa()).isEqualByComparingTo(new BigDecimal("0.833798813155"));
        assertThat(resultado.aplicacoes().get(1).totalKgHa()).isEqualByComparingTo(new BigDecimal("1.667597626310"));
        assertThat(resultado.totalKgHa()).isEqualByComparingTo(new BigDecimal("2.501396439465"));
        assertThat(resultado.totalKgTalhao()).isEqualByComparingTo(new BigDecimal("7.504189318395"));
        assertThat(resultado.totalKgPorKgProduto()).isEqualByComparingTo(new BigDecimal("0.000250139644"));
    }

    @Test
    void rejeitaUnidadeTerritorialRegionalDesconhecida() {
        EntradaPesticidasPestLciRequest entrada = new EntradaPesticidasPestLciRequest(
                "REGIAO QUE NAO EXISTE",
                List.of(new PesticidaPestLciAplicacaoRequest(
                        "Herbicida A",
                        "Atrazine",
                        TipoCatalogoPesticidaPestLci.INVENTORIED,
                        null,
                        null,
                        null,
                        new PestLciDistribuicaoInicialRequest(new BigDecimal("1"), null, null, null),
                        null
                ))
        );

        assertThatThrownBy(() -> motor.calcular(entrada, new BigDecimal("10"), new BigDecimal("50")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Não encontramos a região selecionada: REGIAO QUE NAO EXISTE");
    }

    @Test
    void usaEmissoesSecundariasEmTodosCompartimentosQuandoDistribuicaoInicialVazia() {
        EntradaPesticidasPestLciRequest entrada = new EntradaPesticidasPestLciRequest(
                "AGRESTE ALAGOANO",
                List.of(new PesticidaPestLciAplicacaoRequest(
                        "Pesticida secundario",
                        "Substancia secundaria",
                        TipoCatalogoPesticidaPestLci.OTHER,
                        null,
                        null,
                        null,
                        null,
                        new PestLciEmissoesSecundariasRequest(
                                new BigDecimal("1"),
                                new BigDecimal("2"),
                                new BigDecimal("3"),
                                new BigDecimal("4"),
                                new BigDecimal("5"),
                                new BigDecimal("6"),
                                new BigDecimal("7")
                        )
                ))
        );

        PesticidasPestLciResultado resultado = motor.calcular(entrada, BigDecimal.ONE, new BigDecimal("40"));

        PesticidaPestLciResultado aplicacao = resultado.aplicacoes().getFirst();
        assertThat(aplicacao.totalKgHa()).isEqualByComparingTo(new BigDecimal("28.681562020966"));
        assertCompartimento(aplicacao, CompartimentoPestLci.AIR, "EMISSAO_SECUNDARIA", new BigDecimal("1"), new BigDecimal("0.833798813155"));
        assertCompartimento(aplicacao, CompartimentoPestLci.FIELD_SOIL_SURFACE, "EMISSAO_SECUNDARIA_CAMPO_MAIS_OFF_FIELD", new BigDecimal("8"), new BigDecimal("7.002792878931"));
        assertCompartimento(aplicacao, CompartimentoPestLci.LEAF_SURFACE, "EMISSAO_SECUNDARIA", new BigDecimal("3"), new BigDecimal("2.501396439466"));
        assertCompartimento(aplicacao, CompartimentoPestLci.LEAF_UPTAKE, "EMISSAO_SECUNDARIA", new BigDecimal("4"), new BigDecimal("3.335195252621"));
        assertCompartimento(aplicacao, CompartimentoPestLci.GROUNDWATER, "EMISSAO_SECUNDARIA", new BigDecimal("5"), new BigDecimal("4.168994065776"));
        assertCompartimento(aplicacao, CompartimentoPestLci.OFF_FIELD_SURFACE, "EMISSAO_SECUNDARIA", new BigDecimal("6"), new BigDecimal("5.002792878931"));
        assertCompartimento(aplicacao, CompartimentoPestLci.FIELD_SOIL_AND_CROP_DEGRADATION, "EMISSAO_SECUNDARIA", new BigDecimal("7"), new BigDecimal("5.836591692086"));
    }

    @Test
    void zeroInicialEmSoloOffFieldNaoAcionaFallbackSecundario() {
        EntradaPesticidasPestLciRequest entrada = new EntradaPesticidasPestLciRequest(
                "AGRESTE ALAGOANO",
                List.of(new PesticidaPestLciAplicacaoRequest(
                        "Pesticida zero",
                        "Substancia zero",
                        TipoCatalogoPesticidaPestLci.OTHER,
                        null,
                        null,
                        null,
                        new PestLciDistribuicaoInicialRequest(null, null, null, BigDecimal.ZERO),
                        new PestLciEmissoesSecundariasRequest(null, new BigDecimal("20"), null, null, null, new BigDecimal("30"), null)
                ))
        );

        PesticidasPestLciResultado resultado = motor.calcular(entrada, BigDecimal.ONE, new BigDecimal("10"));

        PesticidaPestLciResultado aplicacao = resultado.aplicacoes().getFirst();
        assertThat(aplicacao.totalKgHa()).isEqualByComparingTo(BigDecimal.ZERO);
        assertCompartimento(aplicacao, CompartimentoPestLci.FIELD_SOIL_SURFACE, "DISTRIBUICAO_INICIAL_CAMPO_MAIS_OFF_FIELD", BigDecimal.ZERO, BigDecimal.ZERO);
        assertCompartimento(aplicacao, CompartimentoPestLci.OFF_FIELD_SURFACE, "DISTRIBUICAO_INICIAL", BigDecimal.ZERO, BigDecimal.ZERO);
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
                .hasMessageContaining("Distribuição inicial · Ar (kg/ha)");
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
