package com.agricycle.p03.trabalho;

import com.agricycle.p03.emissoes.ResultadoEmissaoProjector;
import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.emissoes.amonia.MotorAmoniaBr;
import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaResultado;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.math.BigDecimal;
import com.agricycle.p03.emissoes.no2.No2Resultado;
import com.agricycle.p03.emissoes.n2oar.N2OArResultado;
import com.agricycle.p03.emissoes.nitrateleaching.NitrateLeachingResultado;
import com.agricycle.p03.emissoes.carbonouptake.CarbonUptakeResultado;
import com.agricycle.p03.emissoes.co2fossil.Co2FossilResultado;
import com.agricycle.p03.emissoes.lucbrluc.LucBrlucResultado;
import com.agricycle.p03.emissoes.operacoesagricolas.ConsumoCombustivelOperacao;
import com.agricycle.p03.emissoes.operacoesagricolas.EmissaoOperacaoAgricola;
import com.agricycle.p03.emissoes.operacoesagricolas.OperacoesAgricolasResultado;
import com.agricycle.p03.emissoes.operacoesagricolas.OrigemOperacaoAgricola;
import com.agricycle.p03.emissoes.operacoesagricolas.TipoCombustivelOperacao;
import java.util.*;

/** Projeção pura dos dados catalogados para o contrato de Snapshot e fluxo do Ciclo. */
@Component
class ResultadosCicloProjector {
    private static final String MAPEAMENTO = "amonia-nh3-ar-v1";
    private final ObjectMapper json;
    private final ResultadoEmissaoProjector comum;
    private final ReconciliacaoComposicoesCiclo reconciliacao;
    ResultadosCicloProjector(ObjectMapper json, ResultadoEmissaoProjector comum, ReconciliacaoComposicoesCiclo reconciliacao) {
        this.json = json; this.comum = comum; this.reconciliacao = reconciliacao;
    }

    private <T> T resultado(JsonNode snapshot, Class<T> tipo) {
        return snapshot != null && "ATUAL".equals(snapshot.path("situacao").asText()) && snapshot.hasNonNull("resultado")
                ? json.convertValue(snapshot.path("resultado"), tipo) : null;
    }
    ObjectNode composicoesAtuais(CiclosService.Ciclo ciclo, Map<String, JsonNode> parcelas) {
        var biomassa = parcelas.get("BIOMASSA_QUEIMADA");
        if (biomassa == null) return null;
        var no2 = parcelas.get("NO2"); var n2o = parcelas.get("N2O_AR");
        return composicoesLegadas(ciclo, resultado(no2, No2Resultado.class), idDoSnapshot(no2),
                resultado(n2o, N2OArResultado.class), idDoSnapshot(n2o), resultado(biomassa, BiomassaQueimadaResultado.class),
                idDoSnapshot(biomassa), (ObjectNode) biomassa.path("adaptacao"));
    }
    private UUID idDoSnapshot(JsonNode snapshot) { return snapshot == null ? null : UUID.fromString(snapshot.path("id").asText()); }

    /** Projeta qualquer motor integrado sem perder a entrada canônica nem a proveniência. */
    ObjectNode snapshotMotor(UUID snapshotId, UUID loteId, UUID autorId, Instant instante, CiclosService.Ciclo ciclo,
                             InventariosService.Revisao revisao, String motor, String versaoMotor,
                             ObjectNode adaptacao, Object resultado, String erro, JsonNode dependencias,
                             List<ObjectNode> subexecucoes) {
        ObjectNode snapshot = json.createObjectNode()
                .put("id", snapshotId.toString()).put("loteId", loteId.toString()).put("motor", motor)
                .put("versaoMotor", versaoMotor).put("situacao", resultado == null || erro != null ? "COM_ERRO" : "ATUAL")
                .put("autorId", autorId.toString()).put("instante", instante.toString());
        snapshot.set("documento", json.valueToTree(ciclo.documento()));
        snapshot.set("contextoRevisao", revisao.contexto());
        if (adaptacao != null) {
            snapshot.set("adaptacao", adaptacao);
            if (adaptacao.has("origensAplicacoes")) snapshot.set("origens", adaptacao.path("origensAplicacoes"));
            if (adaptacao.has("origensAmbientais")) snapshot.set("origensAmbientais", adaptacao.path("origensAmbientais"));
            if (adaptacao.has("origensQueima")) snapshot.set("origensQueima", adaptacao.path("origensQueima"));
        }
        if (dependencias != null) snapshot.set("dependencias", dependencias);
        ArrayNode normalizadas = snapshot.putArray("aplicacoesNormalizadas");
        if (adaptacao != null && adaptacao.has("origensAplicacoes") && adaptacao.path("origensAplicacoes").isArray())
            normalizadas.addAll((ArrayNode) adaptacao.path("origensAplicacoes"));
        ArrayNode execucoes = snapshot.putArray("subexecucoes");
        if (subexecucoes != null) subexecucoes.forEach(execucoes::add);
        if (resultado == null || erro != null) snapshot.putObject("erro").put("codigo", "ERRO_DETERMINISTICO_MOTOR").put("mensagem", erro);
        if (resultado != null) {
            snapshot.set("resultado", json.valueToTree(resultado));
            JsonNode detalhes = snapshot.path("resultado").path("detalhes");
            if (!detalhes.isMissingNode()) snapshot.set("detalhes", detalhes);
        }
        return snapshot;
    }

