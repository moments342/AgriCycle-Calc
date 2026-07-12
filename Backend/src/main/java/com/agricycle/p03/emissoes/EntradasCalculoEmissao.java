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

record EntradasCalculoEmissao(
        EntradaAmoniaRequest amonia,
        EntradaCarbonUptakeRequest carbonUptake,
        EntradaCo2FossilRequest co2Fossil,
        EntradaBiomassaQueimadaRequest biomassaQueimada,
        EntradaFosforoAguaRequest fosforoAgua,
        EntradaLucBrlucRequest lucBrluc,
        EntradaMetaisPesadosRequest metaisPesados,
        EntradaN2OArRequest n2oAr,
        EntradaNitrateLeachingRequest nitrateLeaching,
        EntradaNo2Request no2,
        EntradaOperacoesAgricolasRequest operacoesAgricolas,
        EntradaPesticidasPestLciRequest pesticidasPestLci
) {
    static EntradasCalculoEmissao vazias() {
        return new Builder().build();
    }

    static EntradasCalculoEmissao amonia(EntradaAmoniaRequest entrada) {
        Builder builder = new Builder();
        builder.amonia = entrada;
        return builder.build();
    }

    static EntradasCalculoEmissao carbonUptake(EntradaCarbonUptakeRequest entrada) {
        Builder builder = new Builder();
        builder.carbonUptake = entrada;
        return builder.build();
    }

    static EntradasCalculoEmissao co2Fossil(EntradaCo2FossilRequest entrada) {
        Builder builder = new Builder();
        builder.co2Fossil = entrada;
        return builder.build();
    }

    static EntradasCalculoEmissao biomassaQueimada(EntradaBiomassaQueimadaRequest entrada) {
        Builder builder = new Builder();
        builder.biomassaQueimada = entrada;
        return builder.build();
    }

    static EntradasCalculoEmissao fosforoAgua(EntradaFosforoAguaRequest entrada) {
        Builder builder = new Builder();
        builder.fosforoAgua = entrada;
        return builder.build();
    }

    static EntradasCalculoEmissao lucBrluc(EntradaLucBrlucRequest entrada) {
        Builder builder = new Builder();
        builder.lucBrluc = entrada;
        return builder.build();
    }

    static EntradasCalculoEmissao metaisPesados(EntradaMetaisPesadosRequest entrada) {
        Builder builder = new Builder();
        builder.metaisPesados = entrada;
        return builder.build();
    }

    static EntradasCalculoEmissao n2oAr(EntradaN2OArRequest entrada) {
        Builder builder = new Builder();
        builder.n2oAr = entrada;
        return builder.build();
    }

    static EntradasCalculoEmissao nitrateLeaching(EntradaNitrateLeachingRequest entrada) {
        Builder builder = new Builder();
        builder.nitrateLeaching = entrada;
        return builder.build();
    }

    static EntradasCalculoEmissao no2(EntradaNo2Request entrada) {
        Builder builder = new Builder();
        builder.no2 = entrada;
        return builder.build();
    }

    static EntradasCalculoEmissao pesticidasPestLci(EntradaPesticidasPestLciRequest entrada) {
        Builder builder = new Builder();
        builder.pesticidasPestLci = entrada;
        return builder.build();
    }

    static EntradasCalculoEmissao operacoesAgricolas(EntradaOperacoesAgricolasRequest entrada) {
        Builder builder = new Builder();
        builder.operacoesAgricolas = entrada;
        return builder.build();
    }

    private static final class Builder {
        private EntradaAmoniaRequest amonia;
        private EntradaCarbonUptakeRequest carbonUptake;
        private EntradaCo2FossilRequest co2Fossil;
        private EntradaBiomassaQueimadaRequest biomassaQueimada;
        private EntradaFosforoAguaRequest fosforoAgua;
        private EntradaLucBrlucRequest lucBrluc;
        private EntradaMetaisPesadosRequest metaisPesados;
        private EntradaN2OArRequest n2oAr;
        private EntradaNitrateLeachingRequest nitrateLeaching;
        private EntradaNo2Request no2;
        private EntradaOperacoesAgricolasRequest operacoesAgricolas;
        private EntradaPesticidasPestLciRequest pesticidasPestLci;

        private EntradasCalculoEmissao build() {
            return new EntradasCalculoEmissao(
                    amonia,
                    carbonUptake,
                    co2Fossil,
                    biomassaQueimada,
                    fosforoAgua,
                    lucBrluc,
                    metaisPesados,
                    n2oAr,
                    nitrateLeaching,
                    no2,
                    operacoesAgricolas,
                    pesticidasPestLci
            );
        }
    }
}
