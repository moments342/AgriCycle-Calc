package com.agricycle.p03.emissoes.pesticidaspestlci;

import java.math.BigDecimal;

public record PesticidaPestLciAplicacaoRequest(
        String produto,
        String substancia,
        TipoCatalogoPesticidaPestLci tipoCatalogo,
        BigDecimal quantidadeAplicada,
        String unidadeQuantidade,
        String fonteValoresPestLci,
        PestLciDistribuicaoInicialRequest distribuicaoInicial,
        PestLciEmissoesSecundariasRequest emissoesSecundarias
) {
}
