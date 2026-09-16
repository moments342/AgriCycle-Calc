package com.agricycle.p03.emissoes;

import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaResultado;
import com.agricycle.p03.emissoes.carbonouptake.CarbonUptakeResultado;
import com.agricycle.p03.emissoes.co2fossil.Co2FossilResultado;
import com.agricycle.p03.emissoes.fosforoagua.FosforoAguaResultado;
import com.agricycle.p03.emissoes.lucbrluc.LucBrlucResultado;
import com.agricycle.p03.emissoes.metaispesados.MetaisPesadosResultado;
import com.agricycle.p03.emissoes.n2oar.N2OArResultado;
import com.agricycle.p03.emissoes.nitrateleaching.NitrateLeachingResultado;
import com.agricycle.p03.emissoes.no2.No2Resultado;
import com.agricycle.p03.emissoes.operacoesagricolas.OperacoesAgricolasResultado;
import com.agricycle.p03.emissoes.pesticidaspestlci.PesticidasPestLciResultado;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

@Component
public class ResultadoEmissaoProjector {

    private final ObjectMapper objectMapper;
    private final Map<TipoCalculoEmissao, Projecao<?>> projecoes;

    ResultadoEmissaoProjector(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.projecoes = Map.ofEntries(
                Map.entry(TipoCalculoEmissao.AMONIA_BR, amonia()),
                Map.entry(TipoCalculoEmissao.CARBON_UPTAKE, carbonUptake()),
                Map.entry(TipoCalculoEmissao.CO2_FOSSIL, co2Fossil()),
                Map.entry(TipoCalculoEmissao.BIOMASSA_QUEIMADA, biomassaQueimada()),
                Map.entry(TipoCalculoEmissao.FOSFORO_AGUA, fosforoAgua()),
                Map.entry(TipoCalculoEmissao.LUC_BRLUC, lucBrluc()),
                Map.entry(TipoCalculoEmissao.METAIS_PESADOS, metaisPesados()),
                Map.entry(TipoCalculoEmissao.N2O_AR, n2oAr()),
                Map.entry(TipoCalculoEmissao.NITRATE_LEACHING, nitrateLeaching()),
                Map.entry(TipoCalculoEmissao.NO2, no2()),
                Map.entry(TipoCalculoEmissao.OPERACOES_AGRICOLAS, operacoesAgricolas()),
                Map.entry(TipoCalculoEmissao.PESTICIDAS_PESTLCI, pesticidasPestLci())
        );
        if (!projecoes.keySet().equals(TipoCalculoEmissao.tiposCalculaveis())) {
            throw new IllegalStateException("Catalogo de projecoes de resultado incompleto.");
        }
    }

    ResultadoEmissao snapshot(CadastroEmissao cadastro, TipoCalculoEmissao tipoCalculo, Object resultado) {
        return snapshot(cadastro, exigir(tipoCalculo), resultado);
    }

    ResultadoEmissaoResponse project(ResultadoEmissao resultado) {
        return project(exigir(resultado.getTipoCalculo()), resultado);
    }

    /** Projeção tipada e pura compartilhada pelos Snapshots legados e de Ciclo. */
    public DadosMotor dados(TipoCalculoEmissao tipo, Object resultado) {
        return dados(exigir(tipo), resultado);
    }

    public record DadosMotor(String versaoMotor, com.fasterxml.jackson.databind.JsonNode resultado, List<String> alertas) { }

    private <R> DadosMotor dados(Projecao<R> projecao, Object resultado) {
        R tipado = projecao.resultadoClass().cast(resultado);
        return new DadosMotor(projecao.versaoMotor().apply(tipado), objectMapper.valueToTree(tipado), projecao.alertas().apply(tipado));
    }

    private Projecao<AmoniaResultado> amonia() {
        return new Projecao<>(
                TipoCalculoEmissao.AMONIA_BR,
                AmoniaResultado.class,
                AmoniaResultado::versaoMotor,
                AmoniaResultado::alertas,
                (metricas, resultado) -> {
                    metricas.fertilizantesMineraisKgNh3Ha = resultado.componentes().fertilizantesMineraisKgNh3Ha();
                    metricas.vinhacaKgNh3Ha = resultado.componentes().vinhacaKgNh3Ha();
                    metricas.manureKgNh3Ha = resultado.componentes().manureKgNh3Ha();
                    metricas.totalKgNh3Ha = resultado.totalKgNh3Ha();
                    metricas.totalKgNh3Talhao = resultado.totalKgNh3Talhao();
                    metricas.porToneladaKgNh3 = resultado.porToneladaKgNh3();
                },
                (entidade, dados) -> ResultadoEmissaoResponse.paraAmonia(id(entidade), entidade.getTipoCalculo().name(), dados, entidade.getStatusCalculo())
        );
    }

