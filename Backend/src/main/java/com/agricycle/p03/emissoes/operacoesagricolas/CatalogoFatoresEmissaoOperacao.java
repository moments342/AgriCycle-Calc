package com.agricycle.p03.emissoes.operacoesagricolas;

import java.math.BigDecimal;
import java.util.List;

public final class CatalogoFatoresEmissaoOperacao {

    private static final List<FatorEmissaoOperacao> FATORES = List.of(
            diesel(PoluenteOperacaoAgricola.CARBON_DIOXIDE_FOSSIL, "3120"),
            biodiesel(PoluenteOperacaoAgricola.CARBON_DIOXIDE_BIOGENIC, "2762.5"),
            diesel(PoluenteOperacaoAgricola.METHANE_FOSSIL, "0.129"),
            biodiesel(PoluenteOperacaoAgricola.METHANE_BIOGENIC, "0.376812"),
            diesel(PoluenteOperacaoAgricola.DINITROGEN_MONOXIDE, "0.12"),
            biodiesel(PoluenteOperacaoAgricola.DINITROGEN_MONOXIDE, "0.02260872"),
            diesel(PoluenteOperacaoAgricola.AMMONIA, "0.02"),
            diesel(PoluenteOperacaoAgricola.SULFUR_DIOXIDE, "1.01"),
            diesel(PoluenteOperacaoAgricola.BENZENE, "0.0073"),
            diesel(PoluenteOperacaoAgricola.CADMIUM, "0.00001"),
            diesel(PoluenteOperacaoAgricola.CHROMIUM, "0.00005"),
            diesel(PoluenteOperacaoAgricola.COPPER, "0.0017"),
            diesel(PoluenteOperacaoAgricola.NICKEL, "0.00007"),
            diesel(PoluenteOperacaoAgricola.SELENIUM, "0.00001"),
            diesel(PoluenteOperacaoAgricola.ZINC, "0.001"),
            diesel(PoluenteOperacaoAgricola.BENZO_A_PYRENE, "0.00003"),
            diesel(PoluenteOperacaoAgricola.POLYCYCLIC_AROMATIC_HYDROCARBONS, "0.00329"),
            diesel(PoluenteOperacaoAgricola.HYDROCARBONS_UNSPECIFIED, "3"),
            diesel(PoluenteOperacaoAgricola.CARBON_MONOXIDE_FOSSIL, "5.34"),
            diesel(PoluenteOperacaoAgricola.NITROGEN_OXIDES, "45"),
            diesel(PoluenteOperacaoAgricola.PARTICULATES_LT_2_5_UM, "0.0559")
    );

    private CatalogoFatoresEmissaoOperacao() {
    }

    public static List<FatorEmissaoOperacao> todos() {
        return FATORES;
    }

    private static FatorEmissaoOperacao diesel(PoluenteOperacaoAgricola poluente, String valor) {
        return fator(poluente, TipoCombustivelOperacao.DIESEL, valor);
    }

    private static FatorEmissaoOperacao biodiesel(PoluenteOperacaoAgricola poluente, String valor) {
        return fator(poluente, TipoCombustivelOperacao.BIODIESEL, valor);
    }

    private static FatorEmissaoOperacao fator(
            PoluenteOperacaoAgricola poluente,
            TipoCombustivelOperacao tipoCombustivel,
            String valor
    ) {
        return new FatorEmissaoOperacao(poluente, tipoCombustivel, new BigDecimal(valor));
    }
}
