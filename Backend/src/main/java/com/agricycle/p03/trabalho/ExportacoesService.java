package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExportacoesService {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(ExportacoesService.class);
    static final List<String> MODULOS = List.of("IDENTIFICACAO", "PRODUCAO", "INSUMOS", "RESULTADOS", "METODOLOGIA", "RASTREABILIDADE");
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final InventariosService inventarios;
    private final CiclosService ciclos;
    private final ComandosTrabalho comandos;

    public ExportacoesService(JdbcTemplate jdbc, ObjectMapper json, InventariosService inventarios, CiclosService ciclos,
                              ComandosTrabalho comandos) {
        this.jdbc = jdbc; this.json = json.copy().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS); this.inventarios = inventarios; this.ciclos = ciclos; this.comandos = comandos;
    }

    @Transactional
    public JsonNode preparacao(UsuarioAutenticado usuario, UUID id) {
        var revisao = ciclos.autorizarRevisao(usuario, id, false);
        var inventario = inventarios.autorizarInventario(usuario, revisao.inventarioId());
        if (usuario.administrador()) comandos.auditar(id, "CONSULTAR_PREPARACAO_EXPORTACAO", usuario.id(), revisao.versao(), revisao.versao(), Map.of());
        var resposta = json.createObjectNode().put("revisaoId", id.toString()).put("versaoEsperada", revisao.versao());
        resposta.set("modulos", json.valueToTree(MODULOS));
        var lista = resposta.putArray("ciclos");
        if ("FINALIZADA".equals(revisao.estado())) {
            var oficial = congelado(usuario, id);
            resposta.set("pendencias", json.valueToTree(pendencias(oficial)));
            documentos(id).forEach(lista::add);
        } else resposta.putArray("pendencias").add("Finalize a Revisão para gerar os arquivos.");
        boolean oficialAtual = id.equals(inventario.revisaoOficialId());
        if ("FINALIZADA".equals(revisao.estado()) && !oficialAtual)
            ((ArrayNode) resposta.path("pendencias")).add("Selecione a Revisão oficial atual do Inventário para gerar outra entrega. Os downloads históricos continuam disponíveis.");
        resposta.put("podeGerar", oficialAtual && usuario.usuarioProduto() && !inventario.bloqueadoParaEdicao()
                && resposta.path("pendencias").isEmpty());
        return resposta;
    }

    @Transactional
    public JsonNode gerar(UsuarioAutenticado usuario, UUID inventarioId, ExportacoesController.Gerar comando) {
        try { return comandos.executar(usuario, comando.chaveIdempotente(), "GERAR_EXPORTACAO/" + inventarioId, comando, JsonNode.class, () -> {
            var inventario = inventarios.obter(usuario, inventarioId);
            if (inventario.bloqueadoParaEdicao()) throw erro(HttpStatus.FORBIDDEN, "Este Inventário está disponível somente para consulta.");
            var revisao = ciclos.autorizarRevisao(usuario, comando.revisaoId(), false);
            if (!inventarioId.equals(revisao.inventarioId())) throw erro(HttpStatus.NOT_FOUND, "A Revisão não pertence a este Inventário.");
            if (!"FINALIZADA".equals(revisao.estado())) throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "Finalize a Revisão antes de gerar os arquivos.");
            if (!comando.revisaoId().equals(inventario.revisaoOficialId()) || revisao.versao() != comando.versaoEsperada())
                throw erro(HttpStatus.CONFLICT, "O Resultado oficial mudou. Recarregue as exportações antes de gerar outra entrega.");
            var oficial = congelado(usuario, revisao.id());
            var pendencias = pendencias(oficial);
            if (!pendencias.isEmpty()) throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "Complete os metadados e o fluxo de referência em uma Revisão corretiva antes de gerar: " + String.join("; ", pendencias));
            String escopo = comando.escopo() == null ? "FAZENDA" : comando.escopo();
            String perfil = comando.perfil() == null ? "CANONICO" : comando.perfil();
            if (!Set.of("CANONICO", "WORKBOOK").contains(perfil)) throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "Escolha um perfil de exportação válido.");
            var modulos = comando.modulos() == null ? MODULOS : comando.modulos();
            if (modulos.isEmpty() || !MODULOS.containsAll(modulos) || new HashSet<>(modulos).size() != modulos.size())
                throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "Escolha módulos de conteúdo válidos, sem repetições.");
            var todos = documentos(revisao.id());
            var selecionados = selecionar(todos, escopo, comando.selecao());
            String selecaoNome = nomeSelecao(escopo, comando.selecao(), selecionados, revisao.contexto());
            var ids = selecionados.stream().map(c -> c.path("id").asText()).toList();
            var contribuicoes = json.createArrayNode();
            oficial.at("/resultados/contribuicoes").forEach(c -> { if (ids.contains(c.path("cicloId").asText())) contribuicoes.add(c); });
            if ("TALHAO".equals(escopo)) {
                // As contribuições canônicas atuais são do Ciclo. Não ratear um consolidado por área.
                for (var c : selecionados) {
                    var parcelas = c.at("/documento/areasTalhoes");
                    if (parcelas.size() != 1 || !comando.selecao().equals(parcelas.get(0).path("talhaoId").asText()))
                        throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "Este Talhão participa de um Ciclo consolidado com outros Talhões. Exporte o Ciclo completo para preservar seus resultados sem rateio.");
                }
            }
            if ("WORKBOOK".equals(perfil) && contribuicoes.findValuesAsText("codigoFluxo").stream().filter(s -> s.startsWith("RESIDUO")).distinct().count() > 5)
                throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "LIMITE_RESIDUOS_LEGADO_EXCEDIDO: o perfil da planilha admite cinco fluxos distintos de resíduos.");
            var id = UUID.randomUUID(); var instante = OffsetDateTime.now(ZoneOffset.UTC);
            var snapshot = json.createObjectNode().put("schema", "agricycle.export.snapshot/v1").put("exportacaoId", id.toString())
                    .put("estado", "FINAL").put("geradoEmUtc", instante.toInstant().toString()).put("autorId", usuario.id().toString())
                    .put("autorNome", usuario.nome()).put("escopo", escopo).put("perfil", perfil).put("selecao", comando.selecao());
            snapshot.put("selecaoNome", selecaoNome);
            snapshot.set("modulos", json.valueToTree(modulos)); snapshot.set("revisao", oficial.path("revisao"));
            ObjectNode preparacao = oficial.path("preparacaoEntrega").deepCopy();
            var qualidades = preparacao.putArray("qualidades");
            Set<String> contribuicaoIds = new HashSet<>(); contribuicoes.forEach(c -> contribuicaoIds.add(c.path("id").asText()));
            oficial.at("/preparacaoEntrega/qualidades").forEach(q -> { if (contribuicaoIds.contains(q.path("chave").asText())) qualidades.add(q); });
            snapshot.set("preparacaoEntrega", preparacao); snapshot.set("ciclos", json.valueToTree(selecionados));
            snapshot.set("contribuicoes", contribuicoes);
            snapshot.set("consolidado", json.valueToTree(new ConsolidacaoPrevia(json).consolidar(json.convertValue(contribuicoes, json.getTypeFactory().constructCollectionType(List.class, JsonNode.class)))));
            var motores = snapshot.putArray("motores");
            oficial.at("/resultados/motores").forEach(m -> { if (ids.contains(m.path("cicloId").asText())) motores.add(m); });
            snapshot.set("bibliografia", ReferenciasBibliograficas.selecionar(motores, json));
            var declaracoes = snapshot.putArray("declaracoes");
            oficial.at("/resultados/declaracoesSemProjecao").forEach(d -> { if (ids.contains(d.path("cicloId").asText())) declaracoes.add(d); });
            snapshot.putObject("prontidaoGlobal").put("revisaoFinalizada", true).put("ciclosConcluidos", todos.size()).put("preparacaoCompleta", true);
            var pacote = new PacoteIcv(json).gerar(snapshot);
            var pdf = RelatorioPdf.gerar(pacote.snapshot(), json);
            ValidacaoPdfA.conferir(pdf);
            var registro = json.createObjectNode().put("id", id.toString()).put("inventarioId", inventarioId.toString())
                    .put("revisaoId", revisao.id().toString()).put("revisaoNumero", revisao.numero()).put("criadoEm", instante.toInstant().toString())
                    .put("autorNome", usuario.nome()).put("escopo", escopo).put("selecao", comando.selecao()).put("perfil", perfil)
                    .put("selecaoNome", selecaoNome)
                    .put("snapshotSha256", PacoteIcv.sha256(pacote.snapshot()));
            registro.set("modulos", json.valueToTree(modulos));
            registro.putObject("arquivos").putObject("ICV").put("sha256", PacoteIcv.sha256(pacote.zip())).put("bytes", pacote.zip().length);
            ((ObjectNode) registro.path("arquivos")).putObject("PDF").put("sha256", PacoteIcv.sha256(pdf)).put("bytes", pdf.length);
            registro.put("validadorPdf", "veraPDF 1.30.3 / PDF/A-2b");
            jdbc.update("insert into exportacoes_inventario (id, revisao_id, autor_id, criado_em, registro, snapshot_bytes, icv_bytes, pdf_bytes) values (?, ?, ?, ?, ?, ?, ?, ?)",
                    id, revisao.id(), usuario.id(), instante, registro.toString(), pacote.snapshot(), pacote.zip(), pdf);
            comandos.auditar(revisao.id(), "GERAR_EXPORTACAO", usuario.id(), revisao.versao(), revisao.versao(), registro);
            return registro;
        }); } catch (ApiException e) { throw e; }
        catch (RuntimeException e) { LOG.error("Falha ao gerar exportação do Inventário {}", inventarioId, e); throw e; }
    }
    private List<JsonNode> documentos(UUID revisao) {
        return jdbc.query("select c.id, c.numero, c.versao, c.estado, d.documento from ciclos c join documentos_ciclo d on d.ciclo_id = c.id and d.versao = c.documento_versao where c.revisao_id = ? and c.estado <> 'DESCARTADO' order by c.numero",
                (rs, n) -> json.createObjectNode().put("id", rs.getString("id")).put("numero", rs.getInt("numero"))
                        .put("versao", rs.getLong("versao")).put("estado", rs.getString("estado")).set("documento", ler(rs.getString("documento"))), revisao);
    }
    private List<JsonNode> selecionar(List<JsonNode> todos, String escopo, String selecao) {
        if (!Set.of("FAZENDA", "CULTURA", "TALHAO", "CICLO").contains(escopo) || (!"FAZENDA".equals(escopo) && (selecao == null || selecao.isBlank()))
                || ("FAZENDA".equals(escopo) && selecao != null && !selecao.isBlank()))
            throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "Confira o escopo e a seleção da exportação.");
        var selecionados = todos.stream().filter(c -> switch (escopo) {
            case "CULTURA" -> selecao.equals(c.at("/documento/culturaCodigo").asText());
            case "CICLO" -> selecao.equals(c.path("id").asText());
            case "TALHAO" -> { boolean pertence = false; for (var p : c.at("/documento/areasTalhoes")) if (selecao.equals(p.path("talhaoId").asText())) pertence = true; yield pertence; }
            default -> true;
        }).toList();
        if (selecionados.isEmpty()) throw erro(HttpStatus.UNPROCESSABLE_ENTITY, "O recorte escolhido não contém Ciclos desta Revisão.");
        return selecionados;
    }
    private String nomeSelecao(String escopo, String selecao, List<JsonNode> documentos, JsonNode contexto) {
        if ("FAZENDA".equals(escopo)) return contexto.at("/fazenda/nome").asText();
        if ("CICLO".equals(escopo)) return documentos.get(0).at("/documento/nome").asText();
        var catalogo = "CULTURA".equals(escopo) ? contexto.at("/catalogos/culturas/dados") : contexto.path("talhoes");
        for (var item : catalogo) if (selecao.equals(item.path("CULTURA".equals(escopo) ? "codigo" : "id").asText())) return item.path("nome").asText();
        return selecao;
    }
    private List<String> pendencias(JsonNode oficial) {
        List<String> erros = new ArrayList<>();
        if (!"FINALIZADA".equals(oficial.at("/revisao/estado").asText()) || oficial.at("/resultados/contribuicoes").isEmpty()
                || !oficial.at("/resultados/bloqueiosPublicacao").isEmpty()) erros.add("Resultados oficiais válidos");
        for (var c : oficial.at("/resultados/contribuicoes")) if (!ConsolidacaoPrevia.validada(c)) erros.add("Contribuição inválida: " + c.path("codigoFluxo").asText());
        var preparacao = oficial.path("preparacaoEntrega");
        for (var campo : ContratoPreparacaoEntrega.CAMPOS_ATIVOS) {
            if (!"qualidade".equals(campo.grupo())) {
                if (!ContratoPreparacaoEntrega.completo(campo, preparacao.path("dados").path(campo.grupo()).path(campo.codigo()))) erros.add(campo.rotulo());
            } else for (var c : oficial.at("/resultados/contribuicoes")) {
                var qualidade = qualidade(preparacao, c.path("id").asText());
                if (!ContratoPreparacaoEntrega.completo(campo, qualidade.path(campo.codigo()))) { erros.add(campo.rotulo() + " dos fluxos"); break; }
            }
        }
        return erros.stream().distinct().toList();
    }
    static JsonNode qualidade(JsonNode preparacao, String id) {
        for (var q : preparacao.path("qualidades")) if (id.equals(q.path("chave").asText()) && q.path("atual").asBoolean()) return q.path("dados");
        return com.fasterxml.jackson.databind.node.MissingNode.getInstance();
    }
    private JsonNode congelado(UsuarioAutenticado usuario, UUID id) {
        ciclos.autorizarRevisao(usuario, id, false);
        return jdbc.queryForObject("select registro from finalizacoes_revisao where revisao_id = ?", (rs, n) -> ler(rs.getString(1)), id);
    }
    @Transactional(readOnly = true)
    public List<JsonNode> listar(UsuarioAutenticado usuario, UUID id) {
        inventarios.autorizarInventario(usuario, id);
        return jdbc.query("select e.registro from exportacoes_inventario e join revisoes r on r.id = e.revisao_id where r.inventario_id = ? order by e.criado_em desc, e.id", (rs, n) -> ler(rs.getString(1)), id);
    }
    @Transactional
    public JsonNode obter(UsuarioAutenticado usuario, UUID id) {
        var registro = autorizarExportacao(usuario, id);
        auditarAcesso(usuario, registro, "CONSULTAR_EXPORTACAO", Map.of("exportacaoId", id));
        return registro;
    }
    private JsonNode autorizarExportacao(UsuarioAutenticado usuario, UUID id) {
        var linhas = jdbc.query("select revisao_id, registro from exportacoes_inventario where id = ?", (rs, n) -> Map.entry(rs.getObject(1, UUID.class), ler(rs.getString(2))), id);
        if (linhas.isEmpty()) throw erro(HttpStatus.NOT_FOUND, "Não encontramos esta exportação.");
        ciclos.autorizarRevisao(usuario, linhas.get(0).getKey(), false);
        return linhas.get(0).getValue();
    }
    @Transactional
    public Arquivo baixar(UsuarioAutenticado usuario, UUID id, String tipo) {
        var registro = autorizarExportacao(usuario, id);
        if (!Set.of("ICV", "PDF").contains(tipo) || !registro.path("arquivos").has(tipo)) throw erro(HttpStatus.NOT_FOUND, "Este arquivo não está disponível nesta exportação.");
        String coluna = "PDF".equals(tipo) ? "pdf_bytes" : "icv_bytes";
        var bytes = jdbc.queryForObject("select " + coluna + " from exportacoes_inventario where id = ?", byte[].class, id);
        if (!PacoteIcv.sha256(bytes).equals(registro.at("/arquivos/" + tipo + "/sha256").asText())) throw new IllegalStateException("Integridade do artefato inválida");
        auditarAcesso(usuario, registro, "BAIXAR_EXPORTACAO", Map.of("exportacaoId", id, "tipo", tipo, "sha256", PacoteIcv.sha256(bytes)));
        return new Arquivo(bytes, "PDF".equals(tipo) ? "application/pdf" : "application/zip", "PDF".equals(tipo) ? "pdf" : "zip", PacoteIcv.sha256(bytes));
    }
    private void auditarAcesso(UsuarioAutenticado usuario, JsonNode registro, String acao, Object dados) {
        if (!usuario.administrador()) return;
        UUID revisaoId = UUID.fromString(registro.path("revisaoId").asText());
        long versao = ciclos.autorizarRevisao(usuario, revisaoId, false).versao();
        comandos.auditar(revisaoId, acao, usuario.id(), versao, versao, dados);
    }
    public record Arquivo(byte[] bytes, String mediaType, String extensao, String sha256) { }
    private JsonNode ler(String s) { try { return json.readTree(s); } catch (java.io.IOException e) { throw new IllegalStateException("Exportação ilegível", e); } }
    private static ApiException erro(HttpStatus status, String mensagem) { return new ApiException(status, mensagem); }
}
