package com.agricycle.p03.emissoes;

import com.agricycle.p03.emissoes.amonia.EntradaAmoniaRequest;

import java.time.LocalDate;

public record CadastroEmissaoResponse(
        String id,
        String fazendaId,
        String fazendaNome,
        String talhaoId,
        String talhaoNome,
        LocalDate dataReferencia,
        String estado,
        String status,
        EntradaAmoniaRequest entradaAmonia,
        ResultadoEmissaoResponse resultado
) {
}