    /** A projeção conhece a cardinalidade e a semântica de cada resultado integrado. */
    List<ObjectNode> contribuicoes(UUID id, CiclosService.Ciclo ciclo, InventariosService.Revisao revisao,
                                  String motor, String versao, ObjectNode adaptacao, Object resultado,
                                  List<ObjectNode> subexecucoes) {
        return switch (MotorCiclo.valueOf(motor)) {
            case PESTICIDAS_PESTLCI -> contribuicoesPestLci(id, ciclo, revisao, (JsonNode) resultado);
            case METAIS_PESADOS -> contribuicoesMetais(id, ciclo, revisao, versao, adaptacao.path("anoReferencia").asText(), (JsonNode) resultado);
            case BIOMASSA_QUEIMADA -> contribuicoesBiomassa(id, ciclo, revisao, motor, versao, (BiomassaQueimadaResultado) resultado);
            case OPERACOES_AGRICOLAS -> contribuicoesOperacoes(id, ciclo, revisao, versao, (OperacoesAgricolasResultado) resultado, adaptacao);
            default -> List.of(contribuicaoMotor(id, ciclo, revisao, motor, versao, resultado, subexecucoes));
        };
    }

    ObjectNode contribuicaoMotor(UUID id, CiclosService.Ciclo ciclo, InventariosService.Revisao revisao,
            String motor, String versao, Object resultado, List<ObjectNode> subexecucoes) {
        BigDecimal quantidade;
        String especie, compartimento, base, adaptacao;
        String tipo = "EMISSAO", direcao = "SAIDA", mapeamento = "ciclo-nitrogenio-fluxo-v1";
        String codigoFluxo = null;
        if (resultado instanceof No2Resultado no2) {
            quantidade = no2.emissaoNo2KgTalhao(); especie = "NO2"; compartimento = "AR"; base = "CICLO"; adaptacao = AdaptadorNo2Ciclo.VERSAO;
        } else if (resultado instanceof N2OArResultado n2o) {
            quantidade = n2o.n2oTotalKg(); especie = "N2O"; compartimento = "AR"; base = "ANUAL"; adaptacao = AdaptadorNitrogenioCiclo.VERSAO;
        } else if (resultado instanceof NitrateLeachingResultado nitrate) {
            quantidade = subexecucoes.isEmpty() ? nitrate.nitratoLciKgNo3HaAno().multiply(nitrate.hectaresTalhao())
                    : subexecucoes.stream().map(s -> s.path("resultado").path("nitratoLciKgNo3HaAno").decimalValue().multiply(s.path("adaptacao").path("areaHa").decimalValue())).reduce(BigDecimal.ZERO, BigDecimal::add);
            especie = "NO3"; compartimento = "AGUA"; base = "ANUAL"; adaptacao = AdaptadorNitrogenioCiclo.VERSAO;
        } else if (resultado instanceof CarbonUptakeResultado carbon) {
            quantidade = carbon.co2CapturadoKgTalhao(); especie = "CO2"; compartimento = "AR"; base = "CICLO";
            adaptacao = AdaptadorCarbonUptakeCiclo.VERSAO; tipo = "REMOCAO"; direcao = "REMOCAO_DO_AR";
            codigoFluxo = AdaptadorCarbonUptakeCiclo.CODIGO_FLUXO; mapeamento = "ciclo-carbono-fluxo-v1";
        } else if (resultado instanceof Co2FossilResultado fossil) {
            quantidade = fossil.co2FossilKg(); especie = "CO2"; compartimento = "AR"; base = "CICLO";
            adaptacao = AdaptadorCo2FossilCiclo.VERSAO; mapeamento = "ciclo-carbono-fluxo-v1";
        } else if (resultado instanceof LucBrlucResultado luc) {
            quantidade = luc.co2LucKgTalhaoAno(); especie = "CO2"; compartimento = "AR"; base = "ANUAL";
            adaptacao = AdaptadorLucBrlucCiclo.VERSAO; mapeamento = "ciclo-carbono-fluxo-v1";
        } else if (resultado instanceof com.agricycle.p03.emissoes.fosforoagua.FosforoAguaResultado fosforo) {
            return contribuicaoMotor(id, ciclo, revisao, motor, versao, AdaptadorErosaoCiclo.VERSAO,
                    "P_AGUA_SUPERFICIAL", "P", fosforo.fosforoAguaKgPTalhaoAno(), "kg", "ANUAL", area(ciclo), producao(ciclo),
                    "AGUA", "SUPERFICIAL", "EMISSAO", "SAIDA", "ciclo-erosao-fluxo-v1");
        } else throw new IllegalStateException("Resultado sem mapeamento: " + motor);
        var producao = ciclo.documento().producaoTotal();
        BigDecimal toneladas = new BigDecimal(producao.valor());
        if ("kg".equals(producao.unidade())) toneladas = toneladas.movePointLeft(3);
        return contribuicaoMotor(id, ciclo, revisao, motor, versao, adaptacao, codigoFluxo == null ? especie + "_" + compartimento : codigoFluxo,
                especie, quantidade, "kg", base, new BigDecimal(ciclo.documento().area().valor()), toneladas, compartimento,
                "NAO_ESPECIFICADO", tipo, direcao, mapeamento);
    }
    /** Contribuição canônica com compartimento explícito (por exemplo, NO3 em água). */
    ObjectNode contribuicaoMotor(UUID snapshotId, CiclosService.Ciclo ciclo, InventariosService.Revisao revisao,
                                 String motor, String versaoMotor, String versaoAdaptador, String codigoFluxo,
                                 String substancia, java.math.BigDecimal quantidade, String unidade, String baseTemporal,
                                 java.math.BigDecimal area, java.math.BigDecimal producao,
                                 String compartimento, String subcompartimento) {
        return contribuicaoMotor(snapshotId, ciclo, revisao, motor, versaoMotor, versaoAdaptador, codigoFluxo,
                substancia, quantidade, unidade, baseTemporal, area, producao, compartimento, subcompartimento,
                "EMISSAO", "SAIDA", "ciclo-nitrogenio-fluxo-v1");
    }

