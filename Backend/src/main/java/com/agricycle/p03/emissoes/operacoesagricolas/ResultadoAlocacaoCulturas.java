package com.agricycle.p03.emissoes.operacoesagricolas;

import java.math.BigDecimal;
import java.util.List;

public record ResultadoAlocacaoCulturas(
        BigDecimal anosTotais,
        List<ResultadoAlocacaoCultura> culturas
) {
    public ResultadoAlocacaoCultura exigir(String nomeCultura) {
        if (nomeCultura == null || nomeCultura.isBlank()) {
            throw new IllegalArgumentException("alvoAlocacao deve ser informado quando ha sistema de alocacao.");
        }
        return culturas.stream()
                .filter(cultura -> cultura.nomeCultura().equalsIgnoreCase(nomeCultura.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Cultura de alocacao nao encontrada: " + nomeCultura));
    }
}
