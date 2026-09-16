package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.emissoes.CatalogoCalculosEmissao;
import com.agricycle.p03.emissoes.TipoCalculoEmissao;
import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

@Service
public class ResultadosCicloService {
    private static final String GRAFO = "mvp-amonia-v1";
    private static final List<String> NAO_INTEGRADAS = List.of("Distribuição por Talhão", "Carbon Uptake", "CO2 fóssil", "Biomassa queimada",
            "Fósforo para água", "LUC BRLUC", "Metais pesados", "N2O", "Nitrate Leaching", "NO2", "Operações agrícolas", "PestLCI", "Resíduos sólidos");
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final ComandosTrabalho comandos;
    private final CiclosService ciclos;
    private final AdaptadorAmoniaCiclo adaptador;
    private final CatalogoCalculosEmissao catalogo;
    private final ResultadosCicloProjector projector;
    public ResultadosCicloService(JdbcTemplate jdbc, ObjectMapper json, ComandosTrabalho comandos, CiclosService ciclos,
                                  AdaptadorAmoniaCiclo adaptador, CatalogoCalculosEmissao catalogo, ResultadosCicloProjector projector) {
        this.jdbc = jdbc; this.json = json; this.comandos = comandos; this.ciclos = ciclos; this.adaptador = adaptador; this.catalogo = catalogo; this.projector = projector;
    }