    List<ObjectNode> contribuicoesBiomassa(UUID snapshotId, CiclosService.Ciclo ciclo, InventariosService.Revisao revisao,
                                           String motor, String versao, BiomassaQueimadaResultado resultado) {
        var emissoes = resultado.emissoes();
        var fluxos = List.of(
                new FluxoBiomassa("CO2_BIOMASSA_AR", "CO2", emissoes.co2BiogenicoKg()),
                new FluxoBiomassa("CO_BIOMASSA_AR", "CO", emissoes.coKg()),
                new FluxoBiomassa("CH4_BIOMASSA_AR", "CH4", emissoes.ch4Kg()),
                new FluxoBiomassa("N2O_BIOMASSA_AR", "N2O", emissoes.n2oKg()),
                new FluxoBiomassa("NOX_BIOMASSA_AR", "NOx", emissoes.noxKg()));
        return fluxos.stream().map(fluxo -> contribuicaoMotor(snapshotId, ciclo, revisao, motor, versao,
                AdaptadorBiomassaQueimadaCiclo.VERSAO, fluxo.codigo(), fluxo.substancia(), fluxo.quantidade(),
                "kg", "EVENTO", area(ciclo), producao(ciclo), "AR", "NAO_ESPECIFICADO", "EMISSAO", "SAIDA",
                AdaptadorBiomassaQueimadaCiclo.VERSAO_MAPEAMENTO)).toList();
    }

    private List<ObjectNode> contribuicoesMetais(UUID snapshotId, CiclosService.Ciclo ciclo, InventariosService.Revisao revisao,
                                                 String versao, String anoReferencia, JsonNode resultado) {
        List<ObjectNode> fluxos = new ArrayList<>();
        for (String metal : ExecucaoMetaisCiclo.METAIS) {
            String substancia = metal.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + metal.substring(1);
            for (String compartimento : List.of("AGUA", "SOLO")) {
                String campo = "AGUA".equals(compartimento) ? "erosaoAguaSuperficialKgTalhaoAno" : "soloAgricolaKgTalhaoAno";
                String sub = "AGUA".equals(compartimento) ? "SUPERFICIAL" : "AGRICOLA";
                BigDecimal quantidade = resultado.path(campo).path(metal).decimalValue();
                if (quantidade.signum() < 0) throw new IllegalStateException("Este saldo ficou negativo e não entra nos totais. Confira os dados e o motivo apresentado no cálculo.");
                var fluxo = contribuicaoMotor(snapshotId, ciclo, revisao, "METAIS_PESADOS", versao, AdaptadorMetaisCiclo.VERSAO,
                        metal.toUpperCase(java.util.Locale.ROOT) + "_" + compartimento + "_" + sub, substancia, quantidade, "kg", "ANUAL",
                        area(ciclo), producao(ciclo), compartimento, sub, "EMISSAO", "SAIDA", "ciclo-metais-fluxo-v1");
                // O ano civil já é dado pelas datas, inclusive nas contribuições históricas.
                if (anoReferencia.contains("/")) fluxo.put("anoReferencia", anoReferencia);
                fluxos.add(fluxo);
            }
        }
        return fluxos;
    }

