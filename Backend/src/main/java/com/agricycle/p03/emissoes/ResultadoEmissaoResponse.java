package com.agricycle.p03.emissoes;

import com.agricycle.p03.emissoes.amonia.AmoniaComponentes;
import com.agricycle.p03.emissoes.amonia.DetalheCalculoAmonia;
import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaResultado;
import com.agricycle.p03.emissoes.biomassaqueimada.DetalheCalculoBiomassaQueimada;
import com.agricycle.p03.emissoes.carbonouptake.CarbonUptakeResultado;
import com.agricycle.p03.emissoes.carbonouptake.DetalheCalculoCarbonUptake;
import com.agricycle.p03.emissoes.co2fossil.Co2FossilResultado;
import com.agricycle.p03.emissoes.co2fossil.DetalheCalculoCo2Fossil;
import com.agricycle.p03.emissoes.fosforoagua.DetalheCalculoFosforoAgua;
import com.agricycle.p03.emissoes.fosforoagua.FosforoAguaResultado;
import com.agricycle.p03.emissoes.lucbrluc.DetalheCalculoLucBrluc;
import com.agricycle.p03.emissoes.lucbrluc.LucBrlucResultado;
import com.agricycle.p03.emissoes.metaispesados.DetalheCalculoMetaisPesados;
import com.agricycle.p03.emissoes.metaispesados.MetaisPesadosResultado;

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
        FosforoAguaResultado fosforoAgua,
        BigDecimal fosforoAguaKgPHaAno,
        BigDecimal fosforoAguaKgPTalhaoAno,
        BigDecimal fosforoAguaPorToneladaKgP,
        LucBrlucResultado lucBrluc,
        BigDecimal lucBrlucCo2KgHaAno,
        BigDecimal lucBrlucCo2KgTalhaoAno,
        BigDecimal lucBrlucCo2PorToneladaKg,
        MetaisPesadosResultado metaisPesados,
        String statusCalculo,
        List<DetalheCalculoAmonia> detalhes,
        List<DetalheCalculoCarbonUptake> detalhesCarbonUptake,
        List<DetalheCalculoCo2Fossil> detalhesCo2Fossil,
        List<DetalheCalculoBiomassaQueimada> detalhesBiomassaQueimada,
        List<DetalheCalculoFosforoAgua> detalhesFosforoAgua,
        List<DetalheCalculoLucBrluc> detalhesLucBrluc,
        List<DetalheCalculoMetaisPesados> detalhesMetaisPesados,
        List<String> alertas
) {
    public ResultadoEmissaoResponse(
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
            FosforoAguaResultado fosforoAgua,
            BigDecimal fosforoAguaKgPHaAno,
            BigDecimal fosforoAguaKgPTalhaoAno,
            BigDecimal fosforoAguaPorToneladaKgP,
            LucBrlucResultado lucBrluc,
            BigDecimal lucBrlucCo2KgHaAno,
            BigDecimal lucBrlucCo2KgTalhaoAno,
            BigDecimal lucBrlucCo2PorToneladaKg,
            String statusCalculo,
            List<DetalheCalculoAmonia> detalhes,
            List<DetalheCalculoCarbonUptake> detalhesCarbonUptake,
            List<DetalheCalculoCo2Fossil> detalhesCo2Fossil,
            List<DetalheCalculoBiomassaQueimada> detalhesBiomassaQueimada,
            List<DetalheCalculoFosforoAgua> detalhesFosforoAgua,
            List<DetalheCalculoLucBrluc> detalhesLucBrluc,
            List<String> alertas
    ) {
        this(
                id,
                tipoCalculo,
                versaoMotor,
                componentes,
                totalKgNh3Ha,
                totalKgNh3Talhao,
                porToneladaKgNh3,
                carbonUptake,
                co2CapturadoKgHa,
                co2CapturadoKgTalhao,
                porToneladaKgCo2,
                co2Fossil,
                co2FossilKg,
                co2FossilKgHa,
                co2FossilPorToneladaKg,
                biomassaQueimada,
                biomassaQueimadaCo2BiogenicoKg,
                biomassaQueimadaCoKg,
                biomassaQueimadaCh4Kg,
                biomassaQueimadaN2oKg,
                biomassaQueimadaNoxKg,
                fosforoAgua,
                fosforoAguaKgPHaAno,
                fosforoAguaKgPTalhaoAno,
                fosforoAguaPorToneladaKgP,
                lucBrluc,
                lucBrlucCo2KgHaAno,
                lucBrlucCo2KgTalhaoAno,
                lucBrlucCo2PorToneladaKg,
                null,
                statusCalculo,
                detalhes,
                detalhesCarbonUptake,
                detalhesCo2Fossil,
                detalhesBiomassaQueimada,
                detalhesFosforoAgua,
                detalhesLucBrluc,
                List.of(),
                alertas
        );
    }

    public static ResultadoEmissaoResponse paraMetaisPesados(
            String id,
            String tipoCalculo,
            MetaisPesadosResultado dados,
            String statusCalculo
    ) {
        return new ResultadoEmissaoResponse(
                id,
                tipoCalculo,
                dados.versaoMotor(),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                dados,
                statusCalculo,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                dados.detalhes(),
                dados.alertas()
        );
    }
}
