package com.agricycle.p03.emissoes.lucbrluc;

import com.agricycle.p03.comum.RotulosCampos;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Component
public class MotorLucBrluc {

    public static final String VERSAO = "luc-brluc-v1";

    public LucBrlucResultado calcular(
            EntradaLucBrlucRequest entrada,
            BigDecimal hectaresTalhao,
            BigDecimal produtividadeTonHa
    ) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha a taxa e os dados de mudança de uso da terra antes de calcular.");
        }
        BigDecimal hectares = LucBrlucMath.exigirPositivo(hectaresTalhao, "hectaresTalhao");
        BigDecimal produtividade = LucBrlucMath.exigirPositivo(produtividadeTonHa, "produtividadeTonHa");
        BigDecimal emissaoLucTco2HaAno = LucBrlucMath.zeroSeNulo(
                LucBrlucMath.exigirNaoNegativo(entrada.emissaoLucTco2HaAno(), "emissaoLucTco2HaAno")
        );

        if (emissaoLucTco2HaAno.compareTo(LucBrlucMath.ZERO) > 0) {
            exigirTexto(entrada.fonteLuc(), "fonteLuc");
            exigirTexto(entrada.periodoBrluc(), "periodoBrluc");
            exigirTexto(entrada.produtoAgricola(), "produtoAgricola");
            exigirTexto(entrada.geografiaBrluc(), "geografiaBrluc");
        }

        BigDecimal co2LucKgHaAno = emissaoLucTco2HaAno.multiply(LucBrlucMath.TONELADA_PARA_KG);
        BigDecimal co2LucKgTalhaoAno = co2LucKgHaAno.multiply(hectares);
        BigDecimal porTonelada = co2LucKgHaAno.divide(produtividade, LucBrlucMath.SCALE, RoundingMode.HALF_UP);

        DetalheCalculoLucBrluc detalhe = new DetalheCalculoLucBrluc(
                "co2LucKgHaAno",
                LucBrlucMath.escala(co2LucKgHaAno),
                Map.of(
                        "emissaoLucTco2HaAno", LucBrlucMath.escala(emissaoLucTco2HaAno),
                        "conversaoToneladaParaKg", LucBrlucMath.escala(LucBrlucMath.TONELADA_PARA_KG)
                )
        );

        return new LucBrlucResultado(
                VERSAO,
                LucBrlucMath.escala(emissaoLucTco2HaAno),
                textoOuNulo(entrada.fonteLuc()),
                textoOuNulo(entrada.periodoBrluc()),
                textoOuNulo(entrada.produtoAgricola()),
                textoOuNulo(entrada.geografiaBrluc()),
                LucBrlucMath.escala(co2LucKgHaAno),
                LucBrlucMath.escala(co2LucKgTalhaoAno),
                LucBrlucMath.escala(porTonelada),
                List.of(detalhe),
                // Legado BR - Calc!D227 vazio: taxa ausente vira zero somente neste motor anterior.
                emissaoLucTco2HaAno.compareTo(LucBrlucMath.ZERO) == 0
                        ? List.of("Sem taxa informada, o cálculo anterior de mudança de uso da terra usa zero conforme a metodologia legada. Isso não confirma ausência de emissão.")
                        : List.of()
        );
    }

    private void exigirTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(RotulosCampos.nome(campo) + ": preencha este dado para identificar a origem da taxa de mudança de uso da terra.");
        }
    }

    private String textoOuNulo(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
