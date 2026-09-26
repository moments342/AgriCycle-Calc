package com.agricycle.p03.alocacao;

import java.math.BigDecimal;
import java.util.List;

public record ResultadoAlocacaoCulturas(
        BigDecimal anosTotais,
        List<ResultadoAlocacaoCultura> culturas
) {
    public ResultadoAlocacaoCultura exigir(String nomeCultura) {
        if (nomeCultura == null || nomeCultura.isBlank()) {
            throw new IllegalArgumentException("Selecione a cultura que receberá a alocação do consumo.");
        }
        return culturas.stream()
                .filter(cultura -> cultura.nomeCultura().equalsIgnoreCase(nomeCultura.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Confira a cultura selecionada para receber a alocação: " + nomeCultura));
    }
}
