package com.agricycle.p03.emissoes;

import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.emissoes.amonia.EntradaAmoniaRequest;
import com.agricycle.p03.emissoes.amonia.MotorAmoniaBr;
import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaResultado;
import com.agricycle.p03.emissoes.biomassaqueimada.EntradaBiomassaQueimadaRequest;
import com.agricycle.p03.emissoes.biomassaqueimada.MotorBiomassaQueimada;
import com.agricycle.p03.emissoes.carbonouptake.CarbonUptakeResultado;
import com.agricycle.p03.emissoes.carbonouptake.EntradaCarbonUptakeRequest;
import com.agricycle.p03.emissoes.carbonouptake.MotorCarbonUptake;
import com.agricycle.p03.emissoes.co2fossil.Co2FossilResultado;
import com.agricycle.p03.emissoes.co2fossil.EntradaCo2FossilRequest;
import com.agricycle.p03.emissoes.co2fossil.MotorCo2Fossil;
import com.agricycle.p03.emissoes.fosforoagua.EntradaFosforoAguaRequest;
import com.agricycle.p03.emissoes.fosforoagua.FosforoAguaResultado;
import com.agricycle.p03.emissoes.fosforoagua.MotorFosforoAgua;
import com.agricycle.p03.emissoes.lucbrluc.EntradaLucBrlucRequest;
import com.agricycle.p03.emissoes.lucbrluc.LucBrlucResultado;
import com.agricycle.p03.emissoes.lucbrluc.MotorLucBrluc;
import com.agricycle.p03.emissoes.metaispesados.EntradaMetaisPesadosRequest;
import com.agricycle.p03.emissoes.metaispesados.MetaisPesadosResultado;
import com.agricycle.p03.emissoes.metaispesados.MotorMetaisPesados;
import com.agricycle.p03.emissoes.n2oar.EntradaN2OArRequest;
import com.agricycle.p03.emissoes.n2oar.MotorN2OAr;
import com.agricycle.p03.emissoes.n2oar.N2OArResultado;
import com.agricycle.p03.emissoes.nitrateleaching.EntradaNitrateLeachingRequest;
import com.agricycle.p03.emissoes.nitrateleaching.MotorNitrateLeaching;
import com.agricycle.p03.emissoes.nitrateleaching.NitrateLeachingResultado;
import com.agricycle.p03.emissoes.no2.EntradaNo2Request;
import com.agricycle.p03.emissoes.no2.MotorNo2;
import com.agricycle.p03.emissoes.no2.No2Resultado;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

@Component
class CatalogoCalculosEmissao {

    private final Map<TipoCalculoEmissao, Calculo<?, ?>> calculos;

    CatalogoCalculosEmissao(
            MotorAmoniaBr motorAmonia,
            MotorCarbonUptake motorCarbonUptake,
            MotorCo2Fossil motorCo2Fossil,
            MotorBiomassaQueimada motorBiomassaQueimada,
            MotorFosforoAgua motorFosforoAgua,
            MotorLucBrluc motorLucBrluc,
            MotorMetaisPesados motorMetaisPesados,
            MotorN2OAr motorN2OAr,
            MotorNitrateLeaching motorNitrateLeaching,
            MotorNo2 motorNo2
    ) {
        this.calculos = Map.ofEntries(
                Map.entry(TipoCalculoEmissao.AMONIA_BR, amonia(motorAmonia)),
                Map.entry(TipoCalculoEmissao.CARBON_UPTAKE, carbonUptake(motorCarbonUptake)),
                Map.entry(TipoCalculoEmissao.CO2_FOSSIL, co2Fossil(motorCo2Fossil)),
                Map.entry(TipoCalculoEmissao.BIOMASSA_QUEIMADA, biomassaQueimada(motorBiomassaQueimada)),
                Map.entry(TipoCalculoEmissao.FOSFORO_AGUA, fosforoAgua(motorFosforoAgua)),
                Map.entry(TipoCalculoEmissao.LUC_BRLUC, lucBrluc(motorLucBrluc)),
                Map.entry(TipoCalculoEmissao.METAIS_PESADOS, metaisPesados(motorMetaisPesados)),
                Map.entry(TipoCalculoEmissao.N2O_AR, n2oAr(motorN2OAr)),
                Map.entry(TipoCalculoEmissao.NITRATE_LEACHING, nitrateLeaching(motorNitrateLeaching)),
                Map.entry(TipoCalculoEmissao.NO2, no2(motorNo2))
        );
        if (!calculos.keySet().equals(EnumSet.allOf(TipoCalculoEmissao.class))) {
            throw new IllegalStateException("Catalogo de calculos de emissao incompleto.");
        }
    }