    private Projecao<CarbonUptakeResultado> carbonUptake() {
        return new Projecao<>(
                TipoCalculoEmissao.CARBON_UPTAKE,
                CarbonUptakeResultado.class,
                CarbonUptakeResultado::versaoMotor,
                CarbonUptakeResultado::alertas,
                (metricas, resultado) -> {
                    metricas.co2CapturadoKgHa = resultado.co2CapturadoKgHa();
                    metricas.co2CapturadoKgTalhao = resultado.co2CapturadoKgTalhao();
                    metricas.porToneladaKgCo2 = resultado.porToneladaKgCo2();
                },
                (entidade, dados) -> ResultadoEmissaoResponse.paraCarbonUptake(id(entidade), entidade.getTipoCalculo().name(), dados, entidade.getStatusCalculo())
        );
    }

    private Projecao<Co2FossilResultado> co2Fossil() {
        return new Projecao<>(
                TipoCalculoEmissao.CO2_FOSSIL,
                Co2FossilResultado.class,
                Co2FossilResultado::versaoMotor,
                Co2FossilResultado::alertas,
                (metricas, resultado) -> {
                    metricas.co2FossilKg = resultado.co2FossilKg();
                    metricas.co2FossilKgHa = resultado.co2FossilKgHa();
                    metricas.co2FossilPorToneladaKg = resultado.porToneladaKgCo2();
                },
                (entidade, dados) -> ResultadoEmissaoResponse.paraCo2Fossil(id(entidade), entidade.getTipoCalculo().name(), dados, entidade.getStatusCalculo())
        );
    }

    private Projecao<BiomassaQueimadaResultado> biomassaQueimada() {
        return new Projecao<>(
                TipoCalculoEmissao.BIOMASSA_QUEIMADA,
                BiomassaQueimadaResultado.class,
                BiomassaQueimadaResultado::versaoMotor,
                BiomassaQueimadaResultado::alertas,
                (metricas, resultado) -> {
                    metricas.biomassaQueimadaCo2BiogenicoKg = resultado.emissoes().co2BiogenicoKg();
                    metricas.biomassaQueimadaCoKg = resultado.emissoes().coKg();
                    metricas.biomassaQueimadaCh4Kg = resultado.emissoes().ch4Kg();
                    metricas.biomassaQueimadaN2oKg = resultado.emissoes().n2oKg();
                    metricas.biomassaQueimadaNoxKg = resultado.emissoes().noxKg();
                },
                (entidade, dados) -> ResultadoEmissaoResponse.paraBiomassaQueimada(id(entidade), entidade.getTipoCalculo().name(), dados, entidade.getStatusCalculo())
        );
    }

    private Projecao<FosforoAguaResultado> fosforoAgua() {
        return new Projecao<>(
                TipoCalculoEmissao.FOSFORO_AGUA,
                FosforoAguaResultado.class,
                FosforoAguaResultado::versaoMotor,
                FosforoAguaResultado::alertas,
                (metricas, resultado) -> {
                    metricas.fosforoAguaKgPHaAno = resultado.fosforoAguaKgPHaAno();
                    metricas.fosforoAguaKgPTalhaoAno = resultado.fosforoAguaKgPTalhaoAno();
                    metricas.fosforoAguaPorToneladaKgP = resultado.porToneladaKgP();
                },
                (entidade, dados) -> ResultadoEmissaoResponse.paraFosforoAgua(id(entidade), entidade.getTipoCalculo().name(), dados, entidade.getStatusCalculo())
        );
    }

    private Projecao<LucBrlucResultado> lucBrluc() {
        return new Projecao<>(
                TipoCalculoEmissao.LUC_BRLUC,
                LucBrlucResultado.class,
                LucBrlucResultado::versaoMotor,
                LucBrlucResultado::alertas,
                (metricas, resultado) -> {
                    metricas.lucBrlucCo2KgHaAno = resultado.co2LucKgHaAno();
                    metricas.lucBrlucCo2KgTalhaoAno = resultado.co2LucKgTalhaoAno();
                    metricas.lucBrlucCo2PorToneladaKg = resultado.porToneladaKgCo2();
                },
                (entidade, dados) -> ResultadoEmissaoResponse.paraLucBrluc(id(entidade), entidade.getTipoCalculo().name(), dados, entidade.getStatusCalculo())
        );
    }

    private Projecao<MetaisPesadosResultado> metaisPesados() {
        return new Projecao<>(
                TipoCalculoEmissao.METAIS_PESADOS,
                MetaisPesadosResultado.class,
                MetaisPesadosResultado::versaoMotor,
                MetaisPesadosResultado::alertas,
                semMetricas(),
                (entidade, dados) -> ResultadoEmissaoResponse.paraMetaisPesados(id(entidade), entidade.getTipoCalculo().name(), dados, entidade.getStatusCalculo())
        );
    }