    @Transactional
    public Conclusao concluir(UsuarioAutenticado usuario, UUID cicloId, ResultadosCicloController.Concluir comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "CONCLUIR_CICLO/" + cicloId, comando, Conclusao.class, () -> {
            var revisao = ciclos.revisaoDoCiclo(usuario, cicloId, true);
            var ciclo = ciclos.obter(usuario, cicloId);
            if (!"RASCUNHO".equals(ciclo.estado()) || ciclo.versao() != comando.versaoEsperada() || revisao.versao() != comando.revisaoVersaoEsperada())
                throw new ApiException(HttpStatus.CONFLICT, "Ciclo ou Revisão mudou. Confira os dados antes de concluir.");
            var adaptacao = adaptador.preparar(ciclo.documento(), revisao);
            UUID loteId = UUID.randomUUID(), snapshotId = UUID.randomUUID();
            Instant instante = Instant.now();
            AmoniaResultado resultado = null;
            String erro = null;
            // Somente falhas determinísticas da chamada ao motor são resultados de execução.
            // Falhas de banco, serialização ou programação continuam propagando e revertem a transação.
            try {
                resultado = (AmoniaResultado) catalogo.calcular(TipoCalculoEmissao.AMONIA_BR, adaptacao.entrada(),
                        new CatalogoCalculosEmissao.ContextoCalculo(adaptacao.areaHa(), adaptacao.produtividadeTonHa(), adaptacao.catalogo()));
            }
            catch (IllegalArgumentException | ArithmeticException e) { erro = e.getMessage(); }
            long documentoVersao = jdbc.queryForObject("select documento_versao from ciclos where id = ?", Long.class, cicloId);
            var lote = json.createObjectNode().put("id", loteId.toString()).put("cicloId", cicloId.toString()).put("revisaoId", revisao.id().toString())
                    .put("cicloVersao", ciclo.versao() + 1).put("revisaoVersaoEsperada", revisao.versao()).put("documentoVersao", documentoVersao)
                    .put("versaoGrafo", GRAFO).put("versaoAdaptador", AdaptadorAmoniaCiclo.VERSAO).put("autorId", usuario.id().toString())
                    .put("chaveIdempotente", comando.chaveIdempotente().toString()).put("iniciadoEm", instante.toString()).put("finalizadoEm", Instant.now().toString());
            lote.set("capacidadesNaoIntegradas", json.valueToTree(NAO_INTEGRADAS));
            var versoesCatalogos = lote.putObject("versoesCatalogos").put("fatoresRegionais", revisao.contexto().path("versaoRegional").asText());
            revisao.contexto().path("catalogos").fields().forEachRemaining(c -> versoesCatalogos.put(c.getKey(), c.getValue().path("versao").asText()));
            jdbc.update("insert into lotes_calculo (id, ciclo_id, revisao_id, documento_versao, ciclo_versao, dados) values (?, ?, ?, ?, ?, ?)",
                    loteId, cicloId, revisao.id(), documentoVersao, ciclo.versao() + 1, escrever(lote));
            var snapshot = projector.snapshot(snapshotId, loteId, usuario.id(), instante, ciclo, revisao, adaptacao, resultado, erro);
            jdbc.update("insert into snapshots_motor (id, lote_id, motor, dados) values (?, ?, 'AMONIA', ?)", snapshotId, loteId, escrever(snapshot));
            var avaliacao = json.createObjectNode().put("motor", "AMONIA").put("decisao", "EXECUTADO").put("versaoRegra", "aplicacoes-amonia-v1")
                    .put("motivo", "Há aplicações agrícolas informadas para Amônia.").put("snapshotId", snapshotId.toString());
            avaliacao.set("fatos", json.valueToTree(adaptacao.aplicacoes()));
            jdbc.update("insert into avaliacoes_aplicabilidade (lote_id, motor, dados) values (?, 'AMONIA', ?)", loteId, escrever(avaliacao));
            if (resultado != null) {
                var contribuicao = projector.contribuicao(snapshotId, ciclo, revisao, adaptacao, resultado.totalKgNh3Talhao());
                jdbc.update("insert into contribuicoes_resultado (id, snapshot_id, dados) values (?, ?, ?)", UUID.fromString(contribuicao.path("id").asText()), snapshotId, escrever(contribuicao));
            }
            var concluido = ciclos.concluir(usuario, ciclo, revisao);
            comandos.auditar(cicloId, "CONCLUIR_CICLO", usuario.id(), ciclo.versao(), concluido.versao(), Map.of("loteId", loteId, "snapshotId", snapshotId));
            return new Conclusao(concluido, lote);
        });
    }

    @Transactional // A consulta administrativa também grava a auditoria herdada dos agregados.
    public List<JsonNode> historico(UsuarioAutenticado usuario, UUID cicloId) {
        ciclos.revisaoDoCiclo(usuario, cicloId, false);
        return jdbc.query("select dados from lotes_calculo where ciclo_id = ? order by ciclo_versao", (rs, n) -> {
            ObjectNode lote = (ObjectNode) ler(rs.getString(1));
            UUID id = UUID.fromString(lote.path("id").asText());
            lote.set("snapshots", json.valueToTree(jdbc.query("select dados from snapshots_motor where lote_id = ? order by motor", (s, i) -> ler(s.getString(1)), id)));
            lote.set("avaliacoes", json.valueToTree(jdbc.query("select dados from avaliacoes_aplicabilidade where lote_id = ? order by motor", (s, i) -> ler(s.getString(1)), id)));
            return lote;
        }, cicloId);
    }

    @Transactional
    public Previa previa(UsuarioAutenticado usuario, UUID revisaoId) {
        var revisao = ciclos.autorizarRevisao(usuario, revisaoId, false);
        List<ResumoCiclo> resumo = jdbc.query("""
                select c.id, c.numero, c.estado, d.documento from ciclos c join documentos_ciclo d
                on d.ciclo_id = c.id and d.versao = c.documento_versao where c.revisao_id = ? order by c.numero
                """, (rs, n) -> new ResumoCiclo(rs.getObject("id", UUID.class), rs.getInt("numero"),
                ler(rs.getString("documento")).path("nome").asText(), rs.getString("estado")), revisaoId);
        List<JsonNode> motores = new ArrayList<>(), contribuicoes = new ArrayList<>();
        jdbc.query("""
                select s.id, s.dados, l.ciclo_id from snapshots_motor s join lotes_calculo l on l.id = s.lote_id
                join ciclos c on c.id = l.ciclo_id where l.revisao_id = ? and c.estado = 'CONCLUIDO'
                and c.versao = l.ciclo_versao and c.documento_versao = l.documento_versao order by c.numero, s.motor
                """, rs -> {
            var snapshot = ler(rs.getString("dados"));
            var motor = json.createObjectNode().put("cicloId", rs.getObject("ciclo_id", UUID.class).toString()).put("motor", "AMONIA").put("situacao", snapshot.path("situacao").asText());
            motor.set("snapshotAtual", snapshot); motores.add(motor);
            contribuicoes.addAll(jdbc.query("select dados from contribuicoes_resultado where snapshot_id = ?", (s, i) -> ler(s.getString(1)), rs.getObject("id", UUID.class)));
        }, revisaoId);
        for (var ciclo : resumo) {
            if ("DESCARTADO".equals(ciclo.estado())) continue;
            var encontrado = motores.stream().filter(m -> ciclo.id().toString().equals(m.path("cicloId").asText())).findFirst();
            ObjectNode motor;
            if (encontrado.isPresent()) motor = (ObjectNode) encontrado.get();
            else {
                motor = json.createObjectNode().put("cicloId", ciclo.id().toString()).put("motor", "AMONIA").put("situacao", "PENDENTE")
                        .put("motivo", "RASCUNHO".equals(ciclo.estado()) ? "O Ciclo está em rascunho; seus resultados não entram na prévia." : "Não há execução atual para este Ciclo.")
                        .put("orientacao", "RASCUNHO".equals(ciclo.estado()) ? "Conclua o preenchimento e confirme a conclusão do Ciclo." : "Confira o histórico de resultados do Ciclo.");
                motores.add(motor);
            }
            motor.put("cicloNumero", ciclo.numero()).put("cicloNome", ciclo.nome());
        }
        motores.sort(Comparator.comparingInt(m -> m.path("cicloNumero").asInt()));
        List<String> bloqueios = new ArrayList<>(List.of("CAPACIDADES_NAO_INTEGRADAS"));
        if (motores.stream().anyMatch(m -> "COM_ERRO".equals(m.path("situacao").asText()))) bloqueios.add("MOTOR_COM_ERRO");
        if (contribuicoes.isEmpty()) bloqueios.add("SEM_CONTRIBUICOES_NUMERICAS");
        if (resumo.stream().anyMatch(c -> "RASCUNHO".equals(c.estado()))) bloqueios.add("CICLOS_EM_RASCUNHO");
        return new Previa(revisaoId, revisao.versao(), resumo, motores, contribuicoes, NAO_INTEGRADAS, bloqueios);
    }
    private String escrever(Object objeto) { try { return json.writeValueAsString(objeto); } catch (java.io.IOException e) { throw new IllegalStateException("Resultado não serializável", e); } }
    private JsonNode ler(String valor) { try { return json.readTree(valor); } catch (java.io.IOException e) { throw new IllegalStateException("Resultado persistido ilegível", e); } }
    public record Conclusao(CiclosService.Ciclo ciclo, JsonNode lote) { }
    public record ResumoCiclo(UUID id, int numero, String nome, String estado) { }
    public record Previa(UUID revisaoId, long revisaoVersao, List<ResumoCiclo> resumoCiclos, List<JsonNode> motores, List<JsonNode> contribuicoes,
                         List<String> capacidadesNaoIntegradas, List<String> bloqueiosPublicacao) { }
}