    Object normalizarEntrada(TipoCalculoEmissao tipo, Object entrada, ObjectMapper objectMapper) {
        return normalizarEntrada(exigir(tipo), entrada, objectMapper);
    }

    Object entradaDoCadastro(CadastroEmissao cadastro, ObjectMapper objectMapper) {
        if (cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        return lerEntrada(exigir(cadastro.getTipoCalculo()), cadastro.getEntradaJson(), objectMapper);
    }

    EntradasCalculoEmissao entradasDoCadastro(CadastroEmissao cadastro, ObjectMapper objectMapper) {
        if (cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return EntradasCalculoEmissao.vazias();
        }
        Calculo<?, ?> calculo = exigir(cadastro.getTipoCalculo());
        Object entrada = lerEntrada(calculo, cadastro.getEntradaJson(), objectMapper);
        return toEntradas(calculo, entrada);
    }

    Object calcular(CadastroEmissao cadastro, TipoCalculoEmissao tipo, Object entrada) {
        return calcular(exigir(tipo), cadastro, entrada);
    }

    ResultadoGerado toResultadoGerado(
            CadastroEmissao cadastro,
            TipoCalculoEmissao tipo,
            Object resultado,
            String resultadoJson
    ) {
        return toResultadoGerado(exigir(tipo), cadastro, resultado, resultadoJson);
    }

    ResultadoEmissaoResponse toResultadoResponse(ResultadoEmissao resultado, ObjectMapper objectMapper) {
        return toResultadoResponse(exigir(resultado.getTipoCalculo()), resultado, objectMapper);
    }

    String mensagemEntradaAusente(TipoCalculoEmissao tipo) {
        return exigir(tipo).mensagemEntradaAusente();
    }

    private Calculo<EntradaAmoniaRequest, AmoniaResultado> amonia(MotorAmoniaBr motor) {
        return new Calculo<>(
                TipoCalculoEmissao.AMONIA_BR,
                EntradaAmoniaRequest.class,
                EntradasCalculoEmissao::amonia,
                AmoniaResultado.class,
                "Informe a entrada estruturada de amonia antes de calcular.",
                (cadastro, entrada) -> motor.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa()),
                (cadastro, resultado, resultadoJson) -> novoResultado(
                        cadastro,
                        TipoCalculoEmissao.AMONIA_BR,
                        resultado.versaoMotor(),
                        resultadoJson,
                        resultado.alertas(),
                        metricas -> {
                            metricas.fertilizantesMineraisKgNh3Ha = resultado.componentes().fertilizantesMineraisKgNh3Ha();
                            metricas.vinhacaKgNh3Ha = resultado.componentes().vinhacaKgNh3Ha();
                            metricas.manureKgNh3Ha = resultado.componentes().manureKgNh3Ha();
                            metricas.totalKgNh3Ha = resultado.totalKgNh3Ha();
                            metricas.totalKgNh3Talhao = resultado.totalKgNh3Talhao();
                            metricas.porToneladaKgNh3 = resultado.porToneladaKgNh3();
                        }
                ),
                (resultado, dados) -> new ResultadoEmissaoResponse(
                        resultado.getId().toString(),
                        resultado.getTipoCalculo().name(),
                        dados.versaoMotor(),
                        dados.componentes(),
                        dados.totalKgNh3Ha(),
                        dados.totalKgNh3Talhao(),
                        dados.porToneladaKgNh3(),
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
                        resultado.getStatusCalculo(),
                        dados.detalhes(),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        dados.alertas()
                )
        );
    }

