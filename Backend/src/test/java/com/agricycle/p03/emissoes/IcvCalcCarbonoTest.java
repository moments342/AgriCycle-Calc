package com.agricycle.p03.emissoes;

import com.agricycle.p03.culturas.PerfilFcrCultura;
import com.agricycle.p03.emissoes.biomassaqueimada.CategoriaFatorEmissaoBiomassa;
import com.agricycle.p03.emissoes.biomassaqueimada.EntradaBiomassaQueimadaRequest;
import com.agricycle.p03.emissoes.biomassaqueimada.MotorBiomassaQueimada;
import com.agricycle.p03.emissoes.biomassaqueimada.TipoResiduoBiomassa;
import com.agricycle.p03.emissoes.carbonouptake.EntradaCarbonUptakeRequest;
import com.agricycle.p03.emissoes.carbonouptake.MotorCarbonUptake;
import com.agricycle.p03.emissoes.co2fossil.EntradaCo2FossilRequest;
import com.agricycle.p03.emissoes.co2fossil.MotorCo2Fossil;
import com.agricycle.p03.emissoes.lucbrluc.EntradaLucBrlucRequest;
import com.agricycle.p03.emissoes.lucbrluc.MotorLucBrluc;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import static com.agricycle.p03.emissoes.IcvCalc.conferir;
import static com.agricycle.p03.emissoes.IcvCalc.entrada;
import static org.assertj.core.api.Assertions.assertThat;

class IcvCalcCarbonoTest {
    @Test
    void capturaDoMilhoUsaPerfilFcrECarbonoPadrao() {
        conferirCaptura("captura-milho-fcr", PerfilFcrCultura.MAIZE, null, null);
    }

    @Test
    void capturaDaSojaPriorizaAsDuasFracoesManuais() {
        String id = "captura-soja-manual";
        conferirCaptura(id, PerfilFcrCultura.SOYBEANS, entrada(id, "BR - Calc!D128"), entrada(id, "BR - Calc!D221"));
    }

    @Test
    void culturaSemPerfilAceitaFracaoMedidaMesmoQuandoE129ZeraNaPlanilha() {
        String id = "captura-sem-perfil-manual";
        BigDecimal fresco = entrada(id, " Input Data!G14");
        var r = new MotorCarbonUptake().calcular(new EntradaCarbonUptakeRequest(null, fresco,
                entrada(id, "BR - Calc!D128"), entrada(id, "BR - Calc!D221")), BigDecimal.ONE, fresco.movePointLeft(3));
        // A ICVCalc condiciona E129 a uma seleção da lista FCR. O Ciclo admite a matéria seca medida (issue 28).
        assertThat(IcvCalc.referencia(id, "BR - Calc!E129")).isZero();
        assertThat(IcvCalc.referencia(id, "BR - Calc!E222")).isZero();
        assertThat(IcvCalc.referencia(id, "BR - LCI!D30")).isZero();
        assertThat(r.rendimentoMateriaSecaKgHa()).isEqualByComparingTo("900");
        assertThat(r.co2CapturadoKgHa()).isEqualByComparingTo("1320");
    }

    private void conferirCaptura(String id, PerfilFcrCultura cultura, BigDecimal materiaSeca, BigDecimal carbono) {
        BigDecimal fresco = entrada(id, " Input Data!G14");
        var r = new MotorCarbonUptake().calcular(new EntradaCarbonUptakeRequest(cultura, fresco, materiaSeca, carbono),
                BigDecimal.ONE, fresco.movePointLeft(3));
        conferir(id, "BR - Calc!E128", r.fracaoMateriaSeca());
        conferir(id, "BR - Calc!E129", r.rendimentoMateriaSecaKgHa());
        conferir(id, "BR - Calc!E221", r.carbonoMateriaSecaKgHa());
        conferir(id, "BR - Calc!E222", r.co2CapturadoKgHa());
        conferir(id, "BR - LCI!D30", r.co2CapturadoKgHa());
    }

    @Test
    void co2FossilSomenteDaMassaDeCadaUmaDasCincoFontesEmUmHectare() {
        String id = "co2-cinco-fontes";
        var fontes = new EntradaCo2FossilRequest(entrada(id, " Input Data!G109"), entrada(id, " Input Data!G118"),
                entrada(id, " Input Data!G415"), entrada(id, " Input Data!G425"), entrada(id, " Input Data!G435"));
        var r = new MotorCo2Fossil().calcular(fontes, BigDecimal.ONE, entrada(id, " Input Data!G14").movePointLeft(3));
        conferir(id, "BR - Calc!E191", r.calcarioNaoDolomiticoKg());
        conferir(id, "BR - Calc!E192", r.calcarioDolomiticoKg());
        conferir(id, "BR - Calc!E193", r.ureiaKg());
        conferir(id, "BR - Calc!E194", r.uanKg());
        conferir(id, "BR - Calc!E195", r.uasKg());
        conferir(id, "BR - Calc!E201", r.co2FossilKg());
        conferir(id, "BR - LCI!D800", r.co2FossilKgHa());
        conferir(id, "BR - LCI!E800", r.porToneladaKgCo2().movePointLeft(3), "0.000000001");
    }

    @Test
    void brlucConverteATaxaExternaESeparaHectareDeTalhao() {
        String id = "luc-taxa-externa";
        var taxa = new EntradaLucBrlucRequest(entrada(id, "BR - Calc!D227"), "Cenário sintético", "2025", "Milho", "MT");
        var r = new MotorLucBrluc().calcular(taxa, BigDecimal.valueOf(2), entrada(id, " Input Data!G14").movePointLeft(3));
        conferir(id, "BR - LCI!D801", r.co2LucKgHaAno());
        conferir(id, "BR - LCI!E801", r.porToneladaKgCo2().movePointLeft(3), "0.000000001");
        assertThat(r.co2LucKgTalhaoAno()).isEqualByComparingTo("2500");
    }

    @Test
    void queimaDeResiduosDeMilhoMantemCincoMassasPorOcorrencia() {
        String id = "queima-residuos-milho";
        var evento = new EntradaBiomassaQueimadaRequest(entrada(id, "BR - Calc!G206"), entrada(id, "BR - Calc!G207"),
                TipoResiduoBiomassa.MAIZE_RESIDUES, CategoriaFatorEmissaoBiomassa.AGRICULTURAL_RESIDUES);
        var r = new MotorBiomassaQueimada().calcular(evento, BigDecimal.valueOf(2), BigDecimal.valueOf(3));
        conferir(id, "BR - Calc!G208", r.fatorCombustao());
        conferir(id, "BR - Calc!G212", r.emissoes().co2BiogenicoKg());
        conferir(id, "BR - Calc!G213", r.emissoes().coKg());
        conferir(id, "BR - Calc!G214", r.emissoes().ch4Kg());
        conferir(id, "BR - Calc!G215", r.emissoes().n2oKg());
        conferir(id, "BR - Calc!G216", r.emissoes().noxKg());
        conferir(id, "BR - LCI!D799", r.emissoes().co2BiogenicoKg());
        conferir(id, "BR - LCI!D802", r.emissoes().coKg());
        conferir(id, "BR - LCI!D803", r.emissoes().ch4Kg());
    }
}
