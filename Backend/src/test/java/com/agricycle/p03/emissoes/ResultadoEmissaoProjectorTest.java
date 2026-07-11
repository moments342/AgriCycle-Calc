package com.agricycle.p03.emissoes;

import com.agricycle.p03.culturas.Cultura;
import com.agricycle.p03.emissoes.amonia.AmoniaComponentes;
import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.emissoes.amonia.DetalheCalculoAmonia;
import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaEmissoes;
import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaFatoresEmissao;
import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaResultado;
import com.agricycle.p03.emissoes.biomassaqueimada.DetalheCalculoBiomassaQueimada;
import com.agricycle.p03.emissoes.carbonouptake.CarbonUptakeResultado;
import com.agricycle.p03.emissoes.carbonouptake.DetalheCalculoCarbonUptake;
import com.agricycle.p03.emissoes.co2fossil.Co2FossilComponentes;
import com.agricycle.p03.emissoes.co2fossil.Co2FossilResultado;
import com.agricycle.p03.emissoes.co2fossil.DetalheCalculoCo2Fossil;
import com.agricycle.p03.emissoes.fosforoagua.DetalheCalculoFosforoAgua;
import com.agricycle.p03.emissoes.fosforoagua.FosforoAguaResultado;
import com.agricycle.p03.emissoes.lucbrluc.DetalheCalculoLucBrluc;
import com.agricycle.p03.emissoes.lucbrluc.LucBrlucResultado;
import com.agricycle.p03.emissoes.metaispesados.DetalheCalculoMetaisPesados;
import com.agricycle.p03.emissoes.metaispesados.MetaisPesadosResultado;
import com.agricycle.p03.emissoes.metaispesados.MetaisPesadosValores;
import com.agricycle.p03.emissoes.n2oar.DetalheCalculoN2OAr;
import com.agricycle.p03.emissoes.n2oar.N2OArResultado;
import com.agricycle.p03.emissoes.nitrateleaching.DetalheCalculoNitrateLeaching;
import com.agricycle.p03.emissoes.nitrateleaching.NitrateLeachingResultado;
import com.agricycle.p03.emissoes.no2.DetalheCalculoNo2;
import com.agricycle.p03.emissoes.no2.No2Resultado;
import com.agricycle.p03.emissoes.pesticidaspestlci.CompartimentoPestLci;
import com.agricycle.p03.emissoes.pesticidaspestlci.DetalheCalculoPesticidasPestLci;
import com.agricycle.p03.emissoes.pesticidaspestlci.PestLciCompartimentoResultado;
import com.agricycle.p03.emissoes.pesticidaspestlci.PesticidaPestLciResultado;
import com.agricycle.p03.emissoes.pesticidaspestlci.PesticidasPestLciResultado;
import com.agricycle.p03.emissoes.pesticidaspestlci.TipoCatalogoPesticidaPestLci;
import com.agricycle.p03.fazendas.Fazenda;
import com.agricycle.p03.talhoes.Talhao;
import com.agricycle.p03.usuarios.PapelUsuario;
import com.agricycle.p03.usuarios.Usuario;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

class ResultadoEmissaoProjectorTest {

    private final ResultadoEmissaoProjector projector = new ResultadoEmissaoProjector(new ObjectMapper());