    /** Projeta consumo e emissões de operações sem misturá-los com os demais motores. */
    List<ObjectNode> contribuicoesOperacoes(UUID snapshotId, CiclosService.Ciclo ciclo, InventariosService.Revisao revisao,
                                             String versao, OperacoesAgricolasResultado resultado, ObjectNode adaptacao) {
        List<ObjectNode> fluxos = new ArrayList<>();
        BigDecimal area = area(ciclo);
        BigDecimal producao = producao(ciclo);
        List<ObjectNode> origens = origens(adaptacao);
        Map<String, Integer> ocorrenciasConsumo = new HashMap<>();
        Map<String, Integer> ocorrencias = new HashMap<>();
        for (ConsumoCombustivelOperacao consumo : resultado.consumos()) {
            List<ObjectNode> origem = origemConsumo(consumo, origens, adaptacao, ocorrenciasConsumo);
            ObjectNode diesel = contribuicaoMotor(snapshotId, ciclo, revisao, "OPERACOES_AGRICOLAS", versao,
                    AdaptadorOperacoesCiclo.VERSAO, codigoConsumo(consumo.tierOrigem(), "DIESEL"), "DIESEL",
                    consumo.dieselKgHa().multiply(area), "kg", "CICLO", area, producao, "TECNOSFERA", "COMBUSTIVEL");
            enriquecerOperacao(diesel, consumo, "DIESEL", origem);
            registrarRegraAlocacao(diesel, adaptacao);
            fluxos.add(diesel);
            ObjectNode biodiesel = contribuicaoMotor(snapshotId, ciclo, revisao, "OPERACOES_AGRICOLAS", versao,
                    AdaptadorOperacoesCiclo.VERSAO, codigoConsumo(consumo.tierOrigem(), "BIODIESEL"), "BIODIESEL",
                    consumo.biodieselKgHa().multiply(area), "kg", "CICLO", area, producao, "TECNOSFERA", "COMBUSTIVEL");
            enriquecerOperacao(biodiesel, consumo, "BIODIESEL", origem);
            registrarRegraAlocacao(biodiesel, adaptacao);
            fluxos.add(biodiesel);
        }
        for (EmissaoOperacaoAgricola emissao : resultado.emissoes()) {
            List<ObjectNode> origem = origemEmissao(emissao, origens, adaptacao, ocorrencias);
            String tier = emissao.tierOrigem().name();
            String combustivel = emissao.tipoCombustivel().name();
            String codigo = "OPERACOES_" + tier + "_" + combustivel + "_" + emissao.poluente().name();
            ObjectNode fluxo = contribuicaoMotor(snapshotId, ciclo, revisao, "OPERACOES_AGRICOLAS", versao,
                    AdaptadorOperacoesCiclo.VERSAO, codigo, emissao.poluente().name(), emissao.emissaoKgHa().multiply(area),
                    "kg", "CICLO", area, producao, "AR", "OPERACAO");
            enriquecerOperacao(fluxo, emissao, origem);
            registrarRegraAlocacao(fluxo, adaptacao);
            fluxos.add(fluxo);
        }
        return fluxos;
    }

    private String codigoConsumo(OrigemOperacaoAgricola tier, String combustivel) {
        return "OPERACOES_" + tier.name() + "_" + combustivel + "_CONSUMO";
    }

    private List<ObjectNode> origens(ObjectNode adaptacao) {
        List<ObjectNode> resultado = new ArrayList<>();
        if (adaptacao == null || !adaptacao.path("origensOperacoes").isArray()) return resultado;
        for (JsonNode origem : adaptacao.path("origensOperacoes")) resultado.add((ObjectNode) origem);
        return resultado;
    }

    private List<ObjectNode> origensTier(List<ObjectNode> origens, String tier) {
        return origens.stream().filter(origem -> tier.equals(origem.path("tier").asText())).toList();
    }

    private List<ObjectNode> origemConsumo(ConsumoCombustivelOperacao consumo, List<ObjectNode> origens,
                                           ObjectNode adaptacao, Map<String, Integer> ocorrencias) {
        if (consumo.tierOrigem() == OrigemOperacaoAgricola.RESUMIDO) {
            JsonNode resumo = adaptacao == null ? null : adaptacao.path("resumo");
            return resumo != null && resumo.isObject() ? List.of((ObjectNode) resumo) : List.of();
        }
        List<ObjectNode> candidatos = origensTier(origens, consumo.tierOrigem().name());
        String chave = consumo.tierOrigem().name();
        int ordinal = ocorrencias.getOrDefault(chave, 0);
        ocorrencias.put(chave, ordinal + 1);
        return ordinal < candidatos.size() ? List.of(candidatos.get(ordinal)) : List.of();
    }

