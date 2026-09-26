package com.agricycle.p03.emissoes.carbonouptake;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Component
public class MotorCarbonUptake {

    public static final String VERSAO = "carbon-uptake-wfldb-2019";

    public CarbonUptakeResultado calcular(
            EntradaCarbonUptakeRequest entrada,
            BigDecimal hectaresTalhao,
            BigDecimal produtividadeTonHa
    ) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha os dados de produção para calcular a remoção de carbono.");
        }
        BigDecimal hectares = CarbonUptakeMath.exigirPositivo(hectaresTalhao, "hectaresTalhao");
        BigDecimal produtividade = CarbonUptakeMath.exigirPositivo(produtividadeTonHa, "produtividadeTonHa");
        BigDecimal rendimentoFresco = CarbonUptakeMath.exigirNaoNegativo(entrada.rendimentoFrescoKgHa(), "rendimentoFrescoKgHa");

        FracaoComOrigem fracaoMateriaSeca = fracaoMateriaSeca(entrada);
        FracaoComOrigem fracaoCarbono = fracaoCarbono(entrada.fracaoCarbonoMateriaSeca());

        BigDecimal rendimentoMateriaSeca = rendimentoFresco.multiply(fracaoMateriaSeca.valor());
        BigDecimal carbonoMateriaSeca = rendimentoMateriaSeca.multiply(fracaoCarbono.valor());
        BigDecimal co2CapturadoHa = carbonoMateriaSeca.multiply(new BigDecimal("44"))
                .divide(new BigDecimal("12"), 12, RoundingMode.HALF_UP);
        BigDecimal co2CapturadoTalhao = co2CapturadoHa.multiply(hectares);
        BigDecimal toneladasProduzidas = hectares.multiply(produtividade);
        BigDecimal porTonelada = co2CapturadoTalhao.divide(toneladasProduzidas, CarbonUptakeMath.SCALE, RoundingMode.HALF_UP);

        DetalheCalculoCarbonUptake detalhe = new DetalheCalculoCarbonUptake(
                "captura_plantas",
                CarbonUptakeMath.escala(co2CapturadoHa),
                Map.of(
                        "rendimentoFrescoKgHa", CarbonUptakeMath.escala(rendimentoFresco),
                        "fracaoMateriaSeca", CarbonUptakeMath.escala(fracaoMateriaSeca.valor()),
                        "rendimentoMateriaSecaKgHa", CarbonUptakeMath.escala(rendimentoMateriaSeca),
                        "fracaoCarbonoMateriaSeca", CarbonUptakeMath.escala(fracaoCarbono.valor()),
                        "carbonoMateriaSecaKgHa", CarbonUptakeMath.escala(carbonoMateriaSeca),
                        "fatorConversaoCParaCo2", new BigDecimal("3.666667")
                )
        );

        return new CarbonUptakeResultado(
                VERSAO,
                entrada.culturaFcr(),
                entrada.culturaFcr() == null ? null : entrada.culturaFcr().getNomePlanilha(),
                CarbonUptakeMath.escala(rendimentoFresco),
                CarbonUptakeMath.escala(fracaoMateriaSeca.valor()),
                fracaoMateriaSeca.origem(),
                CarbonUptakeMath.escala(rendimentoMateriaSeca),
                CarbonUptakeMath.escala(fracaoCarbono.valor()),
                fracaoCarbono.origem(),
                CarbonUptakeMath.escala(carbonoMateriaSeca),
                CarbonUptakeMath.escala(co2CapturadoHa),
                CarbonUptakeMath.escala(co2CapturadoTalhao),
                CarbonUptakeMath.escala(porTonelada),
                List.of(detalhe),
                List.of()
        );
    }

    private FracaoComOrigem fracaoMateriaSeca(EntradaCarbonUptakeRequest entrada) {
        BigDecimal manual = entrada.fracaoMateriaSecaManual();
        if (manual != null && manual.compareTo(CarbonUptakeMath.ZERO) != 0) {
            return new FracaoComOrigem(CarbonUptakeMath.exigirFracaoAteUm(manual, "fracaoMateriaSecaManual"), "MANUAL");
        }
        if (entrada.culturaFcr() == null) {
            throw new IllegalArgumentException("Informe a fração de matéria seca ou selecione uma cultura com dados de referência disponíveis para calcular a remoção de carbono.");
        }
        return new FracaoComOrigem(entrada.culturaFcr().getFracaoMateriaSeca(), "FCR_DATA");
    }

    private FracaoComOrigem fracaoCarbono(BigDecimal informada) {
        if (informada == null || informada.compareTo(CarbonUptakeMath.ZERO) == 0) {
            return new FracaoComOrigem(CarbonUptakeMath.FATOR_CARBONO_PADRAO, "PADRAO_WFLDB_2019");
        }
        return new FracaoComOrigem(CarbonUptakeMath.exigirFracaoAteUm(informada, "fracaoCarbonoMateriaSeca"), "MANUAL");
    }

    private record FracaoComOrigem(BigDecimal valor, String origem) {
    }
}
