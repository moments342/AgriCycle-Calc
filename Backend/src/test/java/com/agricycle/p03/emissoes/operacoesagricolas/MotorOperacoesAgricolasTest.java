package com.agricycle.p03.emissoes.operacoesagricolas;

import com.agricycle.p03.alocacao.CalculadoraAlocacaoCulturas;
import com.agricycle.p03.alocacao.LinhaAlocacaoCulturaRequest;
import com.agricycle.p03.alocacao.SistemaAlocacaoCulturasRequest;
import com.agricycle.p03.alocacao.TratamentoCargaAlocacao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MotorOperacoesAgricolasTest {

    private final MotorOperacoesAgricolas motor = new MotorOperacoesAgricolas(new CalculadoraAlocacaoCulturas());

    @Test
    void calculaModoResumidoComDensidadesEFatoresRastreadosDaPlanilha() {
        OperacoesAgricolasResultado resultado = motor.calcular(
                new EntradaOperacoesAgricolasRequest(
                        new BigDecimal("100"),
                        new BigDecimal("0.20"),
                        List.of(),
                        null
                ),
                new BigDecimal("10")
        );

        assertThat(resultado.modoEntrada()).isEqualTo(ModoEntradaOperacoesAgricolas.RESUMIDO);
        assertThat(resultado.dieselKgHa()).isEqualByComparingTo("68.000000000000");
        assertThat(resultado.biodieselKgHa()).isEqualByComparingTo("17.600000000000");
        assertThat(resultado.dieselKgPorKgProduto()).isEqualByComparingTo("0.006800000000");
        assertThat(resultado.biodieselKgPorKgProduto()).isEqualByComparingTo("0.001760000000");

        assertThat(emissao(resultado, PoluenteOperacaoAgricola.CARBON_DIOXIDE_FOSSIL, TipoCombustivelOperacao.DIESEL))
                .isEqualByComparingTo("212.160000000000");
        assertThat(emissao(resultado, PoluenteOperacaoAgricola.CARBON_DIOXIDE_BIOGENIC, TipoCombustivelOperacao.BIODIESEL))
                .isEqualByComparingTo("48.620000000000");
        assertThat(emissao(resultado, PoluenteOperacaoAgricola.DINITROGEN_MONOXIDE, TipoCombustivelOperacao.DIESEL))
                .isEqualByComparingTo("0.008160000000");
        assertThat(emissao(resultado, PoluenteOperacaoAgricola.DINITROGEN_MONOXIDE, TipoCombustivelOperacao.BIODIESEL))
                .isEqualByComparingTo("0.000397913472");
        assertThat(emissao(resultado, PoluenteOperacaoAgricola.AMMONIA, TipoCombustivelOperacao.DIESEL))
                .isEqualByComparingTo("0.001360000000");
        assertThat(emissao(resultado, PoluenteOperacaoAgricola.NITROGEN_OXIDES, TipoCombustivelOperacao.DIESEL))
                .isEqualByComparingTo("3.060000000000");
    }

    @Test
    void normalizaModoDetalhadoPorHectareEPorToneladaSemDuplicarAlocacao() {
        OperacoesAgricolasResultado resultado = motor.calcular(
                new EntradaOperacoesAgricolasRequest(
                        null,
                        null,
                        List.of(
                                new OperacaoAgricolaRequest(
                                        "Plantio",
                                        TierOperacaoAgricola.TIER_2,
                                        new BigDecimal("20"),
                                        UnidadeConsumoCombustivel.L_H,
                                        new BigDecimal("2"),
                                        UnidadeRendimentoOperacional.HA_H,
                                        new BigDecimal("0.15"),
                                        new BigDecimal("0.5"),
                                        null,
                                        null,
                                        "Trator e plantadeira"
                                ),
                                new OperacaoAgricolaRequest(
                                        "Colheita",
                                        TierOperacaoAgricola.TIER_3,
                                        new BigDecimal("30"),
                                        UnidadeConsumoCombustivel.L_H,
                                        new BigDecimal("5"),
                                        UnidadeRendimentoOperacional.T_H,
                                        new BigDecimal("0.20"),
                                        BigDecimal.ONE,
                                        null,
                                        null,
                                        "Colheitadeira"
                                )
                        ),
                        null
                ),
                new BigDecimal("10")
        );

        assertThat(resultado.modoEntrada()).isEqualTo(ModoEntradaOperacoesAgricolas.DETALHADO);
        assertThat(resultado.dieselKgHa()).isEqualByComparingTo("3.612500000000");
        assertThat(resultado.biodieselKgHa()).isEqualByComparingTo("0.660000000000");

        assertThat(resultado.consumos()).extracting(ConsumoCombustivelOperacao::volumeNormalizadoLHa)
                .containsExactly(
                        new BigDecimal("10.000000000000"),
                        new BigDecimal("60.000000000000")
                );
        assertThat(resultado.consumos()).extracting(ConsumoCombustivelOperacao::dieselKgHa)
                .containsExactly(
                        new BigDecimal("3.612500000000"),
                        new BigDecimal("40.800000000000")
                );
        assertThat(resultado.consumos()).extracting(ConsumoCombustivelOperacao::biodieselKgHa)
                .containsExactly(
                        new BigDecimal("0.660000000000"),
                        new BigDecimal("10.560000000000")
                );
        assertThat(resultado.emissoes()).hasSize(42);
        assertThat(resultado.emissoes()).extracting(EmissaoOperacaoAgricola::operacaoOuCombustivel)
                .contains("Combustiveis Tier 2", "Colheita")
                .doesNotContain("Plantio");
        assertThat(resultado.emissoes()).extracting(EmissaoOperacaoAgricola::tierOrigem)
                .contains(OrigemOperacaoAgricola.TIER_2, OrigemOperacaoAgricola.TIER_3);
    }

    @Test
    void usaFracaoZeroEAlocacaoUmComoPadroesNoConsumoDiretoEmLitrosPorHectare() {
        OperacoesAgricolasResultado resultado = motor.calcular(
                new EntradaOperacoesAgricolasRequest(
                        null,
                        null,
                        List.of(operacaoDireta("Gradagem", new BigDecimal("10"))),
                        null
                ),
                new BigDecimal("10")
        );

        assertThat(resultado.dieselKgHa()).isEqualByComparingTo("8.500000000000");
        assertThat(resultado.biodieselKgHa()).isEqualByComparingTo("0.000000000000");
        assertThat(resultado.consumos().getFirst().fatorAlocacao()).isEqualByComparingTo("1.000000000000");
        assertThat(resultado.consumos().getFirst().fracaoBiodiesel()).isEqualByComparingTo("0.000000000000");
    }

    @Test
    void mantemUmDetalhePorFatorMesmoQuandoOperacoesTemONomeRepetido() {
        OperacaoAgricolaRequest primeira = operacaoDireta("Pulverizacao", new BigDecimal("5"), TierOperacaoAgricola.TIER_3);
        OperacaoAgricolaRequest segunda = operacaoDireta("Pulverizacao", new BigDecimal("7"), TierOperacaoAgricola.TIER_3);

        OperacoesAgricolasResultado resultado = motor.calcular(
                new EntradaOperacoesAgricolasRequest(null, null, List.of(primeira, segunda), null),
                new BigDecimal("10")
        );

        assertThat(resultado.emissoes()).hasSize(42);
        assertThat(resultado.detalhes()).hasSize(42);
    }

    @Test
    void rejeitaConsumoPorHoraSemRendimentoOperacional() {
        OperacaoAgricolaRequest operacao = new OperacaoAgricolaRequest(
                "Plantio",
                TierOperacaoAgricola.TIER_2,
                new BigDecimal("20"),
                UnidadeConsumoCombustivel.L_H,
                null,
                null,
                BigDecimal.ZERO,
                BigDecimal.ONE,
                null,
                null,
                null
        );

        assertThatThrownBy(() -> motor.calcular(
                new EntradaOperacoesAgricolasRequest(null, null, List.of(operacao), null),
                new BigDecimal("10")
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Rendimento operacional");
    }

    @ParameterizedTest
    @MethodSource("operacoesInvalidas")
    void rejeitaCamposInvalidosDaOperacaoDetalhada(
            OperacaoAgricolaRequest operacao,
            String campoEsperado
    ) {
        assertThatThrownBy(() -> motor.calcular(
                new EntradaOperacoesAgricolasRequest(null, null, List.of(operacao), null),
                new BigDecimal("10")
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(campoEsperado);
    }

    @Test
    void rejeitaFracaoResumidaForaDoIntervaloUnitario() {
        assertThatThrownBy(() -> motor.calcular(
                new EntradaOperacoesAgricolasRequest(new BigDecimal("10"), new BigDecimal("1.01"), List.of(), null),
                new BigDecimal("10")
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Fração de biodiesel");
    }

    private static Stream<Arguments> operacoesInvalidas() {
        return Stream.of(
                Arguments.of(operacao(null, TierOperacaoAgricola.TIER_2, UnidadeConsumoCombustivel.L_HA, BigDecimal.ZERO, BigDecimal.ONE), "nome da operação"),
                Arguments.of(operacao("Plantio", null, UnidadeConsumoCombustivel.L_HA, BigDecimal.ZERO, BigDecimal.ONE), "Tier 2 ou Tier 3"),
                Arguments.of(operacao("Plantio", TierOperacaoAgricola.TIER_2, null, BigDecimal.ZERO, BigDecimal.ONE), "unidade do consumo"),
                Arguments.of(operacao("Plantio", TierOperacaoAgricola.TIER_2, UnidadeConsumoCombustivel.L_HA, new BigDecimal("1.1"), BigDecimal.ONE), "Fração de biodiesel"),
                Arguments.of(operacao("Plantio", TierOperacaoAgricola.TIER_2, UnidadeConsumoCombustivel.L_HA, BigDecimal.ZERO, new BigDecimal("-0.1")), "Fator de alocação")
        );
    }

    private static OperacaoAgricolaRequest operacao(
            String nome,
            TierOperacaoAgricola tier,
            UnidadeConsumoCombustivel unidade,
            BigDecimal fracaoBiodiesel,
            BigDecimal fatorAlocacao
    ) {
        return new OperacaoAgricolaRequest(
                nome,
                tier,
                BigDecimal.TEN,
                unidade,
                null,
                null,
                fracaoBiodiesel,
                fatorAlocacao,
                null,
                null,
                null
        );
    }

    @Test
    void naoReaplicaDensidadeQuandoConsumoJaEstaEmKgPorHectare() {
        OperacaoAgricolaRequest operacao = new OperacaoAgricolaRequest(
                "Transporte interno",
                TierOperacaoAgricola.TIER_2,
                new BigDecimal("100"),
                UnidadeConsumoCombustivel.KG_HA,
                null,
                null,
                new BigDecimal("0.20"),
                BigDecimal.ONE,
                null,
                null,
                null
        );

        OperacoesAgricolasResultado resultado = motor.calcular(
                new EntradaOperacoesAgricolasRequest(null, null, List.of(operacao), null),
                BigDecimal.TEN
        );

        assertThat(resultado.dieselKgHa()).isEqualByComparingTo("80.000000000000");
        assertThat(resultado.biodieselKgHa()).isEqualByComparingTo("20.000000000000");
    }

    @Test
    void aplicaFatorDaCulturaEAjusteDeAnosUmaUnicaVez() {
        SistemaAlocacaoCulturasRequest alocacao = new SistemaAlocacaoCulturasRequest(
                new BigDecimal("2"),
                null,
                null,
                List.of(new LinhaAlocacaoCulturaRequest(
                        "Soja",
                        new BigDecimal("0.5"),
                        new BigDecimal("365"),
                        null,
                        TratamentoCargaAlocacao.NEUTRAL
                ))
        );
        OperacaoAgricolaRequest operacao = new OperacaoAgricolaRequest(
                "Plantio",
                TierOperacaoAgricola.TIER_2,
                BigDecimal.TEN,
                UnidadeConsumoCombustivel.L_HA,
                null,
                null,
                BigDecimal.ZERO,
                null,
                "Soja",
                BigDecimal.ONE,
                null
        );

        OperacoesAgricolasResultado resultado = motor.calcular(
                new EntradaOperacoesAgricolasRequest(null, null, List.of(operacao), alocacao),
                BigDecimal.TEN
        );

        assertThat(resultado.consumos().getFirst().fatorAlocacao()).isEqualByComparingTo("0.500000000000");
        assertThat(resultado.dieselKgHa()).isEqualByComparingTo("4.250000000000");
    }

    private OperacaoAgricolaRequest operacaoDireta(String nome, BigDecimal consumo) {
        return operacaoDireta(nome, consumo, TierOperacaoAgricola.TIER_2);
    }

    private OperacaoAgricolaRequest operacaoDireta(
            String nome,
            BigDecimal consumo,
            TierOperacaoAgricola tier
    ) {
        return new OperacaoAgricolaRequest(
                nome,
                tier,
                consumo,
                UnidadeConsumoCombustivel.L_HA,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    private BigDecimal emissao(
            OperacoesAgricolasResultado resultado,
            PoluenteOperacaoAgricola poluente,
            TipoCombustivelOperacao combustivel
    ) {
        return resultado.emissoes().stream()
                .filter(linha -> linha.poluente() == poluente && linha.tipoCombustivel() == combustivel)
                .findFirst()
                .orElseThrow()
                .emissaoKgHa();
    }
}