    private List<ObjectNode> origemEmissao(EmissaoOperacaoAgricola emissao, List<ObjectNode> origens,
                                           ObjectNode adaptacao, Map<String, Integer> ocorrencias) {
        if (emissao.tierOrigem() == OrigemOperacaoAgricola.RESUMIDO) {
            JsonNode resumo = adaptacao == null ? null : adaptacao.path("resumo");
            return resumo != null && resumo.isObject() ? List.of((ObjectNode) resumo) : List.of();
        }
        List<ObjectNode> candidatos = origensTier(origens, emissao.tierOrigem().name());
        if (emissao.tierOrigem() == OrigemOperacaoAgricola.TIER_2) return candidatos;
        String chave = emissao.tierOrigem().name();
        int vistos = ocorrencias.getOrDefault(chave, 0);
        int ordinal = vistos / com.agricycle.p03.emissoes.operacoesagricolas.CatalogoFatoresEmissaoOperacao.todos().size();
        ocorrencias.put(chave, vistos + 1);
        return ordinal < candidatos.size() ? List.of(candidatos.get(ordinal)) : List.of();
    }

    private void registrarRegraAlocacao(ObjectNode fluxo, ObjectNode adaptacao) {
        String modo = adaptacao == null ? "SIMPLES" : adaptacao.path("modoAlocacao").asText("SIMPLES");
        switch (modo) {
            case "MANUAL" -> fluxo.put("alocacao", "MANUAL").put("regraAlocacao", "FATOR_MANUAL");
            case "AVANCADA" -> fluxo.put("alocacao", "AVANCADA").put("regraAlocacao", "CALCULADORA_ALOCACAO_CULTURAS");
            default -> fluxo.put("alocacao", "INTEGRAL").put("regraAlocacao", "SIMPLES_FATOR_1");
        }
    }

    private void enriquecerOperacao(ObjectNode fluxo, ConsumoCombustivelOperacao consumo, String combustivel,
                                    List<ObjectNode> origens) {
        fluxo.put("tierOrigem", consumo.tierOrigem().name()).put("tipoCombustivel", combustivel)
                .put("operacao", consumo.operacao()).put("tipo", "CONSUMO").put("direcao", "ENTRADA")
                .put("versaoMapeamento", AdaptadorOperacoesCiclo.MAPEAMENTO);
        adicionarFontes(fluxo, origens);
    }

    private void enriquecerOperacao(ObjectNode fluxo, EmissaoOperacaoAgricola emissao, List<ObjectNode> origens) {
        fluxo.put("tierOrigem", emissao.tierOrigem().name()).put("tipoCombustivel", emissao.tipoCombustivel().name())
                .put("operacao", emissao.operacaoOuCombustivel()).put("poluente", emissao.poluente().name())
                .put("versaoMapeamento", AdaptadorOperacoesCiclo.MAPEAMENTO);
        adicionarFontes(fluxo, origens);
    }

    private void adicionarFontes(ObjectNode fluxo, List<ObjectNode> origens) {
        ArrayNode fontes = fluxo.putArray("fontesOperacao");
        for (ObjectNode origem : origens) {
            ObjectNode fonte = fontes.addObject().put("id", origem.path("id").asText()).put("fonte", origem.path("fonte").asText());
            if (origem.has("nomeOperacao")) fonte.put("nomeOperacao", origem.path("nomeOperacao").asText());
            if (origem.has("tier")) fonte.put("tier", origem.path("tier").asText());
        }
        if (origens.size() == 1) {
            fluxo.put("operacaoId", origens.get(0).path("id").asText());
            fluxo.put("fonteOperacao", origens.get(0).path("fonte").asText());
        }
    }

    private record FluxoBiomassa(String codigo, String substancia, BigDecimal quantidade) { }

