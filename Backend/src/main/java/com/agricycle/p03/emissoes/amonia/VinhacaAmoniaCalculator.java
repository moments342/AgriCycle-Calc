package com.agricycle.p03.emissoes.amonia;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class VinhacaAmoniaCalculator {

    private static final BigDecimal N_TOTAL_DEFAULT_BR = new BigDecimal("0.38");
    private static final BigDecimal FRACAO_TAN = new BigDecimal("0.5");
    private static final BigDecimal FATOR_EMISSAO_TAN = new BigDecimal("0.6");

    ResultadoParcialAmonia calcular(List<VinhacaEntrada> entradas) {
        List<VinhacaEntrada> vinhacas = AmoniaMath.lista(entradas);
        if (vinhacas.isEmpty()) {
            return new ResultadoParcialAmonia(AmoniaMath.ZERO.setScale(AmoniaMath.SCALE), List.of(), List.of());
        }

        BigDecimal total = BigDecimal.ZERO;
        List<DetalheCalculoAmonia> detalhes = new ArrayList<>();
        List<String> alertas = new ArrayList<>();

        for (VinhacaEntrada entrada : vinhacas) {
            validarEntrada(entrada);
            BigDecimal volumeM3Ha = volumeM3Ha(entrada);
            BigDecimal nTotal = entrada.nitrogenioTotalKgNM3();
            if (nTotal == null) {
                nTotal = N_TOTAL_DEFAULT_BR;
                alertas.add("Vinhaca sem teor de N total informado: usado default BR de 0.38 kg N/m3.");
            } else {
                AmoniaMath.exigirNaoNegativo(nTotal, "vinhacas.nitrogenioTotalKgNM3");
            }

            BigDecimal nTotalAplicado = volumeM3Ha.multiply(nTotal);
            BigDecimal tan = nTotalAplicado.multiply(FRACAO_TAN);
            BigDecimal emissaoNh3N = tan.multiply(FATOR_EMISSAO_TAN);
            BigDecimal emissao = emissaoNh3N.multiply(AmoniaMath.CONVERSAO_NH3_N_PARA_NH3);
            total = total.add(emissao);

            Map<String, BigDecimal> valores = new LinkedHashMap<>();
            valores.put("volumeM3Ha", AmoniaMath.escala(volumeM3Ha));
            valores.put("nitrogenioTotalKgNM3", nTotal);
            valores.put("tanKgNHa", AmoniaMath.escala(tan));
            valores.put("emissaoNh3NKgNHa", AmoniaMath.escala(emissaoNh3N));
            detalhes.add(new DetalheCalculoAmonia("vinhaca", "Vinasse", AmoniaMath.escala(emissao), valores));
        }

        return new ResultadoParcialAmonia(AmoniaMath.escala(total), detalhes, alertas);
    }

    private void validarEntrada(VinhacaEntrada entrada) {
        if (entrada == null) {
            throw new IllegalArgumentException("Aplicacao de vinhaca nao pode ser nula.");
        }
        if (entrada.unidade() == null
                || (entrada.unidade() != UnidadeAplicacao.M3_HA
                && entrada.unidade() != UnidadeAplicacao.L_HA
                && entrada.unidade() != UnidadeAplicacao.MM_LAMINA)) {
            throw new IllegalArgumentException("Unidade invalida para vinhaca: " + entrada.unidade());
        }
        AmoniaMath.exigirNaoNegativo(entrada.volume(), "vinhacas.volume");
    }

    private BigDecimal volumeM3Ha(VinhacaEntrada entrada) {
        return switch (entrada.unidade()) {
            case M3_HA -> entrada.volume();
            case L_HA -> entrada.volume().divide(AmoniaMath.MIL);
            case MM_LAMINA -> entrada.volume().multiply(AmoniaMath.DEZ);
            case KG_HA, TON_HA -> throw new IllegalArgumentException("Unidade de massa nao e valida para vinhaca.");
        };
    }
}
