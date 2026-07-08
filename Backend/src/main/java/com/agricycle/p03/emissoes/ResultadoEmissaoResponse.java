package com.agricycle.p03.emissoes;

import com.agricycle.p03.emissoes.amonia.AmoniaComponentes;
import com.agricycle.p03.emissoes.amonia.DetalheCalculoAmonia;
import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaResultado;
import com.agricycle.p03.emissoes.biomassaqueimada.DetalheCalculoBiomassaQueimada;
import com.agricycle.p03.emissoes.carbonouptake.CarbonUptakeResultado;
import com.agricycle.p03.emissoes.carbonouptake.DetalheCalculoCarbonUptake;
import com.agricycle.p03.emissoes.co2fossil.Co2FossilResultado;
import com.agricycle.p03.emissoes.co2fossil.DetalheCalculoCo2Fossil;

import java.math.BigDecimal;
import java.util.List;

public record ResultadoEmissaoResponse(
        String id,
        String tipoCalculo,
        String versaoMotor,
        AmoniaComponentes componentes,
        BigDecimal totalKgNh3Ha,
        BigDecimal totalKgNh3Talhao,
        BigDecimal porToneladaKgNh3,
        CarbonUptakeResultado carbonUptake,
        BigDecimal co2CapturadoKgHa,
        BigDecimal co2CapturadoKgTalhao,
        BigDecimal porToneladaKgCo2,
        Co2FossilResultado co2Fossil,
        BigDecimal co2FossilKg,
        BigDecimal co2FossilKgHa,
        BigDecimal co2FossilPorToneladaKg,
        BiomassaQueimadaResultado biomassaQueimada,
        BigDecimal biomassaQueimadaCo2BiogenicoKg,
        BigDecimal biomassaQueimadaCoKg,
        BigDecimal biomassaQueimadaCh4Kg,
        BigDecimal biomassaQueimadaN2oKg,
        BigDecimal biomassaQueimadaNoxKg,
        String statusCalculo,
        List<DetalheCalculoAmonia> detalhes,
        List<DetalheCalculoCarbonUptake> detalhesCarbonUptake,
        List<DetalheCalculoCo2Fossil> detalhesCo2Fossil,
        List<DetalheCalculoBiomassaQueimada> detalhesBiomassaQueimada,
        List<String> alertas
) {
}