    ObjectNode composicoesLegadas(CiclosService.Ciclo ciclo, Object resultadoNo2, UUID snapshotNo2, Object resultadoN2o, UUID snapshotN2o,
                                  BiomassaQueimadaResultado biomassa, UUID snapshotBiomassa, ObjectNode adaptacaoQueima) {
        ObjectNode composicoes = json.createObjectNode().put("versao", "composicoes-legadas-v2")
                .put("papel", "PROJECAO_LEGADA").put("regraNoX", "NOx permanece distinto de NO2");
        List<ObjectNode> d798 = new ArrayList<>();
        if (resultadoNo2 instanceof No2Resultado no2)
            d798.add(componente("NO2", "NO2", no2.emissaoNo2KgHa(), "CICLO", "D54", "NO2_AR", "kg/ha", snapshotNo2));
        if (biomassa != null)
            d798.add(componente("BIOMASSA_QUEIMADA", "NOx", biomassa.emissoes().noxKg(), "EVENTO", "G216", "NOX_BIOMASSA_AR", snapshotBiomassa));
        List<ObjectNode> d797 = new ArrayList<>();
        if (resultadoN2o instanceof N2OArResultado n2o) {
            ObjectNode n2oComponente = componente("N2O_AR", "N2O", n2o.n2oTotalKg(), "ANUAL", "E96+E153", "N2O_AR", snapshotN2o);
            n2oComponente.put("formulaInterna", "E96 + E153");
            ArrayNode internos = n2oComponente.putArray("componentesInternos");
            internos.add(componente("N2O_AR_DIRETO", "N2O", n2o.n2oDiretoKg(), "ANUAL", "E96", "N2O_AR_DIRETO", snapshotN2o));
            internos.add(componente("N2O_AR_INDIRETO", "N2O", n2o.n2oIndiretoKg(), "ANUAL", "E153", "N2O_AR_INDIRETO", snapshotN2o));
            d797.add(n2oComponente);
        }
        if (biomassa != null)
            d797.add(componente("BIOMASSA_QUEIMADA", "N2O", biomassa.emissoes().n2oKg(), "EVENTO", "G215", "N2O_BIOMASSA_AR", snapshotBiomassa));
        ObjectNode nox = composicao("NO2 + NOx", d798);
        nox.set("reconciliacao", reconciliacao.nox(ciclo, resultadoNo2 instanceof No2Resultado no2 ? no2 : null,
                snapshotNo2, biomassa, snapshotBiomassa, adaptacaoQueima));
        composicoes.set("D798", nox);
        ObjectNode n2o = composicao("N2O + biomassa", d797);
        n2o.set("reconciliacao", reconciliacao.n2o(ciclo, resultadoN2o instanceof N2OArResultado nitrogenio ? nitrogenio : null,
                snapshotN2o, biomassa, snapshotBiomassa, adaptacaoQueima));
        composicoes.set("D797", n2o);
        return composicoes;
    }

    private ObjectNode componente(String motor, String substancia, BigDecimal quantidade, String baseTemporal,
                                  String campoOrigem, String codigoFluxo, UUID snapshotId) {
        return componente(motor, substancia, quantidade, baseTemporal, campoOrigem, codigoFluxo, "kg", snapshotId);
    }

    private ObjectNode componente(String motor, String substancia, BigDecimal quantidade, String baseTemporal,
                                  String campoOrigem, String codigoFluxo, String unidade, UUID snapshotId) {
        return json.createObjectNode().put("motor", motor).put("substancia", substancia).put("quantidadeFonte", quantidade)
                .put("unidade", unidade).put("baseTemporal", baseTemporal).put("campoOrigem", campoOrigem)
                .put("codigoFluxo", codigoFluxo).put("papel", "PROJECAO_LEGADA")
                .set("snapshotId", snapshotId == null ? com.fasterxml.jackson.databind.node.NullNode.getInstance() : json.getNodeFactory().textNode(snapshotId.toString()));
    }

    private ObjectNode composicao(String regra, List<ObjectNode> componentes) {
        ObjectNode resultado = json.createObjectNode().put("regra", regra)
                .put("situacao", componentes.size() >= 2 ? "ATUAL" : "PENDENTE")
                .put("componentesObrigatorios", 2);
        ArrayNode itens = resultado.putArray("componentes"); componentes.forEach(itens::add);
        if (componentes.size() >= 2) {
            boolean mesmaUnidade = componentes.stream().map(n -> n.path("unidade").asText()).distinct().count() == 1;
            boolean mesmaBaseTemporal = componentes.stream().map(n -> n.path("baseTemporal").asText()).distinct().count() == 1;
            resultado.put("somaNumericaLegada", componentes.stream()
                            .map(n -> n.path("quantidadeFonte").decimalValue()).reduce(BigDecimal.ZERO, BigDecimal::add))
                    .put("unidadeSoma", "BASES_DISTINTAS")
                    .put("validacao", "DIAGNOSTICO_LEGADO");
            String alerta = !mesmaUnidade
                    ? "Este total da referência original reúne unidades diferentes. Ele serve apenas para consulta e não deve ser somado aos resultados validados."
                    : !mesmaBaseTemporal
                    ? "Este total da referência original reúne períodos de cálculo diferentes. Ele serve apenas para consulta e não deve ser somado aos resultados validados."
                    : "Este total reproduz a referência original para conferência. Ele não é um resultado adicional e não deve ser contado novamente nos totais.";
            resultado.put("alerta", alerta);
        } else {
            resultado.put("validacao", "PENDENTE_COMPONENTE_OBRIGATORIO");
        }
        return resultado;
    }

    private BigDecimal area(CiclosService.Ciclo ciclo) { return new BigDecimal(ciclo.documento().area().valor()); }
    private BigDecimal producao(CiclosService.Ciclo ciclo) {
        BigDecimal valor = new BigDecimal(ciclo.documento().producaoTotal().valor());
        return "kg".equals(ciclo.documento().producaoTotal().unidade()) ? valor.movePointLeft(3) : valor;
    }

