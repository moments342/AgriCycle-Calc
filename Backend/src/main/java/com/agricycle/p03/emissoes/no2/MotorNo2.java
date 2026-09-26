package com.agricycle.p03.emissoes.no2;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class MotorNo2 {

    public static final String VERSAO = "no2-wfldb-2019-br";

    public No2Resultado calcular(
            EntradaNo2Request entrada,
            BigDecimal hectaresTalhao,
            BigDecimal produtividadeTonHa
    ) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha as fontes de nitrogênio e os dados de Amônia necessários ao cálculo de NO2.");
        }
        BigDecimal hectares = No2Math.exigirPositivo(hectaresTalhao, "hectaresTalhao");
        BigDecimal produtividade = produtividadeTonHa == null ? null
                : No2Math.exigirPositivo(produtividadeTonHa, "produtividadeTonHa");
        validarNaoNegativos(entrada);

        BigDecimal nitrogenioMineral = No2Math.zeroSeNulo(entrada.nitrogenioMineralKgNHa());
        ValorComOrigem nitrogenioVinhaca = nitrogenioVinhaca(entrada);
        BigDecimal nitrogenioOrganico = nitrogenioOrganicoSemVinhaca(entrada).add(nitrogenioVinhaca.valor());
        BigDecimal nitrogenioAplicadoTotal = nitrogenioMineral.add(nitrogenioOrganico);

        BigDecimal amoniaMineral = No2Math.zeroSeNulo(entrada.amoniaMineralKgNh3Ha());
        BigDecimal amoniaManure = No2Math.zeroSeNulo(entrada.amoniaManureKgNh3Ha());
        BigDecimal amoniaVinhaca = No2Math.zeroSeNulo(entrada.amoniaVinhacaKgNh3Ha());
        BigDecimal amoniaTotal = amoniaMineral.add(amoniaManure).add(amoniaVinhaca);
        BigDecimal nitrogenioVolatilizado = amoniaTotal.multiply(No2Math.CONVERSAO_NH3_PARA_N);
        BigDecimal nitrogenioBaseNo2 = nitrogenioAplicadoTotal.subtract(nitrogenioVolatilizado);
        BigDecimal emissaoNoxN = nitrogenioBaseNo2.multiply(No2Math.FATOR_EMISSAO_NOX_N);
        BigDecimal emissaoNo2 = emissaoNoxN.multiply(No2Math.CONVERSAO_NOX_N_PARA_NO2);
        BigDecimal emissaoNo2Talhao = emissaoNo2.multiply(hectares);
        BigDecimal emissaoNo2PorTonelada = produtividade == null ? null
                : emissaoNo2.divide(produtividade, No2Math.SCALE, RoundingMode.HALF_UP);

        List<DetalheCalculoNo2> detalhes = List.of(
                new DetalheCalculoNo2(
                        "nitrogenioAplicadoTotalKgNHa",
                        No2Math.escala(nitrogenioAplicadoTotal),
                        Map.of(
                                "nitrogenioMineralKgNHa", No2Math.escala(nitrogenioMineral),
                                "nitrogenioOrganicoKgNHa", No2Math.escala(nitrogenioOrganico),
                                "nitrogenioVinhacaKgNHa", No2Math.escala(nitrogenioVinhaca.valor())
                        )
                ),
                new DetalheCalculoNo2(
                        "nitrogenioVolatilizadoComoNh3NKgNHa",
                        No2Math.escala(nitrogenioVolatilizado),
                        Map.of(
                                "amoniaMineralKgNh3Ha", No2Math.escala(amoniaMineral),
                                "amoniaManureKgNh3Ha", No2Math.escala(amoniaManure),
                                "amoniaVinhacaKgNh3Ha", No2Math.escala(amoniaVinhaca),
                                "conversaoNh3ParaN", No2Math.escala(No2Math.CONVERSAO_NH3_PARA_N)
                        )
                ),
                new DetalheCalculoNo2(
                        "emissaoNo2KgHa",
                        No2Math.escala(emissaoNo2),
                        Map.of(
                                "nitrogenioBaseNo2KgNHa", No2Math.escala(nitrogenioBaseNo2),
                                "fatorEmissaoNoxN", No2Math.escala(No2Math.FATOR_EMISSAO_NOX_N),
                                "conversaoNoxNParaNo2", No2Math.escala(No2Math.CONVERSAO_NOX_N_PARA_NO2)
                        )
                )
        );

        return new No2Resultado(
                VERSAO,
                No2Math.escala(nitrogenioMineral),
                No2Math.escala(nitrogenioOrganico),
                No2Math.escala(nitrogenioVinhaca.valor()),
                nitrogenioVinhaca.origem(),
                No2Math.escala(nitrogenioAplicadoTotal),
                No2Math.escala(amoniaMineral),
                No2Math.escala(amoniaManure),
                No2Math.escala(amoniaVinhaca),
                No2Math.escala(amoniaTotal),
                No2Math.escala(nitrogenioVolatilizado),
                No2Math.escala(nitrogenioBaseNo2),
                No2Math.escala(No2Math.FATOR_EMISSAO_NOX_N),
                No2Math.escala(emissaoNoxN),
                No2Math.escala(No2Math.CONVERSAO_NOX_N_PARA_NO2),
                No2Math.escala(emissaoNo2),
                No2Math.escala(emissaoNo2Talhao),
                emissaoNo2PorTonelada == null ? null : No2Math.escala(emissaoNo2PorTonelada),
                No2Math.escala(hectares),
                produtividade == null ? null : No2Math.escala(produtividade),
                detalhes,
                alertas(amoniaTotal, nitrogenioBaseNo2)
        );
    }

    private BigDecimal nitrogenioOrganicoSemVinhaca(EntradaNo2Request entrada) {
        return No2Math.zeroSeNulo(entrada.cattleLiquidManureKgNHa())
                .add(No2Math.zeroSeNulo(entrada.cattleSlurryKgNHa()))
                .add(No2Math.zeroSeNulo(entrada.cattleStapleManureKgNHa()))
                .add(No2Math.zeroSeNulo(entrada.cattleLooseHousingManureKgNHa()))
                .add(No2Math.zeroSeNulo(entrada.layingHenLitterKgNHa()))
                .add(No2Math.zeroSeNulo(entrada.broilerLitterKgNHa()))
                .add(No2Math.zeroSeNulo(entrada.layingHenManureKgNHa()))
                .add(No2Math.zeroSeNulo(entrada.pigLiquidManureKgNHa()))
                .add(No2Math.zeroSeNulo(entrada.pigSolidManureKgNHa()))
                .add(No2Math.zeroSeNulo(entrada.pulletLitterKgNHa()))
                .add(No2Math.zeroSeNulo(entrada.filterCakeKgNHa()));
    }

    private ValorComOrigem nitrogenioVinhaca(EntradaNo2Request entrada) {
        BigDecimal informado = entrada.nitrogenioVinhacaKgNHa();
        if (informado != null && informado.compareTo(No2Math.ZERO) > 0) {
            return new ValorComOrigem(informado, "INFORMADO");
        }
        BigDecimal volume = No2Math.zeroSeNulo(entrada.volumeVinhacaM3Ha());
        if (volume.compareTo(No2Math.ZERO) == 0) {
            return new ValorComOrigem(No2Math.ZERO, "NAO_INFORMADO");
        }
        BigDecimal teor = entrada.nitrogenioTotalVinhacaKgNM3() == null
                || entrada.nitrogenioTotalVinhacaKgNM3().compareTo(No2Math.ZERO) == 0
                ? No2Math.N_PADRAO_VINHACA_KG_N_M3
                : entrada.nitrogenioTotalVinhacaKgNM3();
        String origem = teor.compareTo(No2Math.N_PADRAO_VINHACA_KG_N_M3) == 0
                ? "VOLUME_TEORE_PADRAO"
                : "VOLUME_TEORE_INFORMADO";
        return new ValorComOrigem(volume.multiply(teor), origem);
    }

    private void validarNaoNegativos(EntradaNo2Request entrada) {
        No2Math.exigirNaoNegativo(entrada.nitrogenioMineralKgNHa(), "nitrogenioMineralKgNHa");
        No2Math.exigirNaoNegativo(entrada.cattleLiquidManureKgNHa(), "cattleLiquidManureKgNHa");
        No2Math.exigirNaoNegativo(entrada.cattleSlurryKgNHa(), "cattleSlurryKgNHa");
        No2Math.exigirNaoNegativo(entrada.cattleStapleManureKgNHa(), "cattleStapleManureKgNHa");
        No2Math.exigirNaoNegativo(entrada.cattleLooseHousingManureKgNHa(), "cattleLooseHousingManureKgNHa");
        No2Math.exigirNaoNegativo(entrada.layingHenLitterKgNHa(), "layingHenLitterKgNHa");
        No2Math.exigirNaoNegativo(entrada.broilerLitterKgNHa(), "broilerLitterKgNHa");
        No2Math.exigirNaoNegativo(entrada.layingHenManureKgNHa(), "layingHenManureKgNHa");
        No2Math.exigirNaoNegativo(entrada.pigLiquidManureKgNHa(), "pigLiquidManureKgNHa");
        No2Math.exigirNaoNegativo(entrada.pigSolidManureKgNHa(), "pigSolidManureKgNHa");
        No2Math.exigirNaoNegativo(entrada.pulletLitterKgNHa(), "pulletLitterKgNHa");
        No2Math.exigirNaoNegativo(entrada.filterCakeKgNHa(), "filterCakeKgNHa");
        No2Math.exigirNaoNegativo(entrada.nitrogenioVinhacaKgNHa(), "nitrogenioVinhacaKgNHa");
        No2Math.exigirNaoNegativo(entrada.volumeVinhacaM3Ha(), "volumeVinhacaM3Ha");
        No2Math.exigirNaoNegativo(entrada.nitrogenioTotalVinhacaKgNM3(), "nitrogenioTotalVinhacaKgNM3");
        No2Math.exigirNaoNegativo(entrada.amoniaMineralKgNh3Ha(), "amoniaMineralKgNh3Ha");
        No2Math.exigirNaoNegativo(entrada.amoniaManureKgNh3Ha(), "amoniaManureKgNh3Ha");
        No2Math.exigirNaoNegativo(entrada.amoniaVinhacaKgNh3Ha(), "amoniaVinhacaKgNh3Ha");
    }

    private List<String> alertas(BigDecimal amoniaTotal, BigDecimal nitrogenioBaseNo2) {
        List<String> alertas = new ArrayList<>();
        if (amoniaTotal.compareTo(No2Math.ZERO) == 0) {
            alertas.add("A Amônia não foi informada. O cálculo de NO2 foi feito sem descontar o nitrogênio volatilizado como NH3. Confira essa ausência antes de usar o resultado.");
        }
        if (nitrogenioBaseNo2.compareTo(No2Math.ZERO) < 0) {
            alertas.add("A Amônia convertida em nitrogênio supera o nitrogênio aplicado, deixando a base de NO2 negativa. O valor foi mantido para consulta; confira as quantidades e as unidades informadas.");
        }
        return alertas;
    }

    private record ValorComOrigem(BigDecimal valor, String origem) {
    }
}
