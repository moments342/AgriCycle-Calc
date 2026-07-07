package com.agricycle.p03.emissoes.amonia;

import java.math.BigDecimal;
import java.util.List;

record ResultadoParcialAmonia(
        BigDecimal emissaoKgNh3Ha,
        List<DetalheCalculoAmonia> detalhes,
        List<String> alertas
) {
}