    @Test
    void criaSnapshotEProjetaResultadoTipadoParaTodosOsTiposCatalogados() {
        assertProjection(
                TipoCalculoEmissao.AMONIA_BR,
                amonia(),
                snapshot -> {
                    assertThat(snapshot.getVersaoMotor()).isEqualTo("amonia-br-v1");
                    assertThat(snapshot.getTotalKgNh3Ha()).isEqualByComparingTo(b("26.955315"));
                    assertThat(snapshot.getTotalKgNh3Talhao()).isEqualByComparingTo(b("808.659450"));
                    assertThat(snapshot.getPorToneladaKgNh3()).isEqualByComparingTo(b("0.374379"));
                    assertThat(snapshot.getCo2CapturadoKgHa()).isEqualByComparingTo(BigDecimal.ZERO);
                },
                response -> {
                    assertThat(response.componentes().vinhacaKgNh3Ha()).isEqualByComparingTo(b("16.611429"));
                    assertThat(response.totalKgNh3Ha()).isEqualByComparingTo(b("26.955315"));
                    assertThat(response.detalhes()).hasSize(1);
                    assertThat(response.detalhesCarbonUptake()).isEmpty();
                }
        );

        assertProjection(
                TipoCalculoEmissao.CARBON_UPTAKE,
                carbonUptake(),
                snapshot -> {
                    assertThat(snapshot.getCo2CapturadoKgHa()).isEqualByComparingTo(b("825"));
                    assertThat(snapshot.getCo2CapturadoKgTalhao()).isEqualByComparingTo(b("8250"));
                    assertThat(snapshot.getPorToneladaKgCo2()).isEqualByComparingTo(b("11"));
                    assertThat(snapshot.getTotalKgNh3Ha()).isEqualByComparingTo(BigDecimal.ZERO);
                },
                response -> {
                    assertThat(response.carbonUptake().fracaoCarbonoOrigem()).isEqualTo("PADRAO");
                    assertThat(response.co2CapturadoKgHa()).isEqualByComparingTo(b("825"));
                    assertThat(response.detalhesCarbonUptake()).hasSize(1);
                    assertThat(response.detalhes()).isEmpty();
                }
        );

        assertProjection(
                TipoCalculoEmissao.CO2_FOSSIL,
                co2Fossil(),
                snapshot -> {
                    assertThat(snapshot.getCo2FossilKg()).isEqualByComparingTo(b("20"));
                    assertThat(snapshot.getCo2FossilKgHa()).isEqualByComparingTo(b("2"));
                    assertThat(snapshot.getCo2FossilPorToneladaKg()).isEqualByComparingTo(b("0.5"));
                },
                response -> {
                    assertThat(response.co2Fossil().componentes().uanKgCo2()).isEqualByComparingTo(b("4"));
                    assertThat(response.co2FossilKg()).isEqualByComparingTo(b("20"));
                    assertThat(response.detalhesCo2Fossil()).hasSize(1);
                }
        );

        assertProjection(
                TipoCalculoEmissao.BIOMASSA_QUEIMADA,
                biomassaQueimada(),
                snapshot -> {
                    assertThat(snapshot.getBiomassaQueimadaCoKg()).isEqualByComparingTo(b("6"));
                    assertThat(snapshot.getBiomassaQueimadaCh4Kg()).isEqualByComparingTo(b("7"));
                    assertThat(snapshot.getBiomassaQueimadaN2oKg()).isEqualByComparingTo(b("8"));
                },
                response -> {
                    assertThat(response.biomassaQueimada().massaQueimadaKg()).isEqualByComparingTo(b("100"));
                    assertThat(response.biomassaQueimadaCoKg()).isEqualByComparingTo(b("6"));
                    assertThat(response.detalhesBiomassaQueimada()).hasSize(1);
                }
        );

        assertProjection(
                TipoCalculoEmissao.FOSFORO_AGUA,
                fosforoAgua(),
                snapshot -> {
                    assertThat(snapshot.getFosforoAguaKgPHaAno()).isEqualByComparingTo(b("0.204600"));
                    assertThat(snapshot.getFosforoAguaKgPTalhaoAno()).isEqualByComparingTo(b("2.046000"));
                    assertThat(snapshot.getFosforoAguaPorToneladaKgP()).isEqualByComparingTo(b("0.002842"));
                },
                response -> {
                    assertThat(response.fosforoAgua().origemSoloErodido()).isEqualTo("MEDIDO");
                    assertThat(response.fosforoAguaKgPHaAno()).isEqualByComparingTo(b("0.204600"));
                    assertThat(response.detalhesFosforoAgua()).hasSize(1);
                }
        );

        assertProjection(
                TipoCalculoEmissao.LUC_BRLUC,
                lucBrluc(),
                snapshot -> {
                    assertThat(snapshot.getLucBrlucCo2KgHaAno()).isEqualByComparingTo(b("1230"));
                    assertThat(snapshot.getLucBrlucCo2KgTalhaoAno()).isEqualByComparingTo(b("12300"));
                    assertThat(snapshot.getLucBrlucCo2PorToneladaKg()).isEqualByComparingTo(b("17.083333"));
                },
                response -> {
                    assertThat(response.lucBrluc().fonteLuc()).isEqualTo("BRLUC");
                    assertThat(response.lucBrlucCo2KgHaAno()).isEqualByComparingTo(b("1230"));
                    assertThat(response.detalhesLucBrluc()).hasSize(1);
                }
        );

        assertProjection(
                TipoCalculoEmissao.METAIS_PESADOS,
                metaisPesados(),
                snapshot -> {
                    assertThat(snapshot.getTotalKgNh3Ha()).isEqualByComparingTo(BigDecimal.ZERO);
                    assertThat(snapshot.getLucBrlucCo2KgHaAno()).isEqualByComparingTo(BigDecimal.ZERO);
                },
                response -> {
                    assertThat(response.metaisPesados().origemSoloErodido()).isEqualTo("MEDIDO");
                    assertThat(response.detalhesMetaisPesados()).hasSize(1);
                }
        );

        assertProjection(
                TipoCalculoEmissao.N2O_AR,
                n2oAr(),
                snapshot -> assertThat(snapshot.getTotalKgNh3Ha()).isEqualByComparingTo(BigDecimal.ZERO),
                response -> {
                    assertThat(response.n2oAr().n2oTotalKg()).isEqualByComparingTo(b("63.037857"));
                    assertThat(response.detalhesN2OAr()).hasSize(1);
                }
        );

        assertProjection(
                TipoCalculoEmissao.NITRATE_LEACHING,
                nitrateLeaching(),
                snapshot -> assertThat(snapshot.getCo2FossilKg()).isEqualByComparingTo(BigDecimal.ZERO),
                response -> {
                    assertThat(response.nitrateLeaching().nitratoTotalTecnicoKgNo3HaAno()).isEqualByComparingTo(b("493.019817"));
                    assertThat(response.detalhesNitrateLeaching()).hasSize(1);
                }
        );

        assertProjection(
                TipoCalculoEmissao.NO2,
                no2(),
                snapshot -> assertThat(snapshot.getBiomassaQueimadaCoKg()).isEqualByComparingTo(BigDecimal.ZERO),
                response -> {
                    assertThat(response.no2().emissaoNo2KgHa()).isEqualByComparingTo(b("6.236672"));
                    assertThat(response.detalhesNo2()).hasSize(1);
                }
        );

        assertProjection(
                TipoCalculoEmissao.PESTICIDAS_PESTLCI,
                pesticidasPestLci(),
                snapshot -> assertThat(snapshot.getTotalKgNh3Ha()).isEqualByComparingTo(BigDecimal.ZERO),
                response -> {
                    assertThat(response.pesticidasPestLci().totalKgHa()).isEqualByComparingTo(b("1.8760473296"));
                    assertThat(response.detalhesPesticidasPestLci()).hasSize(1);
                }
        );
    }

