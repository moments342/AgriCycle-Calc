package com.agricycle.p03.trabalho;

import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class ResultadosCicloService {
    private static final List<String> NAO_INTEGRADAS = List.of();
    private final AtualidadeResultados atualidade;
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final CiclosService ciclos;
    private final ResultadosCicloProjector projector;
    private final LeituraResultadosCiclo leitura;
    private final ComandosTrabalho comandos;

    public ResultadosCicloService(JdbcTemplate jdbc, ObjectMapper json, CiclosService ciclos,
                                 ResultadosCicloProjector projector, AtualidadeResultados atualidade, LeituraResultadosCiclo leitura, ComandosTrabalho comandos) {
        this.jdbc = jdbc;
        this.json = json;
        this.ciclos = ciclos;
        this.projector = projector;
        this.atualidade = atualidade;
        this.leitura = leitura;
        this.comandos = comandos;
    }

    @Transactional
    public List<JsonNode> historico(UsuarioAutenticado usuario, UUID cicloId) {
        var revisao = ciclos.revisaoDoCiclo(usuario, cicloId, false);
        if (usuario.administrador()) {
            long versao = jdbc.queryForObject("select versao from ciclos where id = ?", Long.class, cicloId);
            comandos.auditar(cicloId, "CONSULTAR_RESULTADOS_CICLO", usuario.id(), versao, versao, Map.of("revisaoId", revisao.id()));
        }
        return jdbc.query("select dados from lotes_calculo where ciclo_id = ? order by ciclo_versao", (rs, n) -> {
            ObjectNode lote = (ObjectNode) ler(rs.getString(1)); UUID id = UUID.fromString(lote.path("id").asText());
            lote.set("snapshots", json.valueToTree(jdbc.query("select dados from snapshots_motor where lote_id = ? order by motor", (s, i) -> ler(s.getString(1)), id)));
            lote.set("avaliacoes", json.valueToTree(jdbc.query("select dados from avaliacoes_aplicabilidade where lote_id = ? order by motor", (s, i) -> ler(s.getString(1)), id)));
            return lote;
        }, cicloId);
    }
    @Transactional
    public Previa previa(UsuarioAutenticado usuario, UUID revisaoId) {
        return previa(usuario, revisaoId, null, null, null);
    }
    @Transactional
    public Previa previa(UsuarioAutenticado usuario, UUID revisaoId, UUID filtroCiclo, String filtroMotor, String filtroProduto) {
        var revisao = ciclos.autorizarRevisao(usuario, revisaoId, false);
        if (usuario.administrador()) {
            var filtros = new LinkedHashMap<String, Object>();
            if (filtroCiclo != null) filtros.put("cicloId", filtroCiclo);
            if (filtroMotor != null) filtros.put("motor", filtroMotor);
            if (filtroProduto != null) filtros.put("produto", filtroProduto);
            comandos.auditar(revisaoId, "CONSULTAR_PREVIA", usuario.id(), revisao.versao(), revisao.versao(), filtros);
        }
        List<ResumoCiclo> resumo = jdbc.query("select c.id, c.numero, c.estado, d.documento from ciclos c join documentos_ciclo d on d.ciclo_id = c.id and d.versao = c.documento_versao where c.revisao_id = ? order by c.numero",
                (rs, n) -> new ResumoCiclo(rs.getObject("id", UUID.class), rs.getInt("numero"), ler(rs.getString("documento")).path("nome").asText(), rs.getString("estado")), revisaoId);
        List<JsonNode> motores = new ArrayList<>(), contribuicoes = new ArrayList<>(), declaracoes = new ArrayList<>(), historicoExcluido = new ArrayList<>();
        List<String> capacidadesNaoIntegradas = new ArrayList<>(NAO_INTEGRADAS);
        for (var ciclo : resumo) {
            if ("DESCARTADO".equals(ciclo.estado())) continue;
            var leituraAtual = leitura.paraPrevia(ciclo.id(), revisao, () -> json.valueToTree(ciclos.obter(usuario, ciclo.id()).documento()));
            var lote = leituraAtual.lote();
            String capacidadeAnterior = "PestLCI não avaliado em conclusões anteriores";
            if (leituraAtual.anteriorAoPestLci() && !capacidadesNaoIntegradas.contains(capacidadeAnterior)) capacidadesNaoIntegradas.add(capacidadeAnterior);
            // Declarações de resíduos permanecem no histórico, fora da prévia e dos totais ativos.
            contribuicoes.addAll(leituraAtual.contribuicoes());
            for (var resultado : leituraAtual.motores()) {
                String nome = resultado.motor();
                var motor = json.createObjectNode().put("cicloId", ciclo.id().toString()).put("cicloNumero", ciclo.numero()).put("cicloNome", ciclo.nome()).put("motor", nome)
                        .put("situacao", resultado.situacao());
                JsonNode snapshot = resultado.snapshotAtual(), avaliacao = resultado.avaliacao();
                if (avaliacao != null) {
                    motor.set("motivo", avaliacao.path("motivo")); motor.set("orientacao", avaliacao.path("orientacao"));
                    motor.set("dependencias", avaliacao.path("dependencias")); motor.set("avaliacao", avaliacao);
                } else motor.put("motivo", "RASCUNHO".equals(ciclo.estado()) ? "O Ciclo está em rascunho; seus resultados não entram na prévia." : "Este cálculo ainda não foi avaliado com os dados atuais do Ciclo. Confira as pendências do preenchimento.")
                        .put("orientacao", "RASCUNHO".equals(ciclo.estado()) ? "Conclua o preenchimento dos dados necessários. Os resultados serão atualizados automaticamente." : "Confira o histórico de resultados do Ciclo.");
                if (snapshot != null) {
                    motor.set("snapshotAtual", snapshot);
                    if ("BIOMASSA_QUEIMADA".equals(nome)) {
                        var composicoes = "RASCUNHO".equals(revisao.estado()) ? projector.composicoesAtuais(ciclos.obter(usuario, ciclo.id()), leituraAtual.snapshots())
                                : lote.path("composicoesLegadas").isMissingNode() ? snapshot.path("adaptacao").path("composicoesLegadas") : lote.path("composicoesLegadas");
                        motor.set("composicoesLegadas", composicoes);
                    }
                }
                JsonNode ultimoSucesso = resultado.ultimoSucessoConhecido();
                if (ultimoSucesso != null) {
                    motor.set("ultimoSucessoConhecido", ultimoSucesso);
                    historicoExcluido.add(json.createObjectNode().put("cicloId", ciclo.id().toString()).put("motor", nome)
                            .put("motivo", "O último resultado válido foi calculado com dados anteriores. Ele permanece no histórico, fora dos totais atuais.").set("snapshot", ultimoSucesso));
                }
                motores.add(motor);
            }
        }
        contribuicoes.sort(Comparator.comparing((JsonNode c) -> c.path("motor").asText()).thenComparing(c -> c.path("cicloId").asText())
                .thenComparing(c -> c.path("codigoFluxo").asText()).thenComparing(c -> c.path("id").asText()));
        List<String> bloqueios = new ArrayList<>();
        if (!capacidadesNaoIntegradas.isEmpty()) bloqueios.add("CAPACIDADES_NAO_INTEGRADAS");
        if (declaracoes.stream().anyMatch(d -> d.path("bloqueiaPublicacao").asBoolean())) bloqueios.add("MAPEAMENTO_RESIDUOS_PENDENTE");
        if (motores.stream().anyMatch(m -> "COM_ERRO".equals(m.path("situacao").asText()))) bloqueios.add("MOTOR_COM_ERRO");
        if (motores.stream().anyMatch(m -> Set.of("PENDENTE", "BLOQUEADO").contains(m.path("situacao").asText()))) bloqueios.add("MOTORES_PENDENTES");
        if (motores.stream().anyMatch(m -> "MAPEAMENTO_DIESEL_BX_PENDENTE".equals(m.path("snapshotAtual").path("adaptacao").path("mapeamentoDieselBx").path("codigoBloqueio").asText())))
            bloqueios.add("MAPEAMENTO_DIESEL_BX_PENDENTE");
        if (contribuicoes.stream().noneMatch(ConsolidacaoPrevia::validada)) bloqueios.add("SEM_CONTRIBUICOES_NUMERICAS");
        if (contribuicoes.stream().anyMatch(c -> !ConsolidacaoPrevia.validada(c))) bloqueios.add("CONTRIBUICOES_NAO_VALIDADAS");
        if (motores.stream().anyMatch(m -> "DESATUALIZADO".equals(m.path("situacao").asText()))) bloqueios.add("MOTORES_DESATUALIZADOS");
        if (motores.stream().anyMatch(m -> ExecucaoPestLciCiclo.BLOQUEIO.equals(m.path("snapshotAtual").path("adaptacao").path("codigoBloqueio").asText())))
            bloqueios.add(ExecucaoPestLciCiclo.BLOQUEIO);
        if (resumo.stream().anyMatch(c -> "RASCUNHO".equals(c.estado()))) bloqueios.add("CICLOS_EM_RASCUNHO");
        var perfilLegado = json.createObjectNode();
        var fluxos = perfilLegado.putArray("fluxos");
        contribuicoes.stream().filter(c -> "RESIDUO_SOLIDO".equals(c.path("tipo").asText())).forEach(c ->
                fluxos.addObject().put("codigoFluxo", c.path("codigoFluxo").asText()).put("nome", c.path("substancia").asText()));
        perfilLegado.put("quantidadeFluxos", fluxos.size());
        var bloqueiosLegados = perfilLegado.putArray("bloqueios");
        if (fluxos.size() > 5) bloqueiosLegados.add("LIMITE_RESIDUOS_LEGADO_EXCEDIDO");
        Set<String> ciclosSelecionados = new HashSet<>();
        for (var ciclo : resumo) {
            if (filtroCiclo != null && !filtroCiclo.equals(ciclo.id())) continue;
            if (filtroProduto != null && !filtroProduto.isBlank() && !filtroProduto.equals(ciclos.obter(usuario, ciclo.id()).documento().culturaCodigo())) continue;
            ciclosSelecionados.add(ciclo.id().toString());
        }
        contribuicoes.removeIf(c -> !ciclosSelecionados.contains(c.path("cicloId").asText()) || !motorSelecionado(filtroMotor, c.path("motor").asText()));
        motores.removeIf(m -> !ciclosSelecionados.contains(m.path("cicloId").asText()) || !motorSelecionado(filtroMotor, m.path("motor").asText()));
        declaracoes.removeIf(d -> !ciclosSelecionados.contains(d.path("cicloId").asText()) || !motorSelecionado(filtroMotor, ""));
        historicoExcluido.removeIf(h -> !ciclosSelecionados.contains(h.path("cicloId").asText()) || !motorSelecionado(filtroMotor, h.path("motor").asText()));
        var validas = contribuicoes.stream().filter(ConsolidacaoPrevia::validada).toList();
        var provisorias = contribuicoes.stream().filter(c -> "PROVISORIO".equals(c.path("mapeamento").asText())).toList();
        var excluidas = contribuicoes.stream().filter(c -> !ConsolidacaoPrevia.validada(c) && !"PROVISORIO".equals(c.path("mapeamento").asText())).toList();
        var contagens = json.createObjectNode();
        for (String estado : List.of("CONCLUIDO", "RASCUNHO", "DESCARTADO")) contagens.put("ciclos" + estado, resumo.stream().filter(c -> ciclosSelecionados.contains(c.id().toString()) && estado.equals(c.estado())).count());
        contagens.put("ciclosIncluidos", validas.stream().map(c -> c.path("cicloId").asText()).distinct().count());
        for (String estado : List.of("ATUAL", "PENDENTE", "COM_ERRO", "DESATUALIZADO", "NAO_APLICAVEL", "BLOQUEADO")) contagens.put("motores" + estado, motores.stream().filter(m -> estado.equals(m.path("situacao").asText())).count());
        contagens.put("motoresIncluidos", validas.stream().filter(c -> c.has("snapshotId")).map(c -> c.path("snapshotId").asText()).distinct().count());
        contagens.put("mapeamentosAusentes", excluidas.size()).put("mapeamentosProvisorios", provisorias.size());
        return new Previa(revisaoId, revisao.versao(), resumo, motores, contribuicoes, capacidadesNaoIntegradas, bloqueios, declaracoes, perfilLegado,
                revisao, contagens, new ConsolidacaoPrevia(json).consolidar(validas), provisorias, excluidas, historicoExcluido,
                validas.isEmpty() ? List.of("SEM_CONTRIBUICOES_NUMERICAS") : List.of());
    }
    private boolean motorSelecionado(String filtro, String motor) { return filtro == null || filtro.isBlank() || filtro.equals(motor) || ("DECLARACOES".equals(filtro) && motor.isBlank()); }
    private JsonNode ler(String valor) { try { return json.readTree(valor); } catch (java.io.IOException e) { throw new IllegalStateException("Resultado persistido ilegível", e); } }
    public record ResumoCiclo(UUID id, int numero, String nome, String estado) { }
    public record Previa(UUID revisaoId, long revisaoVersao, List<ResumoCiclo> resumoCiclos, List<JsonNode> motores, List<JsonNode> contribuicoes, List<String> capacidadesNaoIntegradas, List<String> bloqueiosPublicacao, List<JsonNode> declaracoesSemProjecao, JsonNode projecaoLegadaResiduos, InventariosService.Revisao revisao, JsonNode contagens, List<JsonNode> subtotalValidado,
            List<JsonNode> estimativaProvisoria, List<JsonNode> contribuicoesExcluidas, List<JsonNode> historicoResultadosExcluidos, List<String> orientacoes) { }
}
