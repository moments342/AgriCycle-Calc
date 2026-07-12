package com.agricycle.p03.emissoes;

import com.agricycle.p03.emissoes.amonia.EntradaAmoniaRequest;
import com.agricycle.p03.emissoes.biomassaqueimada.EntradaBiomassaQueimadaRequest;
import com.agricycle.p03.emissoes.carbonouptake.EntradaCarbonUptakeRequest;
import com.agricycle.p03.emissoes.co2fossil.EntradaCo2FossilRequest;
import com.agricycle.p03.emissoes.fosforoagua.EntradaFosforoAguaRequest;
import com.agricycle.p03.emissoes.lucbrluc.EntradaLucBrlucRequest;
import com.agricycle.p03.emissoes.metaispesados.EntradaMetaisPesadosRequest;
import com.agricycle.p03.emissoes.n2oar.EntradaN2OArRequest;
import com.agricycle.p03.emissoes.nitrateleaching.EntradaNitrateLeachingRequest;
import com.agricycle.p03.emissoes.no2.EntradaNo2Request;
import com.agricycle.p03.emissoes.operacoesagricolas.EntradaOperacoesAgricolasRequest;
import com.agricycle.p03.emissoes.pesticidaspestlci.EntradaPesticidasPestLciRequest;
import com.agricycle.p03.emissoes.residuossolidos.EntradaResiduosSolidosRequest;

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
        EntradaCo2FossilRequest entradaCo2Fossil,
        EntradaBiomassaQueimadaRequest entradaBiomassaQueimada,
        EntradaFosforoAguaRequest entradaFosforoAgua,
        EntradaLucBrlucRequest entradaLucBrluc,
        EntradaMetaisPesadosRequest entradaMetaisPesados,
        EntradaN2OArRequest entradaN2OAr,
        EntradaNitrateLeachingRequest entradaNitrateLeaching,
        EntradaNo2Request entradaNo2,
        EntradaOperacoesAgricolasRequest entradaOperacoesAgricolas,
        EntradaPesticidasPestLciRequest entradaPesticidasPestLci,
        EntradaResiduosSolidosRequest entradaResiduosSolidos,
        ResultadoEmissaoResponse resultado
) {
}
