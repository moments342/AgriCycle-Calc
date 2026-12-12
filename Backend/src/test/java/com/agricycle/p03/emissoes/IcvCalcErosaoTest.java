package com.agricycle.p03.emissoes;

import com.agricycle.p03.emissoes.fosforoagua.EntradaFosforoAguaRequest;
import com.agricycle.p03.emissoes.fosforoagua.MotorFosforoAgua;
import com.agricycle.p03.emissoes.metaispesados.EntradaMetaisPesadosRequest;
import com.agricycle.p03.emissoes.metaispesados.MetaisPesadosResultado;
import com.agricycle.p03.emissoes.metaispesados.MetaisPesadosValores;
import com.agricycle.p03.emissoes.metaispesados.MotorMetaisPesados;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static com.agricycle.p03.emissoes.IcvCalc.conferir;
import static com.agricycle.p03.emissoes.IcvCalc.entrada;
import static org.assertj.core.api.Assertions.assertThat;

class IcvCalcErosaoTest {
    private static final BigDecimal AREA_HA = new BigDecimal("2");
    private static final BigDecimal PRODUTIVIDADE_T_HA = new BigDecimal("3");

    @Test
    void fosforoMedidoUsaPadroesENormalizaPorKgDeProduto() {
        String id = "p-medido";
        var dados = new EntradaFosforoAguaRequest(entrada(id, "BR - Calc!D173"), null, null, null,
                null, null, null, null, null, null);
        var r = new MotorFosforoAgua().calcular(dados, AREA_HA, entrada(id, " Input Data!G14").movePointLeft(3));
        assertThat(r.origemSoloErodido()).isEqualTo("MEDIDO");
        conferir(id, "BR - Calc!E173", r.soloErodidoKgHaAno());
        conferir(id, "BR - Calc!E177", r.fosforoAguaKgPHaAno());
        conferir(id, "BR - LCI!D1147", r.fosforoAguaKgPHaAno());
        conferir(id, "BR - LCI!E1147", r.porToneladaKgP().movePointLeft(3), "0.0000000005");
    }

    @Test
    void fosforoRegionalUsaFatoresDeMatoGrossoEParametrosManuais() {
        String id = "p-regional";
        var dados = new EntradaFosforoAguaRequest(null, entrada(id, "BR - Calc!D174"),
                entrada(id, "BR - Calc!D175"), entrada(id, "BR - Calc!D176"),
                null, null, null, null, null, null, "Mato Grosso");
        var r = new MotorFosforoAgua().calcular(dados, AREA_HA, PRODUTIVIDADE_T_HA);
        assertThat(r.origemSoloErodido()).isEqualTo("FATORES_EROSAO_REGIONAL");
        conferir(id, "BR - Calc!E186", r.soloErodidoKgHaAno());
        conferir(id, "BR - Calc!E173", r.soloErodidoKgHaAno());
        conferir(id, "BR - Calc!E177", r.fosforoAguaKgPHaAno());
        conferir(id, "BR - LCI!D1147", r.fosforoAguaKgPHaAno());
    }

    @Test
    void metaisMedidosComparamAguaESoloParaAsSeisEspecies() {
        String id = "metais-medido";
        var dados = new EntradaMetaisPesadosRequest(entrada(id, "BR - Calc!D173"),
                null, null, null, null, null, null, null, null,
                vetor(id, "C", 287), vetor(id, "D", 287), entrada(id, "BR - Calc!C233"),
                vetor(id, "C", 236), "Cenário bibliográfico da issue 30");
        var r = new MotorMetaisPesados().calcular(dados, AREA_HA, PRODUTIVIDADE_T_HA);
        assertThat(r.origemSoloErodido()).isEqualTo("MEDIDO");
        conferirAgua(id, r);
        conferirVetor(id, "BR - Calc!F", 287, r.soloAgricolaMgHaAno());
        conferirVetor(id, "BR - LCI!D", 1326, r.soloAgricolaKgHaAno());
    }

    @Test
    void saldoNegativoPermaneceNoResultadoTecnicoAntesDoFiltroDoCiclo() {
        String id = "metais-saldo-negativo";
        var dados = new EntradaMetaisPesadosRequest(entrada(id, "BR - Calc!D173"),
                null, null, null, null, null, null, null, null,
                null, null, entrada(id, "BR - Calc!C233"), vetor(id, "C", 236), "Controle sem aplicações");
        var r = new MotorMetaisPesados().calcular(dados, AREA_HA, entrada(id, " Input Data!G14").movePointLeft(3));
        assertThat(r.origemSoloErodido()).isEqualTo("MEDIDO");
        conferir(id, "BR - Calc!D247", r.soloErodidoKgHaAno());
        conferir(id, "BR - Calc!D250", r.erosaoAguaSuperficialMgHaAno().cd());
        conferir(id, "BR - Calc!C287", r.entradaMineralMgHaAno().cd());
        conferir(id, "BR - Calc!D287", r.entradaManureMgHaAno().cd());
        conferir(id, "BR - Calc!F287", r.soloAgricolaMgHaAno().cd());
        conferir(id, "BR - LCI!D1326", r.soloAgricolaKgHaAno().cd());
        conferir(id, "BR - LCI!E1326", r.soloAgricolaPorToneladaKg().cd().movePointLeft(3), "0.0000000005");
    }

    @Test
    void metaisRegionaisUsamAcumulacaoETransporteManuais() {
        String id = "metais-regional";
        var dados = new EntradaMetaisPesadosRequest(null, null, null, null, null, null, null,
                entrada(id, "BR - Calc!C245"), entrada(id, "BR - Calc!C246"),
                null, null, null, null, null, "Mato Grosso");
        var r = new MotorMetaisPesados().calcular(dados, AREA_HA, PRODUTIVIDADE_T_HA);
        assertThat(r.origemSoloErodido()).isEqualTo("FATORES_EROSAO_REGIONAL");
        conferir(id, "BR - Calc!E186", r.soloErodidoKgHaAno());
        conferirAgua(id, r);
    }

    private static MetaisPesadosValores vetor(String id, String coluna, int linha) {
        String prefixo = "BR - Calc!" + coluna;
        return new MetaisPesadosValores(entrada(id, prefixo + linha), entrada(id, prefixo + (linha + 1)),
                entrada(id, prefixo + (linha + 2)), entrada(id, prefixo + (linha + 3)),
                entrada(id, prefixo + (linha + 4)), entrada(id, prefixo + (linha + 5)));
    }

    private static void conferirAgua(String id, MetaisPesadosResultado r) {
        conferir(id, "BR - Calc!D247", r.soloErodidoKgHaAno());
        conferirVetor(id, "BR - Calc!D", 250, r.erosaoAguaSuperficialMgHaAno());
        conferirVetor(id, "BR - LCI!D", 1148, r.erosaoAguaSuperficialKgHaAno());
    }

    private static void conferirVetor(String id, String prefixo, int primeiraLinha, MetaisPesadosValores v) {
        var especies = List.of(v.cd(), v.cu(), v.pb(), v.cr(), v.hg(), v.as());
        for (int i = 0; i < especies.size(); i++) {
            conferir(id, prefixo + (primeiraLinha + i), especies.get(i), "0.0000005");
        }
    }
}
