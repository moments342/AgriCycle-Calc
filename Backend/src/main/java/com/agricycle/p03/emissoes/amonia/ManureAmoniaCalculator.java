package com.agricycle.p03.emissoes.amonia;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class ManureAmoniaCalculator {

    ResultadoParcialAmonia calcular(List<ManureEntrada> entradas) {
        List<ManureEntrada> manures = AmoniaMath.lista(entradas);
        if (manures.isEmpty()) {
            return new ResultadoParcialAmonia(AmoniaMath.ZERO.setScale(AmoniaMath.SCALE), List.of(), List.of());
        }

        BigDecimal total = BigDecimal.ZERO;
        List<DetalheCalculoAmonia> detalhes = new ArrayList<>();

        for (ManureEntrada entrada : manures) {
            ParametrosManure parametros = validarEObterParametros(entrada);
            BigDecimal quantidadeKgHa = quantidadeKgHa(entrada);
            BigDecimal tanKgNHa = parametros.tanPorM3()
                    ? quantidadeKgHa.multiply(parametros.coeficienteTan()).divide(entrada.densidadeKgM3(), 12, java.math.RoundingMode.HALF_UP)
                    : quantidadeKgHa.multiply(parametros.coeficienteTan()).divide(AmoniaMath.MIL);
            BigDecimal cSeason = entrada.fatorSazonalPercentual().divide(AmoniaMath.CEM);
            BigDecimal cx = parametros.cxBase().multiply(cSeason);
            BigDecimal emissao = tanKgNHa
                    .multiply(parametros.er().add(parametros.cApp()))
                    .multiply(cx)
                    .multiply(AmoniaMath.CONVERSAO_NH3_N_PARA_NH3);
            total = total.add(emissao);

            Map<String, BigDecimal> valores = new LinkedHashMap<>();
            valores.put("quantidadeKgHa", AmoniaMath.escala(quantidadeKgHa));
            valores.put("tanKgNHa", AmoniaMath.escala(tanKgNHa));
            valores.put("er", parametros.er());
            valores.put("cApp", parametros.cApp());
            valores.put("cx", AmoniaMath.escala(cx));
            detalhes.add(new DetalheCalculoAmonia(
                    "manure",
                    entrada.grupoAnimal().name() + " " + entrada.tipo().name(),
                    AmoniaMath.escala(emissao),
                    valores
            ));
        }

        return new ResultadoParcialAmonia(AmoniaMath.escala(total), detalhes, List.of());
    }

    private ParametrosManure validarEObterParametros(ManureEntrada entrada) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha os dados da aplicação de esterco antes de calcular.");
        }
        if (entrada.grupoAnimal() == null) {
            throw new IllegalArgumentException("Selecione o grupo animal de origem do esterco.");
        }
        if (entrada.tipo() == null) {
            throw new IllegalArgumentException("Selecione o tipo de esterco aplicado.");
        }
        if (entrada.tipo() == TipoManure.CATTLE_SLURRY) {
            throw new IllegalArgumentException("O cálculo de Amônia disponível nesta versão não inclui esterco bovino líquido (Cattle slurry). Confira o tipo informado e os limites do método.");
        }
        if (entrada.unidade() == null
                || (entrada.unidade() != UnidadeAplicacao.KG_HA
                && entrada.unidade() != UnidadeAplicacao.TON_HA
                && entrada.unidade() != UnidadeAplicacao.L_HA
                && entrada.unidade() != UnidadeAplicacao.M3_HA)) {
            throw new IllegalArgumentException("Para o esterco, selecione kg/ha, t/ha, L/ha ou m³/ha.");
        }
        AmoniaMath.exigirNaoNegativo(entrada.quantidade(), "manures.quantidade");
        AmoniaMath.exigirPercentual(entrada.fatorSazonalPercentual(), "manures.fatorSazonalPercentual");

        ParametrosManure parametros = parametros(entrada.grupoAnimal(), entrada.tipo());
        if (parametros == null) {
            throw new IllegalArgumentException("Esta combinação de grupo animal e tipo de esterco não está disponível no cálculo de Amônia. Confira as duas opções selecionadas.");
        }
        if (parametros.tanPorM3()
                || entrada.unidade() == UnidadeAplicacao.L_HA
                || entrada.unidade() == UnidadeAplicacao.M3_HA) {
            AmoniaMath.exigirPositivo(entrada.densidadeKgM3(), "manures.densidadeKgM3");
        }
        return parametros;
    }

    private BigDecimal quantidadeKgHa(ManureEntrada entrada) {
        return switch (entrada.unidade()) {
            case KG_HA -> entrada.quantidade();
            case TON_HA -> entrada.quantidade().multiply(AmoniaMath.MIL);
            case L_HA -> entrada.quantidade().multiply(entrada.densidadeKgM3()).divide(AmoniaMath.MIL);
            case M3_HA -> entrada.quantidade().multiply(entrada.densidadeKgM3());
            case MM_LAMINA -> throw new IllegalArgumentException("Para esterco, use uma unidade de massa ou volume disponível no formulário. A lâmina em milímetros não é aceita.");
        };
    }

    private ParametrosManure parametros(GrupoAnimal grupo, TipoManure tipo) {
        return switch (grupo) {
            case CATTLE -> switch (tipo) {
                case LIQUID_MANURE -> parametros("2.3", true, "0.50", "-0.029", "0.9312");
                case LOW_EXCREMENT_LIQUID_MANURE -> parametros("3.2", true, "0.50", "-0.029", "0.9312");
                case STAPLE_MANURE -> parametros("0.8", false, "0.80", "0", "0.88");
                case SOLID_MANURE_FORM_LOOSE_HOUSING -> parametros("1.3", false, "0.80", "0", "0.88");
                default -> null;
            };
            case PIGS -> switch (tipo) {
                case LIQUID_MANURE -> parametros("4.2", true, "0.35", "-0.029", "0.9312");
                case SOLID_MANURE -> parametros("2.3", false, "0.80", "0", "0.88");
                default -> null;
            };
            case POULTRY -> switch (tipo) {
                // BR - Calc!I32 soma as camas de frangos e frangas com o mesmo coeficiente de TAN.
                case BROILER_MANURE, PULLET_LITTER -> parametros("10.0", false, "0.65", "0", "0.82");
                case LAYING_HEN_MANURE -> parametros("6.3", false, "0.30", "0", "0.82");
                case LAYING_HEN_LITTER -> parametros("7.0", false, "0.30", "0", "0.82");
                case DRIED_POULTRY_LITTER -> parametros("9.0", false, "0.30", "0", "0.82");
                default -> null;
            };
        };
    }

    private ParametrosManure parametros(String coeficienteTan, boolean tanPorM3, String er, String cApp, String cxBase) {
        return new ParametrosManure(
                new BigDecimal(coeficienteTan),
                tanPorM3,
                new BigDecimal(er),
                new BigDecimal(cApp),
                new BigDecimal(cxBase)
        );
    }

    private record ParametrosManure(
            BigDecimal coeficienteTan,
            boolean tanPorM3,
            BigDecimal er,
            BigDecimal cApp,
            BigDecimal cxBase
    ) {
    }
}