    private void assertProjection(
            TipoCalculoEmissao tipo,
            Object resultado,
            Consumer<ResultadoEmissao> assertSnapshot,
            Consumer<ResultadoEmissaoResponse> assertResponse
    ) {
        CadastroEmissao cadastro = cadastroComEntrada(tipo, "{\"entrada\":\"" + tipo.name() + "\"}");

        ResultadoEmissao snapshot = projector.snapshot(cadastro, tipo, resultado);
        ResultadoEmissaoResponse response = projector.project(snapshot);

        assertThat(snapshot.getTipoCalculo()).isEqualTo(tipo);
        assertThat(snapshot.getStatusCalculo()).isEqualTo("CALCULADO");
        assertThat(response.tipoCalculo()).isEqualTo(tipo.name());
        assertThat(response.statusCalculo()).isEqualTo("CALCULADO");
        assertThat(response.alertas()).containsExactly("alerta " + tipo.name());
        assertSnapshot.accept(snapshot);
        assertResponse.accept(response);
    }

    private AmoniaResultado amonia() {
        return new AmoniaResultado(
                "amonia-br-v1",
                new AmoniaComponentes(b("9.660000"), b("16.611429"), b("0.683886")),
                b("26.955315"),
                b("808.659450"),
                b("0.374379"),
                List.of(new DetalheCalculoAmonia("fertilizantesMinerais", "UREA", b("9.660000"), valores())),
                alertas(TipoCalculoEmissao.AMONIA_BR)
        );
    }

    private CarbonUptakeResultado carbonUptake() {
        return new CarbonUptakeResultado(
                "carbon-uptake-wfldb-2019",
                null,
                "Milho",
                b("1000"),
                b("0.5"),
                "FCR",
                b("500"),
                b("0.45"),
                "PADRAO",
                b("225"),
                b("825"),
                b("8250"),
                b("11"),
                List.of(new DetalheCalculoCarbonUptake("carbono", b("825"), valores())),
                alertas(TipoCalculoEmissao.CARBON_UPTAKE)
        );
    }

