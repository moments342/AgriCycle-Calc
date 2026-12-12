package com.agricycle.p03.emissoes;

import com.agricycle.p03.alocacao.CalculadoraAlocacaoCulturas;
import com.agricycle.p03.emissoes.operacoesagricolas.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static com.agricycle.p03.emissoes.IcvCalc.*;
import static com.agricycle.p03.emissoes.operacoesagricolas.PoluenteOperacaoAgricola.*;
import static org.assertj.core.api.Assertions.assertThat;

class IcvCalcOperacoesTest {
    private final MotorOperacoesAgricolas motor = new MotorOperacoesAgricolas(new CalculadoraAlocacaoCulturas());
    private static final String ABA = "Vehicle_Fuel_emissions!";
    private static final String TOL = "0.000000000001";

    @Test
    void resumoComparaMassasEEmissoesPorHaEPorKg() {
        String id = "bx-resumo";
        var entrada = new EntradaOperacoesAgricolasRequest(entrada(id, " Input Data!G926"),
                entrada(id, " Input Data!D926"), List.of(), null);
        var r = motor.calcular(entrada, entrada(id, " Input Data!G14").movePointLeft(3));
        conferirMassas(id, r, "85.6");
        conferir(id, ABA + "B3", r.dieselKgPorKgProduto(), TOL);
        conferir(id, ABA + "B5", r.biodieselKgPorKgProduto(), TOL);

        // Ordem das linhas do arquivo de referência. C13/H13 somam as duas fontes de N2O.
        var poluentes = List.of(CARBON_DIOXIDE_FOSSIL, CARBON_DIOXIDE_BIOGENIC, METHANE_FOSSIL,
                METHANE_BIOGENIC, DINITROGEN_MONOXIDE, AMMONIA, SULFUR_DIOXIDE, BENZENE, CADMIUM,
                CHROMIUM, COPPER, NICKEL, SELENIUM, ZINC, BENZO_A_PYRENE, POLYCYCLIC_AROMATIC_HYDROCARBONS,
                HYDROCARBONS_UNSPECIFIED, CARBON_MONOXIDE_FOSSIL, NITROGEN_OXIDES, PARTICULATES_LT_2_5_UM);
        for (int i = 0; i < poluentes.size(); i++) {
            var poluente = poluentes.get(i);
            var parcelas = r.emissoes().stream().filter(e -> e.poluente() == poluente).toList();
            assertThat(parcelas).as(poluente.name()).isNotEmpty();
            conferir(id, ABA + "C" + (9 + i), parcelas.stream().map(EmissaoOperacaoAgricola::emissaoKgHa)
                    .reduce(BigDecimal.ZERO, BigDecimal::add), TOL);
            conferir(id, ABA + "H" + (9 + i), parcelas.stream().map(EmissaoOperacaoAgricola::emissaoKgPorKgProduto)
                    .reduce(BigDecimal.ZERO, BigDecimal::add), TOL);
        }
    }

    @Test
    void tier2ConverteLitrosPorHoraComRendimentoEmHectaresPorHora() {
        String id = "bx-detalhado";
        var plantio = new OperacaoAgricolaRequest("Plantio", TierOperacaoAgricola.TIER_2,
                entrada(id, "Primary Data!Y9"), UnidadeConsumoCombustivel.L_H,
                entrada(id, "Primary Data!AA9"), UnidadeRendimentoOperacional.HA_H,
                entrada(id, "Primary Data!AC9"), BigDecimal.ONE, null, null, "Trator");
        var r = motor.calcular(new EntradaOperacoesAgricolasRequest(null, null, List.of(plantio), null),
                entrada(id, " Input Data!G14").movePointLeft(3));
        conferirMassas(id, r, "8.545");
        conferir(id, "Data processing!AF6", r.dieselKgHa(), TOL);
        conferir(id, "Data processing!AG6", r.biodieselKgHa(), TOL);
        for (var poluente : List.of(CARBON_DIOXIDE_FOSSIL, CARBON_DIOXIDE_BIOGENIC)) {
            var kgHa = r.emissoes().stream().filter(e -> e.poluente() == poluente)
                    .map(EmissaoOperacaoAgricola::emissaoKgHa).reduce(BigDecimal.ZERO, BigDecimal::add);
            conferir(id, ABA + (poluente == CARBON_DIOXIDE_FOSSIL ? "C9" : "C10"), kgHa, TOL);
        }
    }

    private void conferirMassas(String id, OperacoesAgricolasResultado r, String massaBx) {
        conferir(id, ABA + "B2", r.dieselKgHa(), TOL);
        conferir(id, ABA + "B4", r.biodieselKgHa(), TOL);
        // ADR 0027. D787 transporta volume. O AgriCycle mantém as massas dos componentes.
        assertThat(r.dieselKgHa().add(r.biodieselKgHa())).isEqualByComparingTo(massaBx);
        var litros = r.dieselKgHa().divide(new BigDecimal("0.85")).add(r.biodieselKgHa().divide(new BigDecimal("0.88")));
        conferir(id, "BR - LCI!D787", litros, TOL);
    }
}
