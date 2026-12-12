package com.agricycle.p03.emissoes;

import com.agricycle.p03.emissoes.amonia.*;
import com.agricycle.p03.emissoes.n2oar.EntradaN2OArRequest;
import com.agricycle.p03.emissoes.n2oar.MotorN2OAr;
import com.agricycle.p03.emissoes.nitrateleaching.EntradaNitrateLeachingRequest;
import com.agricycle.p03.emissoes.nitrateleaching.MotorNitrateLeaching;
import com.agricycle.p03.emissoes.no2.EntradaNo2Request;
import com.agricycle.p03.emissoes.no2.MotorNo2;
import com.agricycle.p03.fertilizantes.CatalogoComposicaoFertilizantes;
import com.agricycle.p03.fertilizantes.NormalizadorNutrientesFertilizante;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.agricycle.p03.emissoes.IcvCalc.conferir;
import static com.agricycle.p03.emissoes.IcvCalc.entrada;
import static com.agricycle.p03.emissoes.IcvCalc.referencia;
import static java.math.BigDecimal.ONE;
import static org.assertj.core.api.Assertions.assertThat;

/** Casos independentes em 1 ha. A dose do catálogo e a massa de N da planilha são verificadas separadamente. */
class IcvCalcNitrogenioTest {
    private final MotorAmoniaBr amonia = new MotorAmoniaBr(
            new NormalizadorNutrientesFertilizante(new CatalogoComposicaoFertilizantes()));
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void comparaUreiaEstercoEVinhacaAteOInventario() {
        String id = "nh3-tres-fontes";
        var resultado = amonia.calcular(new EntradaAmoniaRequest(
                new ContextoAmonia(CondicaoClimatica.WARM, entrada(id, "BR - Calc!D10")),
                List.of(new FertilizanteMineralEntrada("UREA", GrupoFertilizante.UREA, entrada(id, " Input Data!G415"),
                        UnidadeAplicacao.KG_HA, null, null, null, null)),
                List.of(new ManureEntrada(GrupoAnimal.CATTLE, TipoManure.STAPLE_MANURE, entrada(id, " Input Data!G498"),
                        UnidadeAplicacao.KG_HA, null, entrada(id, "BR - Calc!E37").movePointRight(2))),
                List.of(new VinhacaEntrada(entrada(id, " Input Data!G667"), UnidadeAplicacao.M3_HA, null))
        ), ONE, ONE);
        assertThat(resultado.detalhes().getFirst().valores().get("kgNHa")).isEqualByComparingTo(entrada(id, " Input Data!G416"));
        conferir(id, "BR - Calc!E24", resultado.componentes().fertilizantesMineraisKgNh3Ha());
        conferir(id, "BR - Calc!I40", resultado.componentes().manureKgNh3Ha());
        conferir(id, "BR - Calc!D46", resultado.componentes().vinhacaKgNh3Ha());
        conferir(id, "BR - LCI!D796", resultado.totalKgNh3Ha());
    }

    @Test
    void nitratoDePotassioAplicaUmGrupoDeCadaVezMesmoQuandoAPlanilhaSomaAmbos() {
        String id = "nh3-nitrato-potassio";
        for (var grupo : List.of(GrupoFertilizante.N_SOLUTIONS, GrupoFertilizante.NK_FERTILIZER)) {
            var resultado = amonia.calcular(new EntradaAmoniaRequest(
                    new ContextoAmonia(CondicaoClimatica.WARM, entrada(id, "BR - Calc!D10")),
                    List.of(new FertilizanteMineralEntrada("POTASSIUM_NITRATE", grupo, entrada(id, " Input Data!G352"),
                            UnidadeAplicacao.KG_HA, null, null, null, null)), List.of(), List.of()), ONE, ONE);
            assertThat(resultado.detalhes().getFirst().valores().get("kgNHa")).isEqualByComparingTo(entrada(id, " Input Data!G353"));
            String celula = grupo == GrupoFertilizante.N_SOLUTIONS ? "BR - Calc!E18" : "BR - Calc!E19";
            conferir(id, celula, resultado.totalKgNh3Ha().movePointRight(3));
            assertThat(resultado.totalKgNh3Ha()).isLessThan(referencia(id, "BR - Calc!E24"));
        }
        assertThat(referencia(id, "BR - Calc!E24")).isEqualByComparingTo("1.752");
    }

    @Test
    void comparaNo2ComVinhacaSemTeorInformadoESemQueima() throws Exception {
        String id = "no2-vinhaca";
        var dados = json.createObjectNode()
                .put("nitrogenioMineralKgNHa", entrada(id, " Input Data!I149"))
                .put("cattleLiquidManureKgNHa", entrada(id, " Input Data!I477"))
                .put("cattleSlurryKgNHa", entrada(id, " Input Data!I488"))
                .put("filterCakeKgNHa", entrada(id, " Input Data!I656"))
                .put("volumeVinhacaM3Ha", entrada(id, " Input Data!G667"))
                .put("amoniaMineralKgNh3Ha", entrada(id, "BR - Calc!E24"))
                .put("amoniaManureKgNh3Ha", entrada(id, "BR - Calc!I40"))
                .put("amoniaVinhacaKgNh3Ha", entrada(id, "BR - Calc!D46"));
        var resultado = new MotorNo2().calcular(json.treeToValue(dados, EntradaNo2Request.class), ONE, ONE);
        conferir(id, "BR - Calc!D51", resultado.nitrogenioMineralKgNHa());
        conferir(id, "BR - Calc!D52", resultado.nitrogenioOrganicoKgNHa());
        conferir(id, "BR - Calc!D54", resultado.emissaoNo2KgHa());
        conferir(id, "BR - LCI!D798", resultado.emissaoNo2KgHa());
    }