    private Co2FossilResultado co2Fossil() {
        return new Co2FossilResultado(
                "co2-fossil-ipcc-2006",
                b("1"),
                b("2"),
                b("3"),
                b("4"),
                b("5"),
                new Co2FossilComponentes(b("1"), b("2"), b("3"), b("4"), b("5")),
                b("10"),
                b("20"),
                b("2"),
                b("0.5"),
                List.of(new DetalheCalculoCo2Fossil("ureia", b("3"), valores())),
                alertas(TipoCalculoEmissao.CO2_FOSSIL)
        );
    }

    private BiomassaQueimadaResultado biomassaQueimada() {
        return new BiomassaQueimadaResultado(
                "biomassa-queimada-ipcc-2006-2019",
                b("10"),
                b("1000"),
                null,
                "Residuo",
                null,
                "Categoria",
                b("0.8"),
                new BiomassaQueimadaFatoresEmissao(b("5"), b("6"), b("7"), b("8"), b("9")),
                b("100"),
                new BiomassaQueimadaEmissoes(b("5"), b("6"), b("7"), b("8"), b("9")),
                List.of(new DetalheCalculoBiomassaQueimada("CO", b("6"), valores())),
                alertas(TipoCalculoEmissao.BIOMASSA_QUEIMADA)
        );
    }

    private FosforoAguaResultado fosforoAgua() {
        return new FosforoAguaResultado(
                "fosforo-agua-wfldb-br",
                b("1000"),
                "MEDIDO",
                b("0.00062"),
                "PADRAO",
                b("2.2"),
                "PADRAO",
                b("0.15"),
                "PADRAO",
                b("0.02"),
                b("0.03"),
                b("0.04"),
                b("0.05"),
                b("0.06"),
                b("0.07"),
                b("0.204600"),
                b("2.046000"),
                b("0.002842"),
                List.of(new DetalheCalculoFosforoAgua("fosforo", b("0.204600"), valores())),
                alertas(TipoCalculoEmissao.FOSFORO_AGUA)
        );
    }

    private LucBrlucResultado lucBrluc() {
        return new LucBrlucResultado(
                "luc-brluc-v1",
                b("1.23"),
                "BRLUC",
                "2020-2040",
                "Cana-de-acucar",
                "Ribeirao Preto/SP",
                b("1230"),
                b("12300"),
                b("17.083333"),
                List.of(new DetalheCalculoLucBrluc("luc", b("1230"), valores())),
                alertas(TipoCalculoEmissao.LUC_BRLUC)
        );
    }

    private MetaisPesadosResultado metaisPesados() {
        MetaisPesadosValores metais = metais();
        return new MetaisPesadosResultado(
                "metais-pesados-salca-wfldb-br",
                b("1000"),
                "MEDIDO",
                b("1"),
                "PADRAO",
                b("0.2"),
                "PADRAO",
                b("0.3"),
                b("0.4"),
                b("0.5"),
                b("0.6"),
                b("0.7"),
                b("0.8"),
                metais,
                metais,
                metais,
                metais,
                metais,
                metais,
                metais,
                b("100"),
                metais,
                "Analise",
                metais,
                metais,
                metais,
                metais,
                metais,
                List.of(new DetalheCalculoMetaisPesados("soloAgricola", metais, Map.of("fator", b("1")))),
                alertas(TipoCalculoEmissao.METAIS_PESADOS)
        );
    }

    private N2OArResultado n2oAr() {
        return new N2OArResultado(
                "n2o-ar-ipcc-2019-adaptado",
                b("1000"),
                b("200"),
                b("50"),
                "INFORMADO",
                b("10"),
                b("11"),
                b("12"),
                b("13"),
                b("14"),
                b("38.578571"),
                b("0.1"),
                b("0.2"),
                b("15"),
                b("16"),
                b("17"),
                b("24.459286"),
                b("63.037857"),
                b("6.303786"),
                b("0.875526"),
                b("10"),
                b("72"),
                List.of(new DetalheCalculoN2OAr("n2oTotal", b("63.037857"), valores())),
                alertas(TipoCalculoEmissao.N2O_AR)
        );
    }