    private Projecao<N2OArResultado> n2oAr() {
        return new Projecao<>(
                TipoCalculoEmissao.N2O_AR,
                N2OArResultado.class,
                N2OArResultado::versaoMotor,
                N2OArResultado::alertas,
                semMetricas(),
                (entidade, dados) -> ResultadoEmissaoResponse.paraN2OAr(id(entidade), entidade.getTipoCalculo().name(), dados, entidade.getStatusCalculo())
        );
    }

    private Projecao<NitrateLeachingResultado> nitrateLeaching() {
        return new Projecao<>(
                TipoCalculoEmissao.NITRATE_LEACHING,
                NitrateLeachingResultado.class,
                NitrateLeachingResultado::versaoMotor,
                NitrateLeachingResultado::alertas,
                semMetricas(),
                (entidade, dados) -> ResultadoEmissaoResponse.paraNitrateLeaching(id(entidade), entidade.getTipoCalculo().name(), dados, entidade.getStatusCalculo())
        );
    }

    private Projecao<No2Resultado> no2() {
        return new Projecao<>(
                TipoCalculoEmissao.NO2,
                No2Resultado.class,
                No2Resultado::versaoMotor,
                No2Resultado::alertas,
                semMetricas(),
                (entidade, dados) -> ResultadoEmissaoResponse.paraNo2(id(entidade), entidade.getTipoCalculo().name(), dados, entidade.getStatusCalculo())
        );
    }

    private Projecao<PesticidasPestLciResultado> pesticidasPestLci() {
        return new Projecao<>(
                TipoCalculoEmissao.PESTICIDAS_PESTLCI,
                PesticidasPestLciResultado.class,
                PesticidasPestLciResultado::versaoMotor,
                PesticidasPestLciResultado::alertas,
                semMetricas(),
                (entidade, dados) -> ResultadoEmissaoResponse.paraPesticidasPestLci(id(entidade), entidade.getTipoCalculo().name(), dados, entidade.getStatusCalculo())
        );
    }

    private Projecao<OperacoesAgricolasResultado> operacoesAgricolas() {
        return new Projecao<>(
                TipoCalculoEmissao.OPERACOES_AGRICOLAS,
                OperacoesAgricolasResultado.class,
                OperacoesAgricolasResultado::versaoMotor,
                OperacoesAgricolasResultado::alertas,
                semMetricas(),
                (entidade, dados) -> ResultadoEmissaoResponse.paraOperacoesAgricolas(id(entidade), entidade.getTipoCalculo().name(), dados, entidade.getStatusCalculo())
        );
    }

    private <R> ResultadoEmissao snapshot(CadastroEmissao cadastro, Projecao<R> projecao, Object resultado) {
        R dados = projecao.resultadoClass().cast(resultado);
        var projetado = dados(projecao, dados);
        String resultadoJson = toJson(projetado.resultado());
        ResultadoGerado gerado = ResultadoGerado.snapshot(
                cadastro,
                projecao.tipo(),
                projetado.versaoMotor(),
                resultadoJson,
                projetado.alertas(),
                metricas -> projecao.preencherMetricas().accept(metricas, dados)
        );
        return new ResultadoEmissao(cadastro, gerado);
    }

    private <R> ResultadoEmissaoResponse project(Projecao<R> projecao, ResultadoEmissao resultado) {
        R dados;
        try {
            dados = objectMapper.readValue(resultado.getResultadoJson(), projecao.resultadoClass());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Nao foi possivel ler o resultado do calculo " + projecao.tipo().name() + ".", exception);
        }
        return projecao.toResponse().criar(resultado, dados);
    }

    private Projecao<?> exigir(TipoCalculoEmissao tipo) {
        Projecao<?> projecao = projecoes.get(tipo);
        if (projecao == null) {
            throw new IllegalArgumentException("Projecao de resultado nao catalogada: " + tipo);
        }
        return projecao;
    }

    private String toJson(Object valor) {
        try {
            return objectMapper.writeValueAsString(valor);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Nao foi possivel registrar os dados do calculo.", exception);
        }
    }

    private String id(ResultadoEmissao resultado) {
        return resultado.getId() == null ? null : resultado.getId().toString();
    }

    private <R> BiConsumer<ResultadoGerado.Metricas, R> semMetricas() {
        return (metricas, resultado) -> {
        };
    }

    private record Projecao<R>(
            TipoCalculoEmissao tipo,
            Class<R> resultadoClass,
            Function<R, String> versaoMotor,
            Function<R, List<String>> alertas,
            BiConsumer<ResultadoGerado.Metricas, R> preencherMetricas,
            ResultadoResponseFactory<R> toResponse
    ) {
    }

    @FunctionalInterface
    private interface ResultadoResponseFactory<R> {
        ResultadoEmissaoResponse criar(ResultadoEmissao resultado, R dados);
    }
}
