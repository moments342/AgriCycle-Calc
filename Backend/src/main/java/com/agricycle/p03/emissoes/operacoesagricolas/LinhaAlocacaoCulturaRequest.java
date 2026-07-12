package com.agricycle.p03.emissoes.operacoesagricolas;

import java.math.BigDecimal;

public record LinhaAlocacaoCulturaRequest(
        String nomeCultura,
        BigDecimal fracaoArea,
        BigDecimal diasInformados,
        BigDecimal diasPadrao,
        TratamentoCargaAlocacao tratamento
) {
}
