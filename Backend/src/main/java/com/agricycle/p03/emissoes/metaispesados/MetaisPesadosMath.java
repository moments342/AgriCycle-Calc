package com.agricycle.p03.emissoes.metaispesados;

import com.agricycle.p03.comum.RotulosCampos;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.BiFunction;
import java.util.function.Function;

final class MetaisPesadosMath {

    static final int SCALE = 6;
    static final BigDecimal ZERO = BigDecimal.ZERO;
    static final BigDecimal MIL = new BigDecimal("1000");
    static final BigDecimal UM_MILHAO = new BigDecimal("1000000");
    static final BigDecimal FATOR_ACUMULACAO_PADRAO = new BigDecimal("1.86");
    static final BigDecimal FATOR_EROSAO_ATE_AGUA_PADRAO = new BigDecimal("0.2");
    static final BigDecimal FATOR_PRATICA_CONSERVACIONISTA_PADRAO = new BigDecimal("0.5");
    static final MetaisPesadosValores ZERO_VALORES = new MetaisPesadosValores(ZERO, ZERO, ZERO, ZERO, ZERO, ZERO);
    static final MetaisPesadosValores TEOR_SOLO_PADRAO_MG_KG = new MetaisPesadosValores(
            new BigDecimal("0.435"),
            new BigDecimal("44.1"),
            new BigDecimal("18.625"),
            new BigDecimal("62.75"),
            new BigDecimal("0.05"),
            new BigDecimal("6.425")
    );

    private MetaisPesadosMath() {
    }

    static BigDecimal escala(BigDecimal valor) {
        return valor.setScale(SCALE, RoundingMode.HALF_UP);
    }

    static BigDecimal zeroSeNulo(BigDecimal valor) {
        return valor == null ? ZERO : valor;
    }

    static BigDecimal exigirPositivo(BigDecimal valor, String campo) {
        if (valor == null || valor.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe um valor maior que zero para calcular Metais Pesados.");
        }
        return valor;
    }

    static void exigirNaoNegativo(BigDecimal valor, String campo) {
        if (valor != null && valor.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": informe zero ou um valor positivo para calcular Metais Pesados.");
        }
    }

    static MetaisPesadosValores zeroSeNulo(MetaisPesadosValores valores) {
        if (valores == null) {
            return ZERO_VALORES;
        }
        return new MetaisPesadosValores(
                zeroSeNulo(valores.cd()),
                zeroSeNulo(valores.cu()),
                zeroSeNulo(valores.pb()),
                zeroSeNulo(valores.cr()),
                zeroSeNulo(valores.hg()),
                zeroSeNulo(valores.as())
        );
    }

    static MetaisPesadosValores escala(MetaisPesadosValores valores) {
        return map(valores, MetaisPesadosMath::escala);
    }

    static MetaisPesadosValores multiplicar(MetaisPesadosValores valores, BigDecimal fator) {
        return map(valores, valor -> valor.multiply(fator));
    }

    static MetaisPesadosValores dividir(MetaisPesadosValores valores, BigDecimal divisor) {
        return map(valores, valor -> valor.divide(divisor, SCALE, RoundingMode.HALF_UP));
    }

    static MetaisPesadosValores somar(MetaisPesadosValores primeiro, MetaisPesadosValores segundo) {
        return combine(primeiro, segundo, BigDecimal::add);
    }

    static MetaisPesadosValores subtrair(MetaisPesadosValores primeiro, MetaisPesadosValores segundo) {
        return combine(primeiro, segundo, BigDecimal::subtract);
    }

    static void exigirNaoNegativo(MetaisPesadosValores valores, String campo) {
        MetaisPesadosValores normalizados = zeroSeNulo(valores);
        exigirNaoNegativo(normalizados.cd(), campo + ".cd");
        exigirNaoNegativo(normalizados.cu(), campo + ".cu");
        exigirNaoNegativo(normalizados.pb(), campo + ".pb");
        exigirNaoNegativo(normalizados.cr(), campo + ".cr");
        exigirNaoNegativo(normalizados.hg(), campo + ".hg");
        exigirNaoNegativo(normalizados.as(), campo + ".as");
    }

    static MetaisPesadosValores mapear(MetaisPesadosValores valores, Function<BigDecimal, BigDecimal> mapper) {
        MetaisPesadosValores normalizados = zeroSeNulo(valores);
        return new MetaisPesadosValores(
                mapper.apply(normalizados.cd()),
                mapper.apply(normalizados.cu()),
                mapper.apply(normalizados.pb()),
                mapper.apply(normalizados.cr()),
                mapper.apply(normalizados.hg()),
                mapper.apply(normalizados.as())
        );
    }

    private static MetaisPesadosValores map(MetaisPesadosValores valores, Function<BigDecimal, BigDecimal> mapper) {
        return mapear(valores, mapper);
    }

    private static MetaisPesadosValores combine(
            MetaisPesadosValores primeiro,
            MetaisPesadosValores segundo,
            BiFunction<BigDecimal, BigDecimal, BigDecimal> combiner
    ) {
        MetaisPesadosValores a = zeroSeNulo(primeiro);
        MetaisPesadosValores b = zeroSeNulo(segundo);
        return new MetaisPesadosValores(
                combiner.apply(a.cd(), b.cd()),
                combiner.apply(a.cu(), b.cu()),
                combiner.apply(a.pb(), b.pb()),
                combiner.apply(a.cr(), b.cr()),
                combiner.apply(a.hg(), b.hg()),
                combiner.apply(a.as(), b.as())
        );
    }
}
