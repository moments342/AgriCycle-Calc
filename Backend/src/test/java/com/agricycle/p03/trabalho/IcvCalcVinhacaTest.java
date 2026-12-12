package com.agricycle.p03.trabalho;

import com.agricycle.p03.emissoes.n2oar.EntradaN2OArRequest;
import com.agricycle.p03.emissoes.n2oar.MotorN2OAr;
import com.agricycle.p03.emissoes.no2.EntradaNo2Request;
import com.agricycle.p03.emissoes.no2.MotorNo2;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.agricycle.p03.emissoes.IcvCalc.conferir;
import static com.agricycle.p03.emissoes.IcvCalc.entrada;
import static com.agricycle.p03.emissoes.IcvCalc.referencia;
import static java.math.BigDecimal.ONE;
import static org.assertj.core.api.Assertions.assertThat;

class IcvCalcVinhacaTest {
    @ParameterizedTest
    @ValueSource(strings = {"n2o-vinhaca-padrao", "n2o-vinhaca-explicita"})
    void isolaEfeitoDoTeorDeVinhacaNoN2oDireto(String id) throws Exception {
        var json = new ObjectMapper();
        var volume = entrada(id, " Input Data!G667");
        boolean manual = id.equals("n2o-vinhaca-explicita");
        var vinhaca = json.createObjectNode().put("origemTeorN", manual ? "MANUAL" : "PADRAO_BR");
        var dadosNo2 = json.createObjectNode().put("volumeVinhacaM3Ha", volume);
        if (manual) {
            var teor = entrada(id, " Input Data!D668");
            vinhaca.put(FatoresAplicacoes.N_VINHACA, teor);
            dadosNo2.put("nitrogenioTotalVinhacaKgNM3", teor);
        }
        var teorEfetivo = FatoresAplicacoes.vinhaca(vinhaca).numero();
        conferir(id, "BR - Calc!D45", teorEfetivo);
        var no2 = new MotorNo2().calcular(json.treeToValue(dadosNo2, EntradaNo2Request.class), ONE, ONE);
        conferir(id, "BR - Calc!D52", no2.nitrogenioOrganicoKgNHa());

        var dadosN2o = json.createObjectNode()
                .put("nitrogenioFontesOrganicasKgN", volume.multiply(teorEfetivo))
                .put("nitrogenioResiduosCulturaKgN", entrada(id, "BR - Calc!D106"))
                .put("perdaCarbonoSoloTC", entrada(id, "BR - Calc!E111"))
                .put("relacaoCnMateriaOrganicaSolo", entrada(id, "BR - Calc!E112"));
        var r = new MotorN2OAr().calcular(json.treeToValue(dadosN2o, EntradaN2OArRequest.class), ONE, ONE);
        assertThat(r.nitrogenioFontesOrganicasKgN()).isEqualByComparingTo("45.6");
        assertThat(r.n2oNInsumosKg()).isEqualByComparingTo("0.456");
        assertThat(r.n2oDiretoKg()).isEqualByComparingTo("0.716571");
        if (manual) {
            conferir(id, "BR - Calc!E105", r.nitrogenioFontesOrganicasKgN());
            conferir(id, "BR - Calc!E109", r.n2oNInsumosKg());
            conferir(id, "BR - Calc!E96", r.n2oDiretoKg());
        } else {
            // E105 soma I668 sem o padrão aplicado em D52. Intenção metodológica ainda em aberto.
            assertThat(referencia(id, "BR - Calc!E105")).isZero();
            assertThat(referencia(id, "BR - Calc!E109")).isZero();
            assertThat(referencia(id, "BR - Calc!E96")).isZero();
        }
    }
}