    private NitrateLeachingResultado nitrateLeaching() {
        return new NitrateLeachingResultado(
                "nitrate-leaching-sqcb-no3-wfldb-br",
                b("100"),
                b("900"),
                b("1000"),
                b("20"),
                b("1.5"),
                b("200"),
                "INSUMOS_PONDERADOS",
                b("39"),
                b("3.9"),
                b("1000"),
                b("80"),
                b("174.162675"),
                b("100"),
                b("50"),
                "INFORMADO",
                b("10"),
                b("0.3"),
                b("318.857143"),
                b("493.019817"),
                b("174.162675"),
                b("4930.198175"),
                b("6.847497"),
                b("10"),
                b("72"),
                List.of(new DetalheCalculoNitrateLeaching("nitratoTotal", b("493.019817"), valores())),
                alertas(TipoCalculoEmissao.NITRATE_LEACHING)
        );
    }

    private No2Resultado no2() {
        return new No2Resultado(
                "no2-wfldb-2019-br",
                b("100"),
                b("35"),
                b("38"),
                "VOLUME_TEORE_PADRAO",
                b("173"),
                b("10"),
                b("5"),
                b("3"),
                b("18"),
                b("14.823529"),
                b("158.176471"),
                b("0.012"),
                b("1.898118"),
                b("3.285714"),
                b("6.236672"),
                b("62.366723"),
                b("0.086620"),
                b("10"),
                b("72"),
                List.of(new DetalheCalculoNo2("no2", b("6.236672"), valores())),
                alertas(TipoCalculoEmissao.NO2)
        );
    }

    private PesticidasPestLciResultado pesticidasPestLci() {
        PestLciCompartimentoResultado compartimento = new PestLciCompartimentoResultado(
                CompartimentoPestLci.AIR,
                b("0.3"),
                "EMISSAO_SECUNDARIA",
                b("0.833798813155"),
                b("0.250139643947"),
                b("2.50139643947"),
                b("0.000005002793")
        );
        return new PesticidasPestLciResultado(
                "pesticidas-pestlci-br",
                "AGRESTE ALAGOANO",
                b("0.833798813155"),
                "BR_CALC_VLOOKUP_INDEX_14_AGRICULTURAL_SOIL_FACTOR",
                b("1.8760473296"),
                b("18.760473296"),
                b("0.000037520947"),
                b("10"),
                b("50000"),
                List.of(new PesticidaPestLciResultado(
                        "Herbicida A",
                        "Atrazine",
                        TipoCatalogoPesticidaPestLci.INVENTORIED,
                        b("2.5"),
                        "kg/ha",
                        "PestLCI importado",
                        List.of(compartimento),
                        b("1.8760473296"),
                        b("18.760473296"),
                        b("0.000037520947")
                )),
                List.of(new DetalheCalculoPesticidasPestLci("Atrazine:AIR", b("0.250139643947"), Map.of("valor", b("1")))),
                alertas(TipoCalculoEmissao.PESTICIDAS_PESTLCI)
        );
    }

    private CadastroEmissao cadastroComEntrada(TipoCalculoEmissao tipoCalculo, String entradaJson) {
        Usuario usuario = new Usuario("Usuario Teste", "usuario@agricycle.local", "hash", PapelUsuario.USUARIO, false);
        Fazenda fazenda = new Fazenda(usuario, "Fazenda Teste", b("120"), b("90"), b("72"), "Linha rural");
        Cultura cultura = new Cultura("CANA", "Cana-de-acucar");
        Talhao talhao = new Talhao(fazenda, cultura, "Talhao Teste", b("30"));
        CadastroEmissao cadastro = new CadastroEmissao(usuario, fazenda, talhao, LocalDate.of(2026, 5, 10));
        cadastro.salvarEntradaJson(entradaJson, tipoCalculo);
        return cadastro;
    }

    private List<String> alertas(TipoCalculoEmissao tipo) {
        return List.of("alerta " + tipo.name());
    }

    private Map<String, BigDecimal> valores() {
        return Map.of("valor", b("1"));
    }

    private MetaisPesadosValores metais() {
        return new MetaisPesadosValores(b("1"), b("2"), b("3"), b("4"), b("5"), b("6"));
    }

    private BigDecimal b(String valor) {
        return new BigDecimal(valor);
    }
}
