package com.agricycle.p03.trabalho;

import com.agricycle.p03.emissoes.ResultadoEmissaoProjector;
import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.emissoes.amonia.MotorAmoniaBr;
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
import java.util.*;

/** Projeção pura dos dados catalogados para o contrato de Snapshot e fluxo do Ciclo. */
@Component
class ResultadosCicloProjector {
    private static final String MAPEAMENTO = "amonia-nh3-ar-v1";
    private final ObjectMapper json;
    private final ResultadoEmissaoProjector comum;
    ResultadosCicloProjector(ObjectMapper json, ResultadoEmissaoProjector comum) { this.json = json; this.comum = comum; }

    /** Projeta qualquer motor integrado sem perder a entrada canônica nem a proveniência. */
    ObjectNode snapshotMotor(UUID snapshotId, UUID loteId, UUID autorId, Instant instante, CiclosService.Ciclo ciclo,
                             InventariosService.Revisao revisao, String motor, String versaoMotor,
                             ObjectNode adaptacao, Object resultado, String erro, JsonNode dependencias,
                             List<ObjectNode> subexecucoes) {
        ObjectNode snapshot = json.createObjectNode()
                .put("id", snapshotId.toString()).put("loteId", loteId.toString()).put("motor", motor)
                .put("versaoMotor", versaoMotor).put("situacao", resultado == null ? "COM_ERRO" : "ATUAL")
                .put("autorId", autorId.toString()).put("instante", instante.toString());
        snapshot.set("documento", json.valueToTree(ciclo.documento()));
        snapshot.set("contextoRevisao", revisao.contexto());
        if (adaptacao != null) {
            snapshot.set("adaptacao", adaptacao);
            if (adaptacao.has("origensAplicacoes")) snapshot.set("origens", adaptacao.path("origensAplicacoes"));
            if (adaptacao.has("origensAmbientais")) snapshot.set("origensAmbientais", adaptacao.path("origensAmbientais"));
        }
        if (dependencias != null) snapshot.set("dependencias", dependencias);
        ArrayNode normalizadas = snapshot.putArray("aplicacoesNormalizadas");
        if (adaptacao != null && adaptacao.has("origensAplicacoes") && adaptacao.path("origensAplicacoes").isArray())
            normalizadas.addAll((ArrayNode) adaptacao.path("origensAplicacoes"));
        ArrayNode execucoes = snapshot.putArray("subexecucoes");
        if (subexecucoes != null) subexecucoes.forEach(execucoes::add);
        if (resultado == null) {
            snapshot.putObject("erro").put("codigo", "ERRO_DETERMINISTICO_MOTOR").put("mensagem", erro);
        } else {
            snapshot.set("resultado", json.valueToTree(resultado));
            JsonNode detalhes = snapshot.path("resultado").path("detalhes");
            if (!detalhes.isMissingNode()) snapshot.set("detalhes", detalhes);
        }
        return snapshot;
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
