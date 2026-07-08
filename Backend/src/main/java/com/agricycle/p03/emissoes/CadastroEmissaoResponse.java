package com.agricycle.p03.emissoes;

import com.agricycle.p03.emissoes.amonia.EntradaAmoniaRequest;
import com.agricycle.p03.emissoes.carbonouptake.EntradaCarbonUptakeRequest;

import java.time.LocalDate;

public record CadastroEmissaoResponse(
        String id,
        String fazendaId,
        String fazendaNome,
        String talhaoId,
        String talhaoNome,
        LocalDate dataReferencia,
        String tipoCalculo,
        String estado,
        String status,
        EntradaAmoniaRequest entradaAmonia,
        EntradaCarbonUptakeRequest entradaCarbonUptake,
        ResultadoEmissaoResponse resultado
) {
}
