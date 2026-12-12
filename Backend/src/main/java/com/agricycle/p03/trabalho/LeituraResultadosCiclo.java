package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.*;
import java.util.function.Supplier;

/** Leitura interna, após autorização e dentro da transação do chamador. Não executa nem persiste resultados. */
@Component
class LeituraResultadosCiclo {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final AtualidadeResultados atualidade;

    LeituraResultadosCiclo(JdbcTemplate jdbc, ObjectMapper json, AtualidadeResultados atualidade) {
        this.jdbc = jdbc;
        this.json = json;
        this.atualidade = atualidade;
    }

    Orientacao paraOrientacao(UUID cicloId, String estadoCiclo, JsonNode documento, InventariosService.Revisao revisao) {
        var avaliacoes = ultimasAvaliacoes(cicloId);
        var desatualizados = desatualizados(avaliacoes, documento, revisao, Map.of());
        Map<String, String> situacoes = new HashMap<>();
        for (String motor : MotorCiclo.codigos()) {
            var avaliacao = avaliacoes.get(motor);
            String situacao = avaliacao == null ? "NAO_CALCULADO" : avaliacao.path("situacao").asText();
            if (avaliacao != null && desatualizados.contains(motor)) situacao = "DESATUALIZADO";
            situacoes.put(motor, situacao);
        }
        // A orientação das dependências ainda precisa do erro original, mesmo quando a situação exibida mudou.
        return new Orientacao(situacoes, avaliacoes);
    }

    private Set<String> desatualizados(Map<String, JsonNode> avaliacoes, JsonNode documento,
                                      InventariosService.Revisao revisao, Map<String, JsonNode> snapshotsPrevia) {
        if (!"RASCUNHO".equals(revisao.estado())) return Set.of();
        Set<String> afetados = new HashSet<>();
        for (String motor : MotorCiclo.codigos()) {
            var avaliacao = avaliacoes.get(motor);
            var snapshot = snapshotsPrevia.get(motor);
            // Compatibilidade exclusiva da prévia. Orientação e reúso continuam exigindo assinatura.
            if (snapshot != null && !avaliacao.has("assinatura")
                    && documentoAtivo(documento).equals(documentoAtivo(snapshot.path("documento")))
                    && revisao.contexto().equals(snapshot.path("contextoRevisao"))) continue;
            if (!atualidade.corresponde(avaliacao, motor, documento, revisao.contexto())) afetados.add(motor);
        }
        // Uma assinatura própria válida não substitui a avaliação ausente ou obsoleta de um fornecedor.
        return atualidade.fecharDependentes(afetados);
    }

    Reuso paraReuso(UUID cicloId, JsonNode documento, JsonNode contexto) {
        var avaliacoes = ultimasAvaliacoes(cicloId);
        Set<String> afetados = new LinkedHashSet<>();
        for (String motor : MotorCiclo.codigos()) {
            var avaliacao = avaliacoes.get(motor);
            if (avaliacao == null || !Set.of("ATUAL", "NAO_APLICAVEL").contains(avaliacao.path("situacao").asText())
                    || !atualidade.corresponde(avaliacao, motor, documento, contexto)) afetados.add(motor);
        }
        return new Reuso(avaliacoes, afetados);
    }

