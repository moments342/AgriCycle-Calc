package com.agricycle.p03.emissoes.n2oar;

import java.math.BigDecimal;

public enum TipoSoloOrganicoN2OAr {
    SELECT("Sem solo organico selecionado", "0"),
    GRASSLAND("Grassland", "5"),
    PEATLANDS_MANAGED_FOR_EXTRACTION("Peatlands Managed for Extraction", "3.6");

    private final String descricao;
    private final BigDecimal fatorEmissaoKgN2ONHaAno;

    TipoSoloOrganicoN2OAr(String descricao, String fatorEmissaoKgN2ONHaAno) {
        this.descricao = descricao;
        this.fatorEmissaoKgN2ONHaAno = new BigDecimal(fatorEmissaoKgN2ONHaAno);
    }

    public String descricao() {
        return descricao;
    }

    public BigDecimal fatorEmissaoKgN2ONHaAno() {
        return fatorEmissaoKgN2ONHaAno;
    }
}
