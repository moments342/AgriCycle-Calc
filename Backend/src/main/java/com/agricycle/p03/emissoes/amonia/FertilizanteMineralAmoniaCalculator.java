package com.agricycle.p03.emissoes.amonia;

import com.agricycle.p03.fertilizantes.AplicacaoFertilizante;
import com.agricycle.p03.fertilizantes.NormalizadorNutrientesFertilizante;
import com.agricycle.p03.fertilizantes.NutrientesFertilizanteResultado;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class FertilizanteMineralAmoniaCalculator {

    private final NormalizadorNutrientesFertilizante normalizador;

    FertilizanteMineralAmoniaCalculator(NormalizadorNutrientesFertilizante normalizador) {
        this.normalizador = normalizador;
    }

    ResultadoParcialAmonia calcular(ContextoAmonia contexto, List<FertilizanteMineralEntrada> entradas) {
        List<FertilizanteMineralEntrada> fertilizantes = AmoniaMath.lista(entradas);
        if (fertilizantes.isEmpty()) {
            return new ResultadoParcialAmonia(AmoniaMath.ZERO.setScale(AmoniaMath.SCALE), List.of(), List.of());
        }
        if (contexto == null || contexto.condicaoClimatica() == null || contexto.phSolo() == null) {
            throw new IllegalArgumentException("Para calcular o uso de fertilizante mineral, informe a condição climática e o pH do solo.");
        }

        boolean phAlto = contexto.phSolo().compareTo(new BigDecimal("7")) > 0;
        BigDecimal total = BigDecimal.ZERO;
        List<DetalheCalculoAmonia> detalhes = new ArrayList<>();

        for (FertilizanteMineralEntrada entrada : fertilizantes) {
            validarEntrada(entrada);
            BigDecimal doseKgHa = doseKgHa(entrada);
            NutrientesFertilizanteResultado nutrientes = normalizar(entrada, doseKgHa);
            BigDecimal kgNHa = nutrientes.nitrogenioKgHa();
            BigDecimal fator = fator(entrada.grupoCalculo(), contexto.condicaoClimatica(), phAlto);
            BigDecimal emissao = kgNHa.multiply(fator).divide(AmoniaMath.MIL);
            total = total.add(emissao);

            Map<String, BigDecimal> valores = new LinkedHashMap<>();
            valores.put("doseKgHa", AmoniaMath.escala(doseKgHa));
            valores.put("fracaoNitrogenio", nutrientes.fracaoNitrogenio());
            valores.put("fracaoP2o5", nutrientes.fracaoP2o5());
            valores.put("fracaoK2o", nutrientes.fracaoK2o());
            valores.put("kgNHa", AmoniaMath.escala(kgNHa));
            valores.put("fatorGNh3PorKgN", fator);
            detalhes.add(new DetalheCalculoAmonia(
                    "fertilizante_mineral",
                    nomeItem(entrada),
                    AmoniaMath.escala(emissao),
                    valores
            ));
        }

        return new ResultadoParcialAmonia(AmoniaMath.escala(total), detalhes, List.of());
    }

    private void validarEntrada(FertilizanteMineralEntrada entrada) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha os dados da aplicação de fertilizante mineral antes de calcular.");
        }
        if (ehPotassiumNitrate(entrada.fertilizante()) && entrada.grupoCalculo() == null) {
            throw new IllegalArgumentException("Selecione o grupo de cálculo do nitrato de potássio para evitar contar a mesma aplicação duas vezes.");
        }
        if (entrada.grupoCalculo() == null) {
            throw new IllegalArgumentException("Selecione o grupo de cálculo do fertilizante mineral.");
        }
        if (entrada.unidade() != UnidadeAplicacao.KG_HA && entrada.unidade() != UnidadeAplicacao.L_HA) {
            throw new IllegalArgumentException("Para o fertilizante mineral, selecione kg/ha ou L/ha.");
        }
        AmoniaMath.exigirNaoNegativo(entrada.quantidade(), "fertilizantesMinerais.quantidade");
        if (entrada.unidade() == UnidadeAplicacao.L_HA) {
            AmoniaMath.exigirPositivo(entrada.densidadeKgM3(), "fertilizantesMinerais.densidadeKgM3");
        }
    }

    private NutrientesFertilizanteResultado normalizar(FertilizanteMineralEntrada entrada, BigDecimal doseKgHa) {
        return normalizador.normalizar(new AplicacaoFertilizante(
                entrada.fertilizante(),
                doseKgHa,
                fracao(entrada.percentualN()),
                fracao(entrada.percentualP2o5()),
                fracao(entrada.percentualK2o())
        ));
    }

    private BigDecimal fracao(BigDecimal percentual) {
        return percentual == null ? null : percentual.divide(AmoniaMath.CEM);
    }

    private BigDecimal doseKgHa(FertilizanteMineralEntrada entrada) {
        BigDecimal quantidade = entrada.quantidade();
        if (entrada.unidade() == UnidadeAplicacao.KG_HA) {
            return quantidade;
        }
        return quantidade.multiply(entrada.densidadeKgM3()).divide(AmoniaMath.MIL);
    }

    private boolean ehPotassiumNitrate(String fertilizante) {
        if (fertilizante == null) {
            return false;
        }
        String normalizado = fertilizante.trim().replace('-', '_').replace(' ', '_').toUpperCase();
        return "POTASSIUM_NITRATE".equals(normalizado);
    }

    private String nomeItem(FertilizanteMineralEntrada entrada) {
        if (entrada.fertilizante() != null && !entrada.fertilizante().isBlank()) {
            return entrada.fertilizante();
        }
        return entrada.grupoCalculo().name();
    }

    private BigDecimal fator(GrupoFertilizante grupo, CondicaoClimatica clima, boolean phAlto) {
        return switch (grupo) {
            case ANHYDROUS_AMMONIA -> fatorPorClima(clima, phAlto, "19", "35", "20", "36", "25", "46");
            case AMMONIUM_NITRATE_AN -> fatorPorClima(clima, phAlto, "15", "32", "16", "33", "20", "41");
            case AMMONIUM_PHOSPHATE_AP -> fatorPorClima(clima, phAlto, "50", "91", "51", "94", "64", "117");
            case AMMONIUM_SULPHATE_AS -> fatorPorClima(clima, phAlto, "90", "165", "92", "170", "115", "212");
            case CALCIUM_AMMONIUM_NITRATE_CAN -> fatorPorClima(clima, phAlto, "8", "17", "8", "17", "10", "21");
            case NK_FERTILIZER -> fatorPorClima(clima, phAlto, "15", "32", "22", "33", "20", "41");
            case NPK_FERTILIZER -> fatorPorClima(clima, phAlto, "50", "91", "67", "94", "64", "117");
            case NP_FERTILIZER -> fatorPorClima(clima, phAlto, "50", "91", "67", "94", "64", "117");
            case N_SOLUTIONS -> fatorPorClima(clima, phAlto, "98", "95", "100", "97", "126", "122");
            case OTHER_STRAIGHT_COMPOUNDS -> fatorPorClima(clima, phAlto, "10", "19", "14", "20", "13", "25");
            case UREA -> fatorPorClima(clima, phAlto, "155", "164", "159", "168", "198", "210");
        };
    }

    private BigDecimal fatorPorClima(
            CondicaoClimatica clima,
            boolean phAlto,
            String coolNormal,
            String coolHigh,
            String temperateNormal,
            String temperateHigh,
            String warmNormal,
            String warmHigh
    ) {
        String valor = switch (clima) {
            case COOL -> phAlto ? coolHigh : coolNormal;
            case TEMPERATE -> phAlto ? temperateHigh : temperateNormal;
            case WARM -> phAlto ? warmHigh : warmNormal;
        };
        return new BigDecimal(valor);
    }
}
