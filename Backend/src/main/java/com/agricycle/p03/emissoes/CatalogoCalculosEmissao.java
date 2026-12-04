package com.agricycle.p03.emissoes;

import com.agricycle.p03.culturas.PerfilFcrCultura;
import com.agricycle.p03.emissoes.amonia.EntradaAmoniaRequest;
import com.agricycle.p03.emissoes.amonia.MotorAmoniaBr;
import com.agricycle.p03.emissoes.biomassaqueimada.EntradaBiomassaQueimadaRequest;
import com.agricycle.p03.emissoes.biomassaqueimada.MotorBiomassaQueimada;
import com.agricycle.p03.emissoes.carbonouptake.EntradaCarbonUptakeRequest;
import com.agricycle.p03.emissoes.carbonouptake.MotorCarbonUptake;
import com.agricycle.p03.emissoes.co2fossil.EntradaCo2FossilRequest;
import com.agricycle.p03.emissoes.co2fossil.MotorCo2Fossil;
import com.agricycle.p03.emissoes.fosforoagua.EntradaFosforoAguaRequest;
import com.agricycle.p03.emissoes.fosforoagua.MotorFosforoAgua;
import com.agricycle.p03.emissoes.lucbrluc.EntradaLucBrlucRequest;
import com.agricycle.p03.emissoes.lucbrluc.MotorLucBrluc;
import com.agricycle.p03.emissoes.metaispesados.EntradaMetaisPesadosRequest;
import com.agricycle.p03.emissoes.metaispesados.MotorMetaisPesados;
import com.agricycle.p03.emissoes.n2oar.EntradaN2OArRequest;
import com.agricycle.p03.emissoes.n2oar.MotorN2OAr;
import com.agricycle.p03.emissoes.nitrateleaching.EntradaNitrateLeachingRequest;
import com.agricycle.p03.emissoes.nitrateleaching.MotorNitrateLeaching;
import com.agricycle.p03.emissoes.no2.EntradaNo2Request;
import com.agricycle.p03.emissoes.no2.MotorNo2;
import com.agricycle.p03.emissoes.operacoesagricolas.EntradaOperacoesAgricolasRequest;
import com.agricycle.p03.emissoes.operacoesagricolas.MotorOperacoesAgricolas;
import com.agricycle.p03.emissoes.pesticidaspestlci.EntradaPesticidasPestLciRequest;
import com.agricycle.p03.emissoes.pesticidaspestlci.MotorPesticidasPestLci;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

@Component
public class CatalogoCalculosEmissao {