    List<ObjectNode> contribuicoesPestLci(UUID snapshotId, CiclosService.Ciclo ciclo, InventariosService.Revisao revisao, JsonNode resultado) {
        List<ObjectNode> contribuicoes = new java.util.ArrayList<>();
        for (var aplicacao : resultado.path("aplicacoes")) {
            contribuicoes.add(contribuicaoPestLci(snapshotId, ciclo, revisao, aplicacao, aplicacao.path("ar"), "AR", "AR", "NAO_ESPECIFICADO"));
            for (var destino : aplicacao.path("destinos")) {
                String nome = destino.path("destinoPretendido").asText();
                String compartimento = "SURFACE_WATER".equals(nome) ? "AGUA" : "SOLO";
                String subcompartimento = switch (nome) {
                    case "FIELD_SOIL_SURFACE" -> "AGRICOLA";
                    case "NATURAL_SOIL" -> "NATURAL";
                    case "SURFACE_WATER" -> "SUPERFICIAL";
                    default -> throw new IllegalArgumentException("Destino PestLCI desconhecido: " + nome);
                };
                contribuicoes.add(contribuicaoPestLci(snapshotId, ciclo, revisao, aplicacao, destino, nome, compartimento, subcompartimento));
            }
        }
        return contribuicoes;
    }

    private ObjectNode contribuicaoPestLci(UUID snapshotId, CiclosService.Ciclo ciclo, InventariosService.Revisao revisao,
                                          JsonNode aplicacao, JsonNode valor, String destino, String compartimento, String subcompartimento) {
        var contribuicao = contribuicaoMotor(snapshotId, ciclo, revisao, ExecucaoPestLciCiclo.MOTOR, ExecucaoPestLciCiclo.VERSAO,
                    ExecucaoPestLciCiclo.VERSAO, "PESTLCI_" + destino + "_" + aplicacao.path("registroId").asText(), aplicacao.path("substancia").asText(),
                    valor.path("quantidadeKg").decimalValue(), "kg", "CICLO", aplicacao.path("areaHa").decimalValue(),
                    aplicacao.path("producaoRealTon").isNumber() ? aplicacao.path("producaoRealTon").decimalValue() : null,
                    compartimento, subcompartimento, "EMISSAO", "SAIDA", ExecucaoPestLciCiclo.MAPEAMENTO);
        for (String campo : List.of("aplicacaoId", "registroId", "etapaId", "talhaoId", "produto", "cas", "fonte", "versao"))
            if (aplicacao.has(campo)) contribuicao.set(campo, aplicacao.get(campo));
        contribuicao.put("origemValor", valor.path("origemValor").asText());
        contribuicao.put("origemContribuicao", "RESULTADO_EXTERNO_DECLARADO");
        for (String campo : List.of("fator", "fatorIdentificado", "colunaResolvida", "indiceBusca", "celulaFormula"))
            if (valor.has(campo)) contribuicao.set(campo, valor.get(campo));
        return contribuicao;
    }

    private ObjectNode contribuicaoMotor(UUID snapshotId, CiclosService.Ciclo ciclo, InventariosService.Revisao revisao,
                                         String motor, String versaoMotor, String versaoAdaptador, String codigoFluxo,
                                         String substancia, java.math.BigDecimal quantidade, String unidade, String baseTemporal,
                                         java.math.BigDecimal area, java.math.BigDecimal producao,
                                         String compartimento, String subcompartimento, String tipo, String direcao,
                                         String versaoMapeamento) {
        return json.createObjectNode().put("id", UUID.randomUUID().toString()).put("snapshotId", snapshotId.toString())
                .put("cicloId", ciclo.id().toString()).put("motor", motor).put("versaoMotor", versaoMotor)
                .put("versaoAdaptador", versaoAdaptador).put("versaoMapeamento", versaoMapeamento)
                .put("codigoFluxo", codigoFluxo).put("versaoSemantica", "1").put("tipo", tipo)
                .put("substancia", substancia).put("regiao", revisao.contexto().path("fazenda").path("regiao").path("id").asText())
                .put("compartimento", compartimento).put("subcompartimento", subcompartimento).put("direcao", direcao)
                .put("quantidadeAbsoluta", quantidade).put("unidade", unidade).put("baseTemporal", baseTemporal)
                .put("dataInicial", ciclo.documento().dataInicial()).put("dataFinal", ciclo.documento().dataFinal())
                .put("areaAtividadeHa", area).put("producaoRealTon", producao).put("produtoReferencia", ciclo.documento().culturaCodigo())
                .put("alocacao", "INTEGRAL").put("natureza", "CALCULADA").put("papel", "CANONICA").put("mapeamento", "VALIDADO");
    }

