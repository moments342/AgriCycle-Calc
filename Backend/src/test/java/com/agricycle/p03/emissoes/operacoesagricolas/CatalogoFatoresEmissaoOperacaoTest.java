package com.agricycle.p03.emissoes.operacoesagricolas;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogoFatoresEmissaoOperacaoTest {

    @Test
    void preservaTodosOsFatoresLiteraisDaListaDeEquipamentos() {
        assertThat(CatalogoFatoresEmissaoOperacao.todos())
                .containsExactly(
                        fator(PoluenteOperacaoAgricola.CARBON_DIOXIDE_FOSSIL, TipoCombustivelOperacao.DIESEL, "3120"),
                        fator(PoluenteOperacaoAgricola.CARBON_DIOXIDE_BIOGENIC, TipoCombustivelOperacao.BIODIESEL, "2762.5"),
                        fator(PoluenteOperacaoAgricola.METHANE_FOSSIL, TipoCombustivelOperacao.DIESEL, "0.129"),
                        fator(PoluenteOperacaoAgricola.METHANE_BIOGENIC, TipoCombustivelOperacao.BIODIESEL, "0.376812"),
                        fator(PoluenteOperacaoAgricola.DINITROGEN_MONOXIDE, TipoCombustivelOperacao.DIESEL, "0.12"),
                        fator(PoluenteOperacaoAgricola.DINITROGEN_MONOXIDE, TipoCombustivelOperacao.BIODIESEL, "0.02260872"),
                        fator(PoluenteOperacaoAgricola.AMMONIA, TipoCombustivelOperacao.DIESEL, "0.02"),
                        fator(PoluenteOperacaoAgricola.SULFUR_DIOXIDE, TipoCombustivelOperacao.DIESEL, "1.01"),
                        fator(PoluenteOperacaoAgricola.BENZENE, TipoCombustivelOperacao.DIESEL, "0.0073"),
                        fator(PoluenteOperacaoAgricola.CADMIUM, TipoCombustivelOperacao.DIESEL, "0.00001"),
                        fator(PoluenteOperacaoAgricola.CHROMIUM, TipoCombustivelOperacao.DIESEL, "0.00005"),
                        fator(PoluenteOperacaoAgricola.COPPER, TipoCombustivelOperacao.DIESEL, "0.0017"),
                        fator(PoluenteOperacaoAgricola.NICKEL, TipoCombustivelOperacao.DIESEL, "0.00007"),
                        fator(PoluenteOperacaoAgricola.SELENIUM, TipoCombustivelOperacao.DIESEL, "0.00001"),
                        fator(PoluenteOperacaoAgricola.ZINC, TipoCombustivelOperacao.DIESEL, "0.001"),
                        fator(PoluenteOperacaoAgricola.BENZO_A_PYRENE, TipoCombustivelOperacao.DIESEL, "0.00003"),
                        fator(PoluenteOperacaoAgricola.POLYCYCLIC_AROMATIC_HYDROCARBONS, TipoCombustivelOperacao.DIESEL, "0.00329"),
                        fator(PoluenteOperacaoAgricola.HYDROCARBONS_UNSPECIFIED, TipoCombustivelOperacao.DIESEL, "3"),
                        fator(PoluenteOperacaoAgricola.CARBON_MONOXIDE_FOSSIL, TipoCombustivelOperacao.DIESEL, "5.34"),
                        fator(PoluenteOperacaoAgricola.NITROGEN_OXIDES, TipoCombustivelOperacao.DIESEL, "45"),
                        fator(PoluenteOperacaoAgricola.PARTICULATES_LT_2_5_UM, TipoCombustivelOperacao.DIESEL, "0.0559")
                );
    }

    private FatorEmissaoOperacao fator(
            PoluenteOperacaoAgricola poluente,
            TipoCombustivelOperacao combustivel,
            String valor
    ) {
        return new FatorEmissaoOperacao(poluente, combustivel, new BigDecimal(valor));
    }
}
