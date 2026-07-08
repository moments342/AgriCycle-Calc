package com.agricycle.p03.emissoes.metaispesados;

import java.util.Map;

public record DetalheCalculoMetaisPesados(
        String nome,
        MetaisPesadosValores resultadoKgHaAno,
        Map<String, Object> parametros
) {
}