    ObjectNode snapshot(UUID snapshotId, UUID loteId, UUID autorId, Instant instante, CiclosService.Ciclo ciclo,
                        InventariosService.Revisao revisao, AdaptadorAmoniaCiclo.Adaptacao adaptacao, AmoniaResultado resultado, String erro,
                        List<ExecucaoAmoniaCiclo.Subexecucao> execucoes) {
            var snapshot = json.createObjectNode().put("id", snapshotId.toString()).put("loteId", loteId.toString()).put("motor", "AMONIA")
                    .put("versaoMotor", MotorAmoniaBr.VERSAO).put("situacao", resultado == null ? "COM_ERRO" : "ATUAL").put("autorId", autorId.toString()).put("instante", instante.toString());
            snapshot.set("documento", json.valueToTree(ciclo.documento())); snapshot.set("contextoRevisao", revisao.contexto());
            snapshot.set("adaptacao", json.valueToTree(adaptacao));
            if (resultado == null) snapshot.putObject("erro").put("codigo", "ERRO_DETERMINISTICO_MOTOR").put("mensagem", erro);
            else { var dados = comum.dados(com.agricycle.p03.emissoes.TipoCalculoEmissao.AMONIA_BR, resultado); snapshot.put("versaoMotor", dados.versaoMotor()); snapshot.set("resultado", dados.resultado()); }
            var normalizadas = snapshot.putArray("aplicacoesNormalizadas");
            var subexecucoes = snapshot.putArray("subexecucoes");
            for (var execucao : execucoes) {
                ObjectNode subexecucao = json.valueToTree(execucao);
                var aplicacoes = normalizar(execucao);
                subexecucao.set("aplicacoesNormalizadas", aplicacoes);
                subexecucoes.add(subexecucao);
                if (resultado != null) normalizadas.addAll(aplicacoes);
            }
        return snapshot;
    }

    private com.fasterxml.jackson.databind.node.ArrayNode normalizar(ExecucaoAmoniaCiclo.Subexecucao execucao) {
            var normalizadas = json.createArrayNode();
            var resultado = execucao.resultado();
            var adaptacao = execucao.adaptacao();
            Map<String, Integer> posicoes = new HashMap<>();
            for (var detalhe : resultado == null ? List.<com.agricycle.p03.emissoes.amonia.DetalheCalculoAmonia>of() : resultado.detalhes()) {
                String tipo = switch (detalhe.componente()) { case "fertilizante_mineral" -> "MINERAL"; case "manure" -> "ESTERCO"; case "vinhaca" -> "VINHACA"; default -> throw new IllegalStateException("Componente de Amônia desconhecido"); };
                var origens = adaptacao.aplicacoes().stream().filter(a -> tipo.equals(a.tipo())).toList();
                int indice = posicoes.getOrDefault(tipo, 0); posicoes.put(tipo, indice + 1);
                ObjectNode item = json.valueToTree(origens.get(indice));
                item.set("valores", json.valueToTree(detalhe.valores())); item.put("emissaoKgNh3Ha", detalhe.emissaoKgNh3Ha());
                if (execucao.talhaoId() != null) item.put("talhaoId", execucao.talhaoId().toString());
                item.put("areaAtividadeHa", adaptacao.areaHa());
                item.put("baseTerritorial", execucao.talhaoId() == null ? "POR_HECTARE_DO_CICLO" : "POR_HECTARE_DO_RECORTE").put("papel", "DIAGNOSTICO");
                normalizadas.add(item);
            }
        return normalizadas;
    }
    ObjectNode contribuicao(UUID snapshotId, CiclosService.Ciclo ciclo, InventariosService.Revisao revisao,
                                    AdaptadorAmoniaCiclo.Adaptacao adaptacao, java.math.BigDecimal total) {
        var fluxo = json.createObjectNode().put("id", UUID.randomUUID().toString()).put("snapshotId", snapshotId.toString()).put("cicloId", ciclo.id().toString())
                .put("motor", "AMONIA").put("versaoAdaptador", AdaptadorAmoniaCiclo.VERSAO).put("versaoMapeamento", MAPEAMENTO)
                .put("codigoFluxo", "NH3_AR").put("versaoSemantica", "1").put("tipo", "EMISSAO").put("substancia", "NH3")
                .put("regiao", revisao.contexto().path("fazenda").path("regiao").path("id").asText()).put("compartimento", "AR")
                .put("subcompartimento", "NAO_ESPECIFICADO").put("direcao", "SAIDA").put("quantidadeAbsoluta", total).put("unidade", "kg")
                .put("baseTemporal", "CICLO").put("dataInicial", ciclo.documento().dataInicial()).put("dataFinal", ciclo.documento().dataFinal())
                .put("areaAtividadeHa", adaptacao.areaHa()).put("producaoRealTon", adaptacao.producaoTon()).put("produtoReferencia", ciclo.documento().culturaCodigo())
                .put("alocacao", "INTEGRAL").put("natureza", "CALCULADA").put("papel", "CANONICA").put("mapeamento", "VALIDADO");
        return fluxo;
    }

}