    private Calculo<EntradaCarbonUptakeRequest, CarbonUptakeResultado> carbonUptake(MotorCarbonUptake motor) {
        return new Calculo<>(
                TipoCalculoEmissao.CARBON_UPTAKE,
                EntradaCarbonUptakeRequest.class,
                EntradasCalculoEmissao::carbonUptake,
                CarbonUptakeResultado.class,
                "Informe a entrada estruturada de Carbon Uptake antes de calcular.",
                (cadastro, entrada) -> motor.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa()),
                (cadastro, resultado, resultadoJson) -> novoResultado(
                        cadastro,
                        TipoCalculoEmissao.CARBON_UPTAKE,
                        resultado.versaoMotor(),
                        resultadoJson,
                        resultado.alertas(),
                        metricas -> {
                            metricas.co2CapturadoKgHa = resultado.co2CapturadoKgHa();
                            metricas.co2CapturadoKgTalhao = resultado.co2CapturadoKgTalhao();
                            metricas.porToneladaKgCo2 = resultado.porToneladaKgCo2();
                        }
                ),
                (resultado, dados) -> new ResultadoEmissaoResponse(
                        resultado.getId().toString(),
                        resultado.getTipoCalculo().name(),
                        dados.versaoMotor(),
                        null,
                        null,
                        null,
                        null,
                        dados,
                        dados.co2CapturadoKgHa(),
                        dados.co2CapturadoKgTalhao(),
                        dados.porToneladaKgCo2(),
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
                        resultado.getStatusCalculo(),
                        List.of(),
                        dados.detalhes(),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        dados.alertas()
                )
        );
    }

    private Calculo<EntradaCo2FossilRequest, Co2FossilResultado> co2Fossil(MotorCo2Fossil motor) {
        return new Calculo<>(
                TipoCalculoEmissao.CO2_FOSSIL,
                EntradaCo2FossilRequest.class,
                EntradasCalculoEmissao::co2Fossil,
                Co2FossilResultado.class,
                "Informe a entrada estruturada de CO2 fossil antes de calcular.",
                (cadastro, entrada) -> motor.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa()),
                (cadastro, resultado, resultadoJson) -> novoResultado(
                        cadastro,
                        TipoCalculoEmissao.CO2_FOSSIL,
                        resultado.versaoMotor(),
                        resultadoJson,
                        resultado.alertas(),
                        metricas -> {
                            metricas.co2FossilKg = resultado.co2FossilKg();
                            metricas.co2FossilKgHa = resultado.co2FossilKgHa();
                            metricas.co2FossilPorToneladaKg = resultado.porToneladaKgCo2();
                        }
                ),
                (resultado, dados) -> new ResultadoEmissaoResponse(
                        resultado.getId().toString(),
                        resultado.getTipoCalculo().name(),
                        dados.versaoMotor(),
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        dados,
                        dados.co2FossilKg(),
                        dados.co2FossilKgHa(),
                        dados.porToneladaKgCo2(),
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
                        resultado.getStatusCalculo(),
                        List.of(),
                        List.of(),
                        dados.detalhes(),
                        List.of(),
                        List.of(),
                        List.of(),
                        dados.alertas()
                )
        );
    }

    private Calculo<EntradaBiomassaQueimadaRequest, BiomassaQueimadaResultado> biomassaQueimada(MotorBiomassaQueimada motor) {
        return new Calculo<>(
                TipoCalculoEmissao.BIOMASSA_QUEIMADA,
                EntradaBiomassaQueimadaRequest.class,
                EntradasCalculoEmissao::biomassaQueimada,
                BiomassaQueimadaResultado.class,
                "Informe a entrada estruturada de biomassa queimada antes de calcular.",
                (cadastro, entrada) -> motor.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa()),
                (cadastro, resultado, resultadoJson) -> novoResultado(
                        cadastro,
                        TipoCalculoEmissao.BIOMASSA_QUEIMADA,
                        resultado.versaoMotor(),
                        resultadoJson,
                        resultado.alertas(),
                        metricas -> {
                            metricas.biomassaQueimadaCo2BiogenicoKg = resultado.emissoes().co2BiogenicoKg();
                            metricas.biomassaQueimadaCoKg = resultado.emissoes().coKg();
                            metricas.biomassaQueimadaCh4Kg = resultado.emissoes().ch4Kg();
                            metricas.biomassaQueimadaN2oKg = resultado.emissoes().n2oKg();
                            metricas.biomassaQueimadaNoxKg = resultado.emissoes().noxKg();
                        }
                ),
                (resultado, dados) -> new ResultadoEmissaoResponse(
                        resultado.getId().toString(),
                        resultado.getTipoCalculo().name(),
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
                        dados,
                        dados.emissoes().co2BiogenicoKg(),
                        dados.emissoes().coKg(),
                        dados.emissoes().ch4Kg(),
                        dados.emissoes().n2oKg(),
                        dados.emissoes().noxKg(),
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        resultado.getStatusCalculo(),
                        List.of(),
                        List.of(),
                        List.of(),
                        dados.detalhes(),
                        List.of(),
                        List.of(),
                        dados.alertas()
                )
        );
    }

    private Calculo<EntradaFosforoAguaRequest, FosforoAguaResultado> fosforoAgua(MotorFosforoAgua motor) {
        return new Calculo<>(
                TipoCalculoEmissao.FOSFORO_AGUA,
                EntradaFosforoAguaRequest.class,
                EntradasCalculoEmissao::fosforoAgua,
                FosforoAguaResultado.class,
                "Informe a entrada estruturada de Fosforo agua antes de calcular.",
                (cadastro, entrada) -> motor.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa()),
                (cadastro, resultado, resultadoJson) -> novoResultado(
                        cadastro,
                        TipoCalculoEmissao.FOSFORO_AGUA,
                        resultado.versaoMotor(),
                        resultadoJson,
                        resultado.alertas(),
                        metricas -> {
                            metricas.fosforoAguaKgPHaAno = resultado.fosforoAguaKgPHaAno();
                            metricas.fosforoAguaKgPTalhaoAno = resultado.fosforoAguaKgPTalhaoAno();
                            metricas.fosforoAguaPorToneladaKgP = resultado.porToneladaKgP();
                        }
                ),
                (resultado, dados) -> new ResultadoEmissaoResponse(
                        resultado.getId().toString(),
                        resultado.getTipoCalculo().name(),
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
                        dados,
                        dados.fosforoAguaKgPHaAno(),
                        dados.fosforoAguaKgPTalhaoAno(),
                        dados.porToneladaKgP(),
                        null,
                        null,
                        null,
                        null,
                        resultado.getStatusCalculo(),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        dados.detalhes(),
                        List.of(),
                        dados.alertas()
                )
        );
    }

    private Calculo<EntradaLucBrlucRequest, LucBrlucResultado> lucBrluc(MotorLucBrluc motor) {
        return new Calculo<>(
                TipoCalculoEmissao.LUC_BRLUC,
                EntradaLucBrlucRequest.class,
                EntradasCalculoEmissao::lucBrluc,
                LucBrlucResultado.class,
                "Informe a entrada estruturada de LUC BRLUC antes de calcular.",
                (cadastro, entrada) -> motor.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa()),
                (cadastro, resultado, resultadoJson) -> novoResultado(
                        cadastro,
                        TipoCalculoEmissao.LUC_BRLUC,
                        resultado.versaoMotor(),
                        resultadoJson,
                        resultado.alertas(),
                        metricas -> {
                            metricas.lucBrlucCo2KgHaAno = resultado.co2LucKgHaAno();
                            metricas.lucBrlucCo2KgTalhaoAno = resultado.co2LucKgTalhaoAno();
                            metricas.lucBrlucCo2PorToneladaKg = resultado.porToneladaKgCo2();
                        }
                ),
                (resultado, dados) -> new ResultadoEmissaoResponse(
                        resultado.getId().toString(),
                        resultado.getTipoCalculo().name(),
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
                        dados,
                        dados.co2LucKgHaAno(),
                        dados.co2LucKgTalhaoAno(),
                        dados.porToneladaKgCo2(),
                        resultado.getStatusCalculo(),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        dados.detalhes(),
                        dados.alertas()
                )
        );
    }

    private Calculo<EntradaMetaisPesadosRequest, MetaisPesadosResultado> metaisPesados(MotorMetaisPesados motor) {
        return new Calculo<>(
                TipoCalculoEmissao.METAIS_PESADOS,
                EntradaMetaisPesadosRequest.class,
                EntradasCalculoEmissao::metaisPesados,
                MetaisPesadosResultado.class,
                "Informe a entrada estruturada de Metais Pesados antes de calcular.",
                (cadastro, entrada) -> motor.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa()),
                (cadastro, resultado, resultadoJson) -> novoResultado(
                        cadastro,
                        TipoCalculoEmissao.METAIS_PESADOS,
                        resultado.versaoMotor(),
                        resultadoJson,
                        resultado.alertas(),
                        metricas -> {
                        }
                ),
                (resultado, dados) -> ResultadoEmissaoResponse.paraMetaisPesados(
                        resultado.getId().toString(),
                        resultado.getTipoCalculo().name(),
                        dados,
                        resultado.getStatusCalculo()
                )
        );
    }

    private Calculo<EntradaN2OArRequest, N2OArResultado> n2oAr(MotorN2OAr motor) {
        return new Calculo<>(
                TipoCalculoEmissao.N2O_AR,
                EntradaN2OArRequest.class,
                EntradasCalculoEmissao::n2oAr,
                N2OArResultado.class,
                "Informe a entrada estruturada de N2O Ar antes de calcular.",
                (cadastro, entrada) -> motor.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa()),
                (cadastro, resultado, resultadoJson) -> novoResultado(
                        cadastro,
                        TipoCalculoEmissao.N2O_AR,
                        resultado.versaoMotor(),
                        resultadoJson,
                        resultado.alertas(),
                        metricas -> {
                        }
                ),
                (resultado, dados) -> ResultadoEmissaoResponse.paraN2OAr(
                        resultado.getId().toString(),
                        resultado.getTipoCalculo().name(),
                        dados,
                        resultado.getStatusCalculo()
                )
        );
    }

    private Calculo<EntradaNitrateLeachingRequest, NitrateLeachingResultado> nitrateLeaching(MotorNitrateLeaching motor) {
        return new Calculo<>(
                TipoCalculoEmissao.NITRATE_LEACHING,
                EntradaNitrateLeachingRequest.class,
                EntradasCalculoEmissao::nitrateLeaching,
                NitrateLeachingResultado.class,
                "Informe a entrada estruturada de Nitrate Leaching antes de calcular.",
                (cadastro, entrada) -> motor.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa()),
                (cadastro, resultado, resultadoJson) -> novoResultado(
                        cadastro,
                        TipoCalculoEmissao.NITRATE_LEACHING,
                        resultado.versaoMotor(),
                        resultadoJson,
                        resultado.alertas(),
                        metricas -> {
                        }
                ),
                (resultado, dados) -> ResultadoEmissaoResponse.paraNitrateLeaching(
                        resultado.getId().toString(),
                        resultado.getTipoCalculo().name(),
                        dados,
                        resultado.getStatusCalculo()
                )
        );
    }

    private Calculo<EntradaNo2Request, No2Resultado> no2(MotorNo2 motor) {
        return new Calculo<>(
                TipoCalculoEmissao.NO2,
                EntradaNo2Request.class,
                EntradasCalculoEmissao::no2,
                No2Resultado.class,
                "Informe a entrada estruturada de NO2 antes de calcular.",
                (cadastro, entrada) -> motor.calcular(entrada, cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa()),
                (cadastro, resultado, resultadoJson) -> novoResultado(
                        cadastro,
                        TipoCalculoEmissao.NO2,
                        resultado.versaoMotor(),
                        resultadoJson,
                        resultado.alertas(),
                        metricas -> {
                        }
                ),
                (resultado, dados) -> ResultadoEmissaoResponse.paraNo2(
                        resultado.getId().toString(),
                        resultado.getTipoCalculo().name(),
                        dados,
                        resultado.getStatusCalculo()
                )
        );
    }

    private Calculo<?, ?> exigir(TipoCalculoEmissao tipo) {
        Calculo<?, ?> calculo = calculos.get(tipo);
        if (calculo == null) {
            throw new IllegalArgumentException("Tipo de calculo de emissao nao catalogado: " + tipo);
        }
        return calculo;
    }

    private <E> E normalizarEntrada(Calculo<E, ?> calculo, Object entrada, ObjectMapper objectMapper) {
        if (entrada == null) {
            throw new IllegalArgumentException("Entrada de " + calculo.tipo().name() + " nao foi informada.");
        }
        if (calculo.entradaClass().isInstance(entrada)) {
            return calculo.entradaClass().cast(entrada);
        }
        if (entrada instanceof JsonNode jsonNode) {
            try {
                return objectMapper.treeToValue(jsonNode, calculo.entradaClass());
            } catch (JsonProcessingException exception) {
                throw new IllegalArgumentException("Entrada de " + calculo.tipo().name() + " nao pode ser lida.", exception);
            }
        }
        return objectMapper.convertValue(entrada, calculo.entradaClass());
    }

    private <E> E lerEntrada(Calculo<E, ?> calculo, String json, ObjectMapper objectMapper) {
        try {
            return objectMapper.readValue(json, calculo.entradaClass());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Nao foi possivel ler a entrada do calculo " + calculo.tipo().name() + ".", exception);
        }
    }

    private <E> EntradasCalculoEmissao toEntradas(Calculo<E, ?> calculo, Object entrada) {
        return calculo.toEntradas().apply(calculo.entradaClass().cast(entrada));
    }

    private <E, R> R calcular(Calculo<E, R> calculo, CadastroEmissao cadastro, Object entrada) {
        return calculo.calcular().apply(cadastro, calculo.entradaClass().cast(entrada));
    }

    private <R> ResultadoGerado toResultadoGerado(
            Calculo<?, R> calculo,
            CadastroEmissao cadastro,
            Object resultado,
            String resultadoJson
    ) {
        return calculo.gerarResultado().gerar(cadastro, calculo.resultadoClass().cast(resultado), resultadoJson);
    }

    private <R> ResultadoEmissaoResponse toResultadoResponse(
            Calculo<?, R> calculo,
            ResultadoEmissao resultado,
            ObjectMapper objectMapper
    ) {
        R dados;
        try {
            dados = objectMapper.readValue(resultado.getResultadoJson(), calculo.resultadoClass());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Nao foi possivel ler o resultado do calculo " + calculo.tipo().name() + ".", exception);
        }
        return calculo.toResponse().criar(resultado, dados);
    }

    private ResultadoGerado novoResultado(
            CadastroEmissao cadastro,
            TipoCalculoEmissao tipo,
            String versaoMotor,
            String resultadoJson,
            List<String> alertas,
            Consumer<Metricas> preencherMetricas
    ) {
        Metricas metricas = new Metricas();
        preencherMetricas.accept(metricas);
        return new ResultadoGerado(
                tipo,
                versaoMotor,
                cadastro.getDataReferencia(),
                cadastro.getFazenda().getId(),
                cadastro.getFazenda().getNome(),
                cadastro.getTalhao().getId(),
                cadastro.getTalhao().getNome(),
                cadastro.getTalhao().getCultura().getId(),
                cadastro.getTalhao().getCultura().getNome(),
                cadastro.getTalhao().getHectares(),
                cadastro.getFazenda().getProdutividadeTonHa(),
                cadastro.getEntradaJson(),
                resultadoJson,
                metricas.fertilizantesMineraisKgNh3Ha,
                metricas.vinhacaKgNh3Ha,
                metricas.manureKgNh3Ha,
                metricas.totalKgNh3Ha,
                metricas.totalKgNh3Talhao,
                metricas.porToneladaKgNh3,
                metricas.co2CapturadoKgHa,
                metricas.co2CapturadoKgTalhao,
                metricas.porToneladaKgCo2,
                metricas.co2FossilKg,
                metricas.co2FossilKgHa,
                metricas.co2FossilPorToneladaKg,
                metricas.biomassaQueimadaCo2BiogenicoKg,
                metricas.biomassaQueimadaCoKg,
                metricas.biomassaQueimadaCh4Kg,
                metricas.biomassaQueimadaN2oKg,
                metricas.biomassaQueimadaNoxKg,
                metricas.fosforoAguaKgPHaAno,
                metricas.fosforoAguaKgPTalhaoAno,
                metricas.fosforoAguaPorToneladaKgP,
                metricas.lucBrlucCo2KgHaAno,
                metricas.lucBrlucCo2KgTalhaoAno,
                metricas.lucBrlucCo2PorToneladaKg,
                "CALCULADO",
                String.join(", ", alertas == null ? List.of() : alertas)
        );
    }

    private record Calculo<E, R>(
            TipoCalculoEmissao tipo,
            Class<E> entradaClass,
            Function<E, EntradasCalculoEmissao> toEntradas,
            Class<R> resultadoClass,
            String mensagemEntradaAusente,
            BiFunction<CadastroEmissao, E, R> calcular,
            ResultadoGeradoFactory<R> gerarResultado,
            ResultadoResponseFactory<R> toResponse
    ) {
    }

    @FunctionalInterface
    private interface ResultadoGeradoFactory<R> {
        ResultadoGerado gerar(CadastroEmissao cadastro, R resultado, String resultadoJson);
    }

    @FunctionalInterface
    private interface ResultadoResponseFactory<R> {
        ResultadoEmissaoResponse criar(ResultadoEmissao resultado, R dados);
    }

    private static final class Metricas {
        private BigDecimal fertilizantesMineraisKgNh3Ha = BigDecimal.ZERO;
        private BigDecimal vinhacaKgNh3Ha = BigDecimal.ZERO;
        private BigDecimal manureKgNh3Ha = BigDecimal.ZERO;
        private BigDecimal totalKgNh3Ha = BigDecimal.ZERO;
        private BigDecimal totalKgNh3Talhao = BigDecimal.ZERO;
        private BigDecimal porToneladaKgNh3 = BigDecimal.ZERO;
        private BigDecimal co2CapturadoKgHa = BigDecimal.ZERO;
        private BigDecimal co2CapturadoKgTalhao = BigDecimal.ZERO;
        private BigDecimal porToneladaKgCo2 = BigDecimal.ZERO;
        private BigDecimal co2FossilKg = BigDecimal.ZERO;
        private BigDecimal co2FossilKgHa = BigDecimal.ZERO;
        private BigDecimal co2FossilPorToneladaKg = BigDecimal.ZERO;
        private BigDecimal biomassaQueimadaCo2BiogenicoKg = BigDecimal.ZERO;
        private BigDecimal biomassaQueimadaCoKg = BigDecimal.ZERO;
        private BigDecimal biomassaQueimadaCh4Kg = BigDecimal.ZERO;
        private BigDecimal biomassaQueimadaN2oKg = BigDecimal.ZERO;
        private BigDecimal biomassaQueimadaNoxKg = BigDecimal.ZERO;
        private BigDecimal fosforoAguaKgPHaAno = BigDecimal.ZERO;
        private BigDecimal fosforoAguaKgPTalhaoAno = BigDecimal.ZERO;
        private BigDecimal fosforoAguaPorToneladaKgP = BigDecimal.ZERO;
        private BigDecimal lucBrlucCo2KgHaAno = BigDecimal.ZERO;
        private BigDecimal lucBrlucCo2KgTalhaoAno = BigDecimal.ZERO;
        private BigDecimal lucBrlucCo2PorToneladaKg = BigDecimal.ZERO;
    }
}