    private final Map<TipoCalculoEmissao, Calculo<?>> calculos;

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
            MotorNo2 motorNo2,
            MotorOperacoesAgricolas motorOperacoesAgricolas,
            MotorPesticidasPestLci motorPesticidasPestLci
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
                Map.entry(TipoCalculoEmissao.NO2, no2(motorNo2)),
                Map.entry(TipoCalculoEmissao.OPERACOES_AGRICOLAS, operacoesAgricolas(motorOperacoesAgricolas)),
                Map.entry(TipoCalculoEmissao.PESTICIDAS_PESTLCI, pesticidasPestLci(motorPesticidasPestLci))
        );
        if (!calculos.keySet().equals(TipoCalculoEmissao.tiposCalculaveis())) {
            throw new IllegalStateException("Catalogo de calculos de emissao incompleto.");
        }
    }

    Object normalizarEntrada(CadastroEmissao cadastro, TipoCalculoEmissao tipo, Object entrada, ObjectMapper objectMapper) {
        Calculo<?> calculo = exigir(tipo);
        Object preparada = prepararEntrada(calculo, cadastro, normalizarEntrada(calculo, entrada, objectMapper));
        return preparada instanceof EntradaAmoniaRequest amonia ? amonia.comClimaPadrao() : preparada;
    }

    Object entradaDoCadastro(CadastroEmissao cadastro, ObjectMapper objectMapper) {
        if (cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return null;
        }
        Calculo<?> calculo = exigir(cadastro.getTipoCalculo());
        return prepararEntrada(calculo, cadastro, lerEntrada(calculo, cadastro.getEntradaJson(), objectMapper));
    }

    EntradasCalculoEmissao entradasDoCadastro(CadastroEmissao cadastro, ObjectMapper objectMapper) {
        if (cadastro.getEntradaJson() == null || cadastro.getEntradaJson().isBlank()) {
            return EntradasCalculoEmissao.vazias();
        }
        Calculo<?> calculo = exigir(cadastro.getTipoCalculo());
        Object entrada = prepararEntrada(calculo, cadastro, lerEntrada(calculo, cadastro.getEntradaJson(), objectMapper));
        return toEntradas(calculo, entrada);
    }

    Object calcular(CadastroEmissao cadastro, TipoCalculoEmissao tipo, Object entrada) {
        return calcular(tipo, entrada, new ContextoCalculo(cadastro.getTalhao().getHectares(), cadastro.getFazenda().getProdutividadeTonHa(), null));
    }

    /** Contexto explícito: o Ciclo não fabrica entidades do cadastro legado. */
    public record ContextoCalculo(java.math.BigDecimal areaHa, java.math.BigDecimal produtividadeTonHa,
                                  com.agricycle.p03.fertilizantes.CatalogoComposicaoFertilizantes fertilizantes, boolean normalizarPorProduto) {
        public ContextoCalculo(java.math.BigDecimal areaHa, java.math.BigDecimal produtividadeTonHa,
                               com.agricycle.p03.fertilizantes.CatalogoComposicaoFertilizantes fertilizantes) {
            this(areaHa, produtividadeTonHa, fertilizantes, true);
        }
        public ContextoCalculo {
            if (!normalizarPorProduto && produtividadeTonHa != null) throw new IllegalArgumentException("A execução apenas por área não recebe produtividade.");
        }
    }

    public Object calcular(TipoCalculoEmissao tipo, Object entrada, ContextoCalculo contexto) {
        if (!tipo.ativo()) throw new IllegalArgumentException("Operações, combustíveis e resíduos sólidos estão desativados.");
        return calcular(exigir(tipo), contexto, entrada);
    }

    String mensagemEntradaAusente(TipoCalculoEmissao tipo) {
        return exigir(tipo).mensagemEntradaAusente();
    }

    private Calculo<EntradaAmoniaRequest> amonia(MotorAmoniaBr motor) {
        return new Calculo<>(
                TipoCalculoEmissao.AMONIA_BR,
                EntradaAmoniaRequest.class,
                EntradasCalculoEmissao::amonia,
                "Preencha as aplicações e os dados de Amônia antes de calcular.",
                (contexto, entrada) -> {
                    entrada = entrada.comClimaPadrao();
                    MotorAmoniaBr executor = contexto.fertilizantes() == null ? motor
                            : new MotorAmoniaBr(new com.agricycle.p03.fertilizantes.NormalizadorNutrientesFertilizante(contexto.fertilizantes()));
                    return contexto.normalizarPorProduto() ? executor.calcular(entrada, contexto.areaHa(), contexto.produtividadeTonHa())
                            : executor.calcularPorArea(entrada, contexto.areaHa());
                }
        );
    }

    private Calculo<EntradaCarbonUptakeRequest> carbonUptake(MotorCarbonUptake motor) {
        return new Calculo<>(
                TipoCalculoEmissao.CARBON_UPTAKE,
                EntradaCarbonUptakeRequest.class,
                EntradasCalculoEmissao::carbonUptake,
                "Preencha os dados de produção e matéria seca antes de calcular a remoção de carbono.",
                (cadastro, entrada) -> entrada.comCulturaDoTalhao(perfilFcrDoTalhao(cadastro)),
                (contexto, entrada) -> motor.calcular(entrada, contexto.areaHa(), contexto.produtividadeTonHa())
        );
    }

    private Calculo<EntradaCo2FossilRequest> co2Fossil(MotorCo2Fossil motor) {
        return new Calculo<>(
                TipoCalculoEmissao.CO2_FOSSIL,
                EntradaCo2FossilRequest.class,
                EntradasCalculoEmissao::co2Fossil,
                "Preencha as aplicações que podem emitir CO2 fóssil antes de calcular.",
                (contexto, entrada) -> motor.calcular(entrada, contexto.areaHa(), contexto.produtividadeTonHa())
        );
    }

    private Calculo<EntradaBiomassaQueimadaRequest> biomassaQueimada(MotorBiomassaQueimada motor) {
        return new Calculo<>(
                TipoCalculoEmissao.BIOMASSA_QUEIMADA,
                EntradaBiomassaQueimadaRequest.class,
                EntradasCalculoEmissao::biomassaQueimada,
                "Preencha a área queimada, a massa seca e o tipo de resíduo antes de calcular.",
                (contexto, entrada) -> motor.calcular(entrada, contexto.areaHa(), contexto.produtividadeTonHa())
        );
    }

    private Calculo<EntradaFosforoAguaRequest> fosforoAgua(MotorFosforoAgua motor) {
        return new Calculo<>(
                TipoCalculoEmissao.FOSFORO_AGUA,
                EntradaFosforoAguaRequest.class,
                EntradasCalculoEmissao::fosforoAgua,
                "Preencha os dados de erosão e fósforo antes de calcular.",
                (contexto, entrada) -> motor.calcular(entrada, contexto.areaHa(), contexto.produtividadeTonHa())
        );
    }

    private Calculo<EntradaLucBrlucRequest> lucBrluc(MotorLucBrluc motor) {
        return new Calculo<>(
                TipoCalculoEmissao.LUC_BRLUC,
                EntradaLucBrlucRequest.class,
                EntradasCalculoEmissao::lucBrluc,
                "Preencha a taxa de mudança de uso da terra e seus dados de referência antes de calcular.",
                (contexto, entrada) -> motor.calcular(entrada, contexto.areaHa(), contexto.produtividadeTonHa())
        );
    }

    private Calculo<EntradaMetaisPesadosRequest> metaisPesados(MotorMetaisPesados motor) {
        return new Calculo<>(
                TipoCalculoEmissao.METAIS_PESADOS,
                EntradaMetaisPesadosRequest.class,
                EntradasCalculoEmissao::metaisPesados,
                "Preencha os teores e as quantidades necessários ao cálculo de metais pesados.",
                (contexto, entrada) -> motor.calcular(entrada, contexto.areaHa(), contexto.produtividadeTonHa())
        );
    }

    private Calculo<EntradaN2OArRequest> n2oAr(MotorN2OAr motor) {
        return new Calculo<>(
                TipoCalculoEmissao.N2O_AR,
                EntradaN2OArRequest.class,
                EntradasCalculoEmissao::n2oAr,
                "Preencha as entradas de nitrogênio e os dados necessários ao cálculo de N2O.",
                (cadastro, entrada) -> entrada.comCulturaDoTalhao(perfilFcrDoTalhao(cadastro)),
                (contexto, entrada) -> motor.calcular(entrada, contexto.areaHa(), contexto.produtividadeTonHa())
        );
    }

    private Calculo<EntradaNitrateLeachingRequest> nitrateLeaching(MotorNitrateLeaching motor) {
        return new Calculo<>(
                TipoCalculoEmissao.NITRATE_LEACHING,
                EntradaNitrateLeachingRequest.class,
                EntradasCalculoEmissao::nitrateLeaching,
                "Preencha os dados de água, solo e nitrogênio antes de calcular a lixiviação de nitrato.",
                (cadastro, entrada) -> entrada.comCulturaDoTalhao(perfilFcrDoTalhao(cadastro)),
                (contexto, entrada) -> motor.calcular(entrada, contexto.areaHa(), contexto.produtividadeTonHa())
        );
    }

    private Calculo<EntradaNo2Request> no2(MotorNo2 motor) {
        return new Calculo<>(
                TipoCalculoEmissao.NO2,
                EntradaNo2Request.class,
                EntradasCalculoEmissao::no2,
                "Preencha as fontes de nitrogênio e os dados de Amônia antes de calcular NO2.",
                (contexto, entrada) -> motor.calcular(entrada, contexto.areaHa(), contexto.produtividadeTonHa())
        );
    }

    private Calculo<EntradaPesticidasPestLciRequest> pesticidasPestLci(MotorPesticidasPestLci motor) {
        return new Calculo<>(
                TipoCalculoEmissao.PESTICIDAS_PESTLCI,
                EntradaPesticidasPestLciRequest.class,
                EntradasCalculoEmissao::pesticidasPestLci,
                "Preencha os resultados externos do PestLCI antes de continuar.",
                (contexto, entrada) -> motor.calcular(entrada, contexto.areaHa(), contexto.produtividadeTonHa())
        );
    }

    private Calculo<EntradaOperacoesAgricolasRequest> operacoesAgricolas(MotorOperacoesAgricolas motor) {
        return new Calculo<>(
                TipoCalculoEmissao.OPERACOES_AGRICOLAS,
                EntradaOperacoesAgricolasRequest.class,
                EntradasCalculoEmissao::operacoesAgricolas,
                "Preencha as operações agrícolas e os consumos de combustível antes de calcular.",
                (contexto, entrada) -> { entrada.exigirDadosExplicitos(); return motor.calcular(entrada, contexto.produtividadeTonHa()); }
        );
    }

    private Calculo<?> exigir(TipoCalculoEmissao tipo) {
        Calculo<?> calculo = calculos.get(tipo);
        if (calculo == null) {
            throw new IllegalArgumentException("Este cálculo não está disponível. Escolha uma das opções da lista de cálculos.");
        }
        return calculo;
    }

    private <E> E normalizarEntrada(Calculo<E> calculo, Object entrada, ObjectMapper objectMapper) {
        if (entrada == null) {
            throw new IllegalArgumentException("Preencha os dados do cálculo selecionado antes de continuar.");
        }
        if (calculo.entradaClass().isInstance(entrada)) {
            return calculo.entradaClass().cast(entrada);
        }
        if (entrada instanceof JsonNode jsonNode) {
            try {
                return objectMapper.treeToValue(jsonNode, calculo.entradaClass());
            } catch (JsonProcessingException exception) {
                throw new IllegalArgumentException("Não conseguimos ler os dados deste cálculo. Confira os campos e as opções selecionadas.", exception);
            }
        }
        return objectMapper.convertValue(entrada, calculo.entradaClass());
    }

    private <E> E lerEntrada(Calculo<E> calculo, String json, ObjectMapper objectMapper) {
        try {
            return objectMapper.readValue(json, calculo.entradaClass());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Nao foi possivel ler a entrada do calculo " + calculo.tipo().name() + ".", exception);
        }
    }

    private <E> EntradasCalculoEmissao toEntradas(Calculo<E> calculo, Object entrada) {
        return calculo.toEntradas().apply(calculo.entradaClass().cast(entrada));
    }

    private <E> E prepararEntrada(Calculo<E> calculo, CadastroEmissao cadastro, Object entrada) {
        return calculo.prepararEntrada().apply(cadastro, calculo.entradaClass().cast(entrada));
    }

    private PerfilFcrCultura perfilFcrDoTalhao(CadastroEmissao cadastro) {
        return cadastro.getTalhao().getCultura().getPerfilFcr();
    }

    private <E> Object calcular(Calculo<E> calculo, ContextoCalculo contexto, Object entrada) {
        return calculo.calcular().apply(contexto, calculo.entradaClass().cast(entrada));
    }

    private record Calculo<E>(
            TipoCalculoEmissao tipo,
            Class<E> entradaClass,
            Function<E, EntradasCalculoEmissao> toEntradas,
            String mensagemEntradaAusente,
            BiFunction<CadastroEmissao, E, E> prepararEntrada,
            BiFunction<ContextoCalculo, E, Object> calcular
    ) {
        private Calculo(
                TipoCalculoEmissao tipo,
                Class<E> entradaClass,
                Function<E, EntradasCalculoEmissao> toEntradas,
                String mensagemEntradaAusente,
                BiFunction<ContextoCalculo, E, Object> calcular
        ) {
            this(tipo, entradaClass, toEntradas, mensagemEntradaAusente, (cadastro, entrada) -> entrada, calcular);
        }
    }
}
