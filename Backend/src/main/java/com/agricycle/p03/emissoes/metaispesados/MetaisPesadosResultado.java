package com.agricycle.p03.emissoes.metaispesados;

import java.math.BigDecimal;
import java.util.List;

public record MetaisPesadosResultado(
        String versaoMotor,
        BigDecimal soloErodidoKgHaAno,
        String origemSoloErodido,
        BigDecimal fatorAcumulacao,
        String origemFatorAcumulacao,
        BigDecimal fatorErosaoAteAgua,
        String origemFatorErosaoAteAgua,
        BigDecimal fatorPraticaConservacionista,
        BigDecimal rErosividade,
        BigDecimal kErodibilidade,
        BigDecimal lsDeclividade,
        BigDecimal c1FatorCultura,
        BigDecimal c2FatorPreparoSolo,
        MetaisPesadosValores teorSoloMgKg,
        MetaisPesadosValores erosaoAguaSuperficialMgHaAno,
        MetaisPesadosValores erosaoAguaSuperficialKgHaAno,
        MetaisPesadosValores erosaoAguaSuperficialKgTalhaoAno,
        MetaisPesadosValores erosaoAguaSuperficialPorToneladaKg,
        MetaisPesadosValores entradaMineralMgHaAno,
        MetaisPesadosValores entradaManureMgHaAno,
        BigDecimal rendimentoMateriaSecaKgHaAno,
        MetaisPesadosValores teorCropMgKgMateriaSeca,
        String origemTeorCrop,
        MetaisPesadosValores retiradaColheitaMgHaAno,
        MetaisPesadosValores soloAgricolaMgHaAno,
        MetaisPesadosValores soloAgricolaKgHaAno,
        MetaisPesadosValores soloAgricolaKgTalhaoAno,
        MetaisPesadosValores soloAgricolaPorToneladaKg,
        List<DetalheCalculoMetaisPesados> detalhes,
        List<String> alertas
) {
}