    @Test
    void distingueNitratoDoInventarioDoTotalTecnicoParaN2o() throws Exception {
        String id = "no3-sqcb";
        var dados = json.createObjectNode()
                .put("irrigacaoMmAno", entrada(id, "BR - Calc!D65"))
                .put("precipitacaoMmAno", entrada(id, "BR - Calc!E65"))
                .put("teorArgilaPercentual", entrada(id, "BR - Calc!E66"))
                .put("profundidadeRaizM", entrada(id, "BR - Calc!F67"))
                .put("carbonoOrganicoSolo", entrada(id, "BR - Calc!D82"))
                .put("nitrogenioAbsorvidoCulturaKgNHa", entrada(id, "BR - Calc!F70"))
                .put("nitrogenioMineralKgNHa", entrada(id, " Input Data!I149"))
                .put("cattleLiquidManureKgNHa", entrada(id, " Input Data!I477"))
                .put("cattleStapleManureKgNHa", entrada(id, " Input Data!I499"))
                .put("filterCakeKgNHa", entrada(id, " Input Data!I656"))
                .put("vinhacaKgNHa", entrada(id, " Input Data!I668"))
                .put("nitrogenioResiduosCulturaKgNHa", entrada(id, "BR - Calc!D106"))
                .put("perdaCarbonoSoloTC", entrada(id, "BR - Calc!E111"))
                .put("relacaoCnMateriaOrganicaSolo", entrada(id, "BR - Calc!E112"));
        var r = new MotorNitrateLeaching().calcular(json.treeToValue(dados, EntradaNitrateLeachingRequest.class), ONE, ONE);
        conferir(id, "BR - Calc!F65", r.aguaAnualMmAno());
        conferir(id, "BR - Calc!F68", r.suprimentoNitrogenioKgNHa());
        conferir(id, "BR - Calc!E79", r.nitrogenioOrganicoSoloKgNHa());
        conferir(id, "BR - Calc!F71", r.nitratoLixiviadoDiretoKgNo3HaAno());
        conferir(id, "BR - Calc!E87", r.nitratoResiduosSoloKgNo3HaAno());
        conferir(id, "BR - Calc!E61", r.nitratoTotalTecnicoKgNo3HaAno());
        conferir(id, "BR - LCI!D975", r.nitratoLciKgNo3HaAno());
    }

    @Test
    void comparaN2oDiretoELixiviacaoEMantemADiferencaDeDeposicaoDaAdr0030() throws Exception {
        String id = "n2o-deposicao";
        var dados = json.createObjectNode()
                .put("nitrogenioFertilizantesMineraisKgN", entrada(id, " Input Data!I149"))
                .put("nitrogenioFontesOrganicasKgN", entrada(id, " Input Data!I477"))
                .put("nitrogenioResiduosCulturaKgN", entrada(id, "BR - Calc!D106"))
                .put("perdaCarbonoSoloTC", entrada(id, "BR - Calc!E111"))
                .put("relacaoCnMateriaOrganicaSolo", entrada(id, "BR - Calc!E112"))
                .put("emissaoNh3MineralKg", entrada(id, "BR - Calc!E24"))
                .put("emissaoNh3OrganicoVinhacaKg", entrada(id, "BR - Calc!I40"))
                .put("nitratoLixiviadoTotalKgNo3", entrada(id, "BR - Calc!E61"));
        var r = new MotorN2OAr().calcular(json.treeToValue(dados, EntradaN2OArRequest.class), ONE, ONE);
        conferir(id, "BR - Calc!E109", r.n2oNInsumosKg());
        conferir(id, "BR - Calc!E96", r.n2oDiretoKg());
        conferir(id, "BR - Calc!E167", r.n2oNLixiviacaoEscoamentoKg());
        // O legado soma N aplicado ao NH3-N. A ADR 0030 soma NOx-N ao NH3-N.
        assertThat(referencia(id, "BR - Calc!E158")).isEqualByComparingTo("1.14");
        assertThat(referencia(id, "BR - Calc!E159")).isEqualByComparingTo("1.14");
        assertThat(referencia(id, "BR - Calc!E162")).isEqualByComparingTo("1.71");
        assertThat(referencia(id, "BR - Calc!E153").setScale(6, java.math.RoundingMode.HALF_UP)).isEqualByComparingTo("2.929143");
        assertThat(referencia(id, "BR - LCI!D797").setScale(6, java.math.RoundingMode.HALF_UP)).isEqualByComparingTo("5.836286");
        assertThat(r.fracGasf()).isEqualByComparingTo("0.15032");
        assertThat(r.fracGasm()).isEqualByComparingTo("0.15032");
        assertThat(r.n2oNDeposicaoAtmosfericaKg()).isEqualByComparingTo("0.22548");
        assertThat(r.n2oIndiretoKg()).isEqualByComparingTo("0.596326");
        assertThat(r.n2oTotalKg()).isEqualByComparingTo("3.503469");
    }
}
