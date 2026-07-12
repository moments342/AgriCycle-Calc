package com.agricycle.p03.emissoes;

import com.agricycle.p03.emissoes.amonia.AmoniaComponentes;
import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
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
import com.agricycle.p03.emissoes.n2oar.DetalheCalculoN2OAr;
import com.agricycle.p03.emissoes.n2oar.N2OArResultado;
import com.agricycle.p03.emissoes.nitrateleaching.DetalheCalculoNitrateLeaching;
import com.agricycle.p03.emissoes.nitrateleaching.NitrateLeachingResultado;
import com.agricycle.p03.emissoes.no2.DetalheCalculoNo2;
import com.agricycle.p03.emissoes.no2.No2Resultado;
import com.agricycle.p03.emissoes.operacoesagricolas.DetalheCalculoOperacoesAgricolas;
import com.agricycle.p03.emissoes.operacoesagricolas.OperacoesAgricolasResultado;
import com.agricycle.p03.emissoes.pesticidaspestlci.DetalheCalculoPesticidasPestLci;
import com.agricycle.p03.emissoes.pesticidaspestlci.PesticidasPestLciResultado;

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
        N2OArResultado n2oAr,
        NitrateLeachingResultado nitrateLeaching,
        No2Resultado no2,
        OperacoesAgricolasResultado operacoesAgricolas,
        PesticidasPestLciResultado pesticidasPestLci,
        String statusCalculo,
        List<DetalheCalculoAmonia> detalhes,
        List<DetalheCalculoCarbonUptake> detalhesCarbonUptake,
        List<DetalheCalculoCo2Fossil> detalhesCo2Fossil,
        List<DetalheCalculoBiomassaQueimada> detalhesBiomassaQueimada,
        List<DetalheCalculoFosforoAgua> detalhesFosforoAgua,
        List<DetalheCalculoLucBrluc> detalhesLucBrluc,
        List<DetalheCalculoMetaisPesados> detalhesMetaisPesados,
        List<DetalheCalculoN2OAr> detalhesN2OAr,
        List<DetalheCalculoNitrateLeaching> detalhesNitrateLeaching,
        List<DetalheCalculoNo2> detalhesNo2,
        List<DetalheCalculoOperacoesAgricolas> detalhesOperacoesAgricolas,
        List<DetalheCalculoPesticidasPestLci> detalhesPesticidasPestLci,
        List<String> alertas
) {
    public static ResultadoEmissaoResponse paraAmonia(
            String id,
            String tipoCalculo,
            AmoniaResultado dados,
            String statusCalculo
    ) {
        Builder response = base(id, tipoCalculo, dados.versaoMotor(), statusCalculo, dados.alertas());
        response.componentes = dados.componentes();
        response.totalKgNh3Ha = dados.totalKgNh3Ha();
        response.totalKgNh3Talhao = dados.totalKgNh3Talhao();
        response.porToneladaKgNh3 = dados.porToneladaKgNh3();
        response.detalhes = dados.detalhes();
        return response.build();
    }

    public static ResultadoEmissaoResponse paraCarbonUptake(
            String id,
            String tipoCalculo,
            CarbonUptakeResultado dados,
            String statusCalculo
    ) {
        Builder response = base(id, tipoCalculo, dados.versaoMotor(), statusCalculo, dados.alertas());
        response.carbonUptake = dados;
        response.co2CapturadoKgHa = dados.co2CapturadoKgHa();
        response.co2CapturadoKgTalhao = dados.co2CapturadoKgTalhao();
        response.porToneladaKgCo2 = dados.porToneladaKgCo2();
        response.detalhesCarbonUptake = dados.detalhes();
        return response.build();
    }

    public static ResultadoEmissaoResponse paraCo2Fossil(
            String id,
            String tipoCalculo,
            Co2FossilResultado dados,
            String statusCalculo
    ) {
        Builder response = base(id, tipoCalculo, dados.versaoMotor(), statusCalculo, dados.alertas());
        response.co2Fossil = dados;
        response.co2FossilKg = dados.co2FossilKg();
        response.co2FossilKgHa = dados.co2FossilKgHa();
        response.co2FossilPorToneladaKg = dados.porToneladaKgCo2();
        response.detalhesCo2Fossil = dados.detalhes();
        return response.build();
    }

    public static ResultadoEmissaoResponse paraBiomassaQueimada(
            String id,
            String tipoCalculo,
            BiomassaQueimadaResultado dados,
            String statusCalculo
    ) {
        Builder response = base(id, tipoCalculo, dados.versaoMotor(), statusCalculo, dados.alertas());
        response.biomassaQueimada = dados;
        response.biomassaQueimadaCo2BiogenicoKg = dados.emissoes().co2BiogenicoKg();
        response.biomassaQueimadaCoKg = dados.emissoes().coKg();
        response.biomassaQueimadaCh4Kg = dados.emissoes().ch4Kg();
        response.biomassaQueimadaN2oKg = dados.emissoes().n2oKg();
        response.biomassaQueimadaNoxKg = dados.emissoes().noxKg();
        response.detalhesBiomassaQueimada = dados.detalhes();
        return response.build();
    }

    public static ResultadoEmissaoResponse paraFosforoAgua(
            String id,
            String tipoCalculo,
            FosforoAguaResultado dados,
            String statusCalculo
    ) {
        Builder response = base(id, tipoCalculo, dados.versaoMotor(), statusCalculo, dados.alertas());
        response.fosforoAgua = dados;
        response.fosforoAguaKgPHaAno = dados.fosforoAguaKgPHaAno();
        response.fosforoAguaKgPTalhaoAno = dados.fosforoAguaKgPTalhaoAno();
        response.fosforoAguaPorToneladaKgP = dados.porToneladaKgP();
        response.detalhesFosforoAgua = dados.detalhes();
        return response.build();
    }

    public static ResultadoEmissaoResponse paraLucBrluc(
            String id,
            String tipoCalculo,
            LucBrlucResultado dados,
            String statusCalculo
    ) {
        Builder response = base(id, tipoCalculo, dados.versaoMotor(), statusCalculo, dados.alertas());
        response.lucBrluc = dados;
        response.lucBrlucCo2KgHaAno = dados.co2LucKgHaAno();
        response.lucBrlucCo2KgTalhaoAno = dados.co2LucKgTalhaoAno();
        response.lucBrlucCo2PorToneladaKg = dados.porToneladaKgCo2();
        response.detalhesLucBrluc = dados.detalhes();
        return response.build();
    }

    public static ResultadoEmissaoResponse paraMetaisPesados(
            String id,
            String tipoCalculo,
            MetaisPesadosResultado dados,
            String statusCalculo
    ) {
        Builder response = base(id, tipoCalculo, dados.versaoMotor(), statusCalculo, dados.alertas());
        response.metaisPesados = dados;
        response.detalhesMetaisPesados = dados.detalhes();
        return response.build();
    }

    public static ResultadoEmissaoResponse paraN2OAr(
            String id,
            String tipoCalculo,
            N2OArResultado dados,
            String statusCalculo
    ) {
        Builder response = base(id, tipoCalculo, dados.versaoMotor(), statusCalculo, dados.alertas());
        response.n2oAr = dados;
        response.detalhesN2OAr = dados.detalhes();
        return response.build();
    }

    public static ResultadoEmissaoResponse paraNitrateLeaching(
            String id,
            String tipoCalculo,
            NitrateLeachingResultado dados,
            String statusCalculo
    ) {
        Builder response = base(id, tipoCalculo, dados.versaoMotor(), statusCalculo, dados.alertas());
        response.nitrateLeaching = dados;
        response.detalhesNitrateLeaching = dados.detalhes();
        return response.build();
    }

    public static ResultadoEmissaoResponse paraNo2(
            String id,
            String tipoCalculo,
            No2Resultado dados,
            String statusCalculo
    ) {
        Builder response = base(id, tipoCalculo, dados.versaoMotor(), statusCalculo, dados.alertas());
        response.no2 = dados;
        response.detalhesNo2 = dados.detalhes();
        return response.build();
    }

    public static ResultadoEmissaoResponse paraPesticidasPestLci(
            String id,
            String tipoCalculo,
            PesticidasPestLciResultado dados,
            String statusCalculo
    ) {
        Builder response = base(id, tipoCalculo, dados.versaoMotor(), statusCalculo, dados.alertas());
        response.pesticidasPestLci = dados;
        response.detalhesPesticidasPestLci = dados.detalhes();
        return response.build();
    }

    public static ResultadoEmissaoResponse paraOperacoesAgricolas(
            String id,
            String tipoCalculo,
            OperacoesAgricolasResultado dados,
            String statusCalculo
    ) {
        Builder response = base(id, tipoCalculo, dados.versaoMotor(), statusCalculo, dados.alertas());
        response.operacoesAgricolas = dados;
        response.detalhesOperacoesAgricolas = dados.detalhes();
        return response.build();
    }

    private static Builder base(
            String id,
            String tipoCalculo,
            String versaoMotor,
            String statusCalculo,
            List<String> alertas
    ) {
        return new Builder(id, tipoCalculo, versaoMotor, statusCalculo, alertas);
    }

    private static final class Builder {
        private final String id;
        private final String tipoCalculo;
        private final String versaoMotor;
        private final String statusCalculo;
        private final List<String> alertas;

        private AmoniaComponentes componentes;
        private BigDecimal totalKgNh3Ha;
        private BigDecimal totalKgNh3Talhao;
        private BigDecimal porToneladaKgNh3;
        private CarbonUptakeResultado carbonUptake;
        private BigDecimal co2CapturadoKgHa;
        private BigDecimal co2CapturadoKgTalhao;
        private BigDecimal porToneladaKgCo2;
        private Co2FossilResultado co2Fossil;
        private BigDecimal co2FossilKg;
        private BigDecimal co2FossilKgHa;
        private BigDecimal co2FossilPorToneladaKg;
        private BiomassaQueimadaResultado biomassaQueimada;
        private BigDecimal biomassaQueimadaCo2BiogenicoKg;
        private BigDecimal biomassaQueimadaCoKg;
        private BigDecimal biomassaQueimadaCh4Kg;
        private BigDecimal biomassaQueimadaN2oKg;
        private BigDecimal biomassaQueimadaNoxKg;
        private FosforoAguaResultado fosforoAgua;
        private BigDecimal fosforoAguaKgPHaAno;
        private BigDecimal fosforoAguaKgPTalhaoAno;
        private BigDecimal fosforoAguaPorToneladaKgP;
        private LucBrlucResultado lucBrluc;
        private BigDecimal lucBrlucCo2KgHaAno;
        private BigDecimal lucBrlucCo2KgTalhaoAno;
        private BigDecimal lucBrlucCo2PorToneladaKg;
        private MetaisPesadosResultado metaisPesados;
        private N2OArResultado n2oAr;
        private NitrateLeachingResultado nitrateLeaching;
        private No2Resultado no2;
        private OperacoesAgricolasResultado operacoesAgricolas;
        private PesticidasPestLciResultado pesticidasPestLci;
        private List<DetalheCalculoAmonia> detalhes = List.of();
        private List<DetalheCalculoCarbonUptake> detalhesCarbonUptake = List.of();
        private List<DetalheCalculoCo2Fossil> detalhesCo2Fossil = List.of();
        private List<DetalheCalculoBiomassaQueimada> detalhesBiomassaQueimada = List.of();
        private List<DetalheCalculoFosforoAgua> detalhesFosforoAgua = List.of();
        private List<DetalheCalculoLucBrluc> detalhesLucBrluc = List.of();
        private List<DetalheCalculoMetaisPesados> detalhesMetaisPesados = List.of();
        private List<DetalheCalculoN2OAr> detalhesN2OAr = List.of();
        private List<DetalheCalculoNitrateLeaching> detalhesNitrateLeaching = List.of();
        private List<DetalheCalculoNo2> detalhesNo2 = List.of();
        private List<DetalheCalculoOperacoesAgricolas> detalhesOperacoesAgricolas = List.of();
        private List<DetalheCalculoPesticidasPestLci> detalhesPesticidasPestLci = List.of();

        private Builder(
                String id,
                String tipoCalculo,
                String versaoMotor,
                String statusCalculo,
                List<String> alertas
        ) {
            this.id = id;
            this.tipoCalculo = tipoCalculo;
            this.versaoMotor = versaoMotor;
            this.statusCalculo = statusCalculo;
            this.alertas = alertas == null ? List.of() : alertas;
        }

        private ResultadoEmissaoResponse build() {
            return new ResultadoEmissaoResponse(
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
                    metaisPesados,
                    n2oAr,
                    nitrateLeaching,
                    no2,
                    operacoesAgricolas,
                    pesticidasPestLci,
                    statusCalculo,
                    detalhes,
                    detalhesCarbonUptake,
                    detalhesCo2Fossil,
                    detalhesBiomassaQueimada,
                    detalhesFosforoAgua,
                    detalhesLucBrluc,
                    detalhesMetaisPesados,
                    detalhesN2OAr,
                    detalhesNitrateLeaching,
                    detalhesNo2,
                    detalhesOperacoesAgricolas,
                    detalhesPesticidasPestLci,
                    alertas
            );
        }
    }
}
