package com.agricycle.p03.emissoes.operacoesagricolas;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SistemaAlocacaoCulturasRequest(
        BigDecimal anosSistema,
        LocalDate dataPlantioPrimeiraCultura,
        LocalDate dataColheitaUltimaCultura,
        List<LinhaAlocacaoCulturaRequest> culturas
) {
}
