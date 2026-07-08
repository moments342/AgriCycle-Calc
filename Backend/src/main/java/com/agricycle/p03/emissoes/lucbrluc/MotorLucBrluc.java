package com.agricycle.p03.emissoes.lucbrluc;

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
            throw new IllegalArgumentException("Entrada de LUC BRLUC nao foi informada.");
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
                emissaoLucTco2HaAno.compareTo(LucBrlucMath.ZERO) == 0
                        ? List.of("LUC BRLUC sem taxa informada; resultado tratado como zero conforme D227 vazio.")
                        : List.of()
        );
    }

    private void exigirTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Informe " + campo + " para auditar LUC BRLUC.");
        }
    }

    private String textoOuNulo(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
