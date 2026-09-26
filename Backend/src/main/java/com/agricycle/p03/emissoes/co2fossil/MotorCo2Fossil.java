package com.agricycle.p03.emissoes.co2fossil;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Component
public class MotorCo2Fossil {

    public static final String VERSAO = "co2-fossil-ipcc-2006";

    private static final BigDecimal EF_LIMESTONE = new BigDecimal("0.12");
    private static final BigDecimal EF_DOLOMITE = new BigDecimal("0.13");
    private static final BigDecimal EF_UREA = new BigDecimal("0.2");
    private static final BigDecimal EF_UAN = new BigDecimal("12").divide(new BigDecimal("138.08"), 12, RoundingMode.HALF_UP);
    private static final BigDecimal EF_UAS = new BigDecimal("12").divide(new BigDecimal("192.2"), 12, RoundingMode.HALF_UP);

    public Co2FossilResultado calcular(
            EntradaCo2FossilRequest entrada,
            BigDecimal hectaresTalhao,
            BigDecimal produtividadeTonHa
    ) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha as aplicações que podem emitir CO2 fóssil antes de calcular.");
        }
        BigDecimal hectares = Co2FossilMath.exigirPositivo(hectaresTalhao, "hectaresTalhao");
        BigDecimal produtividade = Co2FossilMath.exigirPositivo(produtividadeTonHa, "produtividadeTonHa");

        BigDecimal calcarioNaoDolomitico = Co2FossilMath.quantidade(entrada.calcarioNaoDolomiticoKg(), "calcarioNaoDolomiticoKg");
        BigDecimal calcarioDolomitico = Co2FossilMath.quantidade(entrada.calcarioDolomiticoKg(), "calcarioDolomiticoKg");
        BigDecimal ureia = Co2FossilMath.quantidade(entrada.ureiaKg(), "ureiaKg");
        BigDecimal uan = Co2FossilMath.quantidade(entrada.uanKg(), "uanKg");
        BigDecimal uas = Co2FossilMath.quantidade(entrada.uasKg(), "uasKg");

        Fonte fonteCalcarioNaoDolomitico = calcularFonte("calcario_nao_dolomitico", calcarioNaoDolomitico, EF_LIMESTONE);
        Fonte fonteCalcarioDolomitico = calcularFonte("calcario_dolomitico", calcarioDolomitico, EF_DOLOMITE);
        Fonte fonteUreia = calcularFonte("ureia", ureia, EF_UREA);
        Fonte fonteUan = calcularFonte("uan", uan, EF_UAN);
        Fonte fonteUas = calcularFonte("uas", uas, EF_UAS);

        BigDecimal carbonoEmitido = fonteCalcarioNaoDolomitico.carbonoKgC()
                .add(fonteCalcarioDolomitico.carbonoKgC())
                .add(fonteUreia.carbonoKgC())
                .add(fonteUan.carbonoKgC())
                .add(fonteUas.carbonoKgC());
        BigDecimal co2Fossil = carbonoEmitido.multiply(Co2FossilMath.FATOR_CONVERSAO_C_PARA_CO2);
        BigDecimal co2FossilHa = co2Fossil.divide(hectares, Co2FossilMath.SCALE, RoundingMode.HALF_UP);
        BigDecimal toneladasProduzidas = hectares.multiply(produtividade);
        BigDecimal porTonelada = co2Fossil.divide(toneladasProduzidas, Co2FossilMath.SCALE, RoundingMode.HALF_UP);

        return new Co2FossilResultado(
                VERSAO,
                Co2FossilMath.escala(calcarioNaoDolomitico),
                Co2FossilMath.escala(calcarioDolomitico),
                Co2FossilMath.escala(ureia),
                Co2FossilMath.escala(uan),
                Co2FossilMath.escala(uas),
                new Co2FossilComponentes(
                        fonteCalcarioNaoDolomitico.emissaoKgCo2Escalada(),
                        fonteCalcarioDolomitico.emissaoKgCo2Escalada(),
                        fonteUreia.emissaoKgCo2Escalada(),
                        fonteUan.emissaoKgCo2Escalada(),
                        fonteUas.emissaoKgCo2Escalada()
                ),
                Co2FossilMath.escala(carbonoEmitido),
                Co2FossilMath.escala(co2Fossil),
                co2FossilHa,
                porTonelada,
                List.of(
                        fonteCalcarioNaoDolomitico.toDetalhe(),
                        fonteCalcarioDolomitico.toDetalhe(),
                        fonteUreia.toDetalhe(),
                        fonteUan.toDetalhe(),
                        fonteUas.toDetalhe()
                ),
                List.of()
        );
    }

    private Fonte calcularFonte(String componente, BigDecimal massaKg, BigDecimal fatorKgCPorKg) {
        BigDecimal carbonoKgC = massaKg.multiply(fatorKgCPorKg);
        BigDecimal emissaoKgCo2 = carbonoKgC.multiply(Co2FossilMath.FATOR_CONVERSAO_C_PARA_CO2);
        return new Fonte(componente, massaKg, fatorKgCPorKg, carbonoKgC, emissaoKgCo2);
    }

    private record Fonte(
            String componente,
            BigDecimal massaKg,
            BigDecimal fatorKgCPorKg,
            BigDecimal carbonoKgC,
            BigDecimal emissaoKgCo2
    ) {
        BigDecimal emissaoKgCo2Escalada() {
            return Co2FossilMath.escala(emissaoKgCo2);
        }

        DetalheCalculoCo2Fossil toDetalhe() {
            return new DetalheCalculoCo2Fossil(
                    componente,
                    emissaoKgCo2Escalada(),
                    Map.of(
                            "massaKg", Co2FossilMath.escala(massaKg),
                            "fatorKgCPorKg", Co2FossilMath.escala(fatorKgCPorKg),
                            "carbonoKgC", Co2FossilMath.escala(carbonoKgC),
                            "fatorConversaoCParaCo2", Co2FossilMath.escala(Co2FossilMath.FATOR_CONVERSAO_C_PARA_CO2)
                    )
            );
        }
    }
}
