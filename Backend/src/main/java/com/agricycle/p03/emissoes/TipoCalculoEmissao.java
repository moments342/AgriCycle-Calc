package com.agricycle.p03.emissoes;

import java.util.EnumSet;

public enum TipoCalculoEmissao {
    AMONIA_BR(true),
    CARBON_UPTAKE(true),
    CO2_FOSSIL(true),
    BIOMASSA_QUEIMADA(true),
    FOSFORO_AGUA(true),
    LUC_BRLUC(true),
    METAIS_PESADOS(true),
    N2O_AR(true),
    NITRATE_LEACHING(true),
    NO2(true),
    OPERACOES_AGRICOLAS(true),
    PESTICIDAS_PESTLCI(true),
    RESIDUOS_SOLIDOS(false);

    private final boolean calculavel;

    TipoCalculoEmissao(boolean calculavel) {
        this.calculavel = calculavel;
    }

    public boolean calculavel() {
        return calculavel;
    }

    public boolean ativo() {
        return this != OPERACOES_AGRICOLAS && this != RESIDUOS_SOLIDOS;
    }

    public static EnumSet<TipoCalculoEmissao> tiposCalculaveis() {
        EnumSet<TipoCalculoEmissao> tipos = EnumSet.allOf(TipoCalculoEmissao.class);
        tipos.removeIf(tipo -> !tipo.calculavel());
        return tipos;
    }
}