    Previa paraPrevia(UUID cicloId, InventariosService.Revisao revisao, Supplier<JsonNode> carregarDocumento) {
        var lotes = jdbc.query("select l.dados from lotes_calculo l join ciclos c on c.id = l.ciclo_id where c.id = ? and c.estado = 'CONCLUIDO' order by l.ciclo_versao desc fetch first 1 row only",
                (rs, n) -> ler(rs.getString(1)), cicloId);
        JsonNode lote = lotes.isEmpty() ? null : lotes.get(0);
        boolean anteriorAoPestLci = lote != null && !lote.path("versoesMotores").has(ExecucaoPestLciCiclo.MOTOR);
        Map<String, JsonNode> ultimosSucessos = new LinkedHashMap<>();
        jdbc.query("select s.dados from snapshots_motor s join lotes_calculo l on l.id = s.lote_id where l.ciclo_id = ? order by l.ciclo_versao desc", rs -> {
            var snapshot = ler(rs.getString(1));
            if ("ATUAL".equals(snapshot.path("situacao").asText())) ultimosSucessos.putIfAbsent(snapshot.path("motor").asText(), snapshot);
        }, cicloId);

        Map<String, JsonNode> snapshots = new HashMap<>(), avaliacoes = new HashMap<>();
        List<JsonNode> contribuicoes = new ArrayList<>();
        // Preserva o acesso ao documento (inclusive a auditoria do chamador) somente quando existe lote elegível.
        JsonNode documento = lote == null ? null : carregarDocumento.get();
        if (lote != null) {
            jdbc.query("select dados from avaliacoes_aplicabilidade where lote_id = ?", rs -> {
                var avaliacao = ler(rs.getString(1));
                avaliacoes.put(avaliacao.path("motor").asText(), avaliacao);
            }, UUID.fromString(lote.path("id").asText()));
            for (String motor : MotorCiclo.codigos()) {
                var snapshot = snapshot(snapshotId(avaliacoes.get(motor)));
                if (snapshot != null) snapshots.put(motor, snapshot);
            }
            var desatualizados = desatualizados(avaliacoes, documento, revisao, snapshots);
            for (String motor : MotorCiclo.codigos()) {
                var avaliacao = avaliacoes.get(motor);
                if (avaliacao == null) continue;
                if (desatualizados.contains(motor)) {
                    snapshots.remove(motor);
                    ObjectNode exibida = avaliacao.deepCopy();
                    exibida.put("situacao", "DESATUALIZADO").put("motivo", "Entradas, contexto, dependências ou versão obrigatória mudaram. Recalcule o Ciclo.");
                    avaliacoes.put(motor, exibida);
                } else if (snapshots.containsKey(motor) && "ATUAL".equals(avaliacao.path("situacao").asText())) {
                    contribuicoes.addAll(jdbc.query("select dados from contribuicoes_resultado where snapshot_id = ?", (rs, n) -> ler(rs.getString(1)), snapshotId(avaliacao)));
                }
            }
        }

        List<MotorNaPrevia> motores = new ArrayList<>();
        for (String motor : MotorCiclo.codigos()) {
            // Respeita o grafo congelado, sem criar avaliação retroativa de PestLCI.
            if (anteriorAoPestLci && ExecucaoPestLciCiclo.MOTOR.equals(motor)) continue;
            var avaliacao = avaliacoes.get(motor);
            var snapshot = snapshots.get(motor);
            String situacao = snapshot == null ? "PENDENTE" : snapshot.path("situacao").asText();
            if (avaliacao != null) situacao = avaliacao.path("situacao").asText(situacao);
            var ultimoSucesso = ultimosSucessos.get(motor);
            if (ultimoSucesso != null && snapshot != null && ultimoSucesso.path("id").equals(snapshot.path("id"))) ultimoSucesso = null;
            if (ultimoSucesso != null && snapshot == null && avaliacao == null) situacao = "DESATUALIZADO";
            motores.add(new MotorNaPrevia(motor, situacao, avaliacao, snapshot, ultimoSucesso));
        }
        return new Previa(lote, documento, anteriorAoPestLci, snapshots, motores, contribuicoes);
    }

    private JsonNode documentoAtivo(JsonNode documento) {
        if (!documento.isObject()) return documento;
        ObjectNode ativo = documento.deepCopy();
        ativo.path("etapas").forEach(etapa -> { if (etapa.isObject()) ((ObjectNode) etapa).remove("solo"); });
        return ativo.without(List.of("operacoes", "residuosSolidos"));
    }

    private Map<String, JsonNode> ultimasAvaliacoes(UUID cicloId) {
        Map<String, JsonNode> avaliacoes = new LinkedHashMap<>();
        jdbc.query("select a.motor, a.dados from avaliacoes_aplicabilidade a where a.lote_id = (select l.id from lotes_calculo l where l.ciclo_id = ? order by l.ciclo_versao desc fetch first 1 row only)",
                rs -> { if (MotorCiclo.codigos().contains(rs.getString(1))) avaliacoes.put(rs.getString(1), ler(rs.getString(2))); }, cicloId);
        return avaliacoes;
    }

    private UUID snapshotId(JsonNode avaliacao) {
        return avaliacao != null && avaliacao.hasNonNull("snapshotId") ? UUID.fromString(avaliacao.path("snapshotId").asText()) : null;
    }

    private JsonNode snapshot(UUID id) {
        return id == null ? null : jdbc.queryForObject("select dados from snapshots_motor where id = ?", (rs, n) -> ler(rs.getString(1)), id);
    }

    private JsonNode ler(String valor) {
        try { return json.readTree(valor); }
        catch (java.io.IOException e) { throw new IllegalStateException("Resultado persistido ilegível", e); }
    }

    record Orientacao(Map<String, String> situacoes, Map<String, JsonNode> avaliacoes) { }
    record MotorNaPrevia(String motor, String situacao, JsonNode avaliacao, JsonNode snapshotAtual, JsonNode ultimoSucessoConhecido) { }
    record Previa(JsonNode lote, JsonNode documento, boolean anteriorAoPestLci, Map<String, JsonNode> snapshots,
                  List<MotorNaPrevia> motores, List<JsonNode> contribuicoes) { }

    /** Leitura exclusiva desta operação; snapshots referenciados podem pertencer a lotes anteriores. */
    final class Reuso {
        private final Map<String, JsonNode> avaliacoes;
        private final Set<String> motoresAfetados;

        private Reuso(Map<String, JsonNode> avaliacoes, Set<String> motoresAfetados) {
            this.avaliacoes = avaliacoes;
            this.motoresAfetados = motoresAfetados;
        }

        Set<String> motoresAfetados() { return motoresAfetados; }
        boolean semAvaliacoes() { return avaliacoes.isEmpty(); }
        JsonNode avaliacao(String motor) { return avaliacoes.get(motor); }
        UUID snapshotId(String motor) { return LeituraResultadosCiclo.this.snapshotId(avaliacao(motor)); }
        JsonNode snapshot(String motor) { return LeituraResultadosCiclo.this.snapshot(snapshotId(motor)); }
    }
}
