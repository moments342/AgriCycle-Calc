package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

@Service
public class PreparacaoEntregaService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final CiclosService ciclos;
    private final ResultadosCicloService resultados;
    private final ComandosTrabalho comandos;
    public PreparacaoEntregaService(JdbcTemplate jdbc, ObjectMapper json, CiclosService ciclos, ResultadosCicloService resultados, ComandosTrabalho comandos) {
        this.jdbc = jdbc; this.json = json; this.ciclos = ciclos; this.resultados = resultados; this.comandos = comandos;
    }
    @Transactional
    public JsonNode obter(UsuarioAutenticado usuario, UUID id) {
        var revisao = ciclos.autorizarRevisao(usuario, id, false);
        if (usuario.administrador()) comandos.auditar(id, "CONSULTAR_PREPARACAO_ENTREGA", usuario.id(), revisao.versao(), revisao.versao(), Map.of());
        var previa = resultados.previa(usuario, id);
        var registros = jdbc.query("select p.registro from preparacao_entrega p where p.revisao_id = ? and p.versao = (select max(v.versao) from preparacao_entrega v where v.revisao_id = p.revisao_id and v.chave = p.chave) order by p.chave",
                (rs, n) -> ler(rs.getString(1)), id);
        ObjectNode resposta = json.createObjectNode().put("revisaoId", id.toString()).put("revisaoVersao", revisao.versao()).put("schemaVersao", 1);
        resposta.set("campos", json.valueToTree(ContratoPreparacaoEntrega.CAMPOS_ATIVOS));
        JsonNode dataset = registros.stream().filter(r -> "dataset".equals(r.path("chave").asText())).findFirst().orElse(json.createObjectNode());
        resposta.set("dados", dataset.has("dados") ? dataset.path("dados") : json.createObjectNode());
        if (dataset.has("autorId")) { resposta.set("autorId", dataset.path("autorId")); resposta.set("autorNome", dataset.path("autorNome")); resposta.set("atualizadoEm", dataset.path("atualizadoEm")); }
        var qualidades = resposta.putArray("qualidades");
        Map<String, JsonNode> porFluxo = new HashMap<>();
        for (var registro : registros) if (!"dataset".equals(registro.path("chave").asText())) {
            ObjectNode qualidade = registro.deepCopy();
            boolean atual = previa.contribuicoes().stream().anyMatch(c -> c.equals(qualidade.path("contribuicao"))) && revisao.contexto().equals(qualidade.path("contextoRevisao"));
            qualidade.put("atual", atual); qualidades.add(qualidade);
            if (atual) porFluxo.put(registro.path("chave").asText(), registro.path("dados"));
        }
        var pendencias = resposta.putArray("pendencias");
        for (var campo : ContratoPreparacaoEntrega.CAMPOS_ATIVOS) if (!campo.grupo().equals("qualidade")) {
            if (!ContratoPreparacaoEntrega.completo(campo, resposta.path("dados").path(campo.grupo()).path(campo.codigo()))) pendencia(pendencias, campo, null);
        }
        resposta.put("metadadosCompletos", pendencias.isEmpty());
        for (var contribuicao : previa.contribuicoes()) {
            String fluxo = contribuicao.path("id").asText();
            var qualidade = porFluxo.getOrDefault(fluxo, json.createObjectNode());
            for (var campo : ContratoPreparacaoEntrega.CAMPOS_ATIVOS) if (campo.grupo().equals("qualidade") && !ContratoPreparacaoEntrega.completo(campo, qualidade.path(campo.codigo()))) pendencia(pendencias, campo, fluxo);
        }
        resposta.put("preparacaoCompleta", pendencias.isEmpty());
        return resposta;
    }
    @Transactional
    public JsonNode salvar(UsuarioAutenticado usuario, UUID revisaoId, UUID contribuicaoId, PreparacaoEntregaController.Salvar comando) {
        String chave = contribuicaoId == null ? "dataset" : contribuicaoId.toString();
        return comandos.executar(usuario, comando.chaveIdempotente(), "PREPARAR_ENTREGA/" + revisaoId + "/" + chave, comando, JsonNode.class, () -> {
            var revisao = ciclos.autorizarRevisao(usuario, revisaoId, true);
            if (revisao.versao() != comando.versaoEsperada()) throw new ApiException(HttpStatus.CONFLICT, "A Revisão mudou desde que você abriu esta tela. Confira os dados salvos e compare suas alterações antes de tentar salvar novamente.");
            ContratoPreparacaoEntrega.validar(comando.dados(), contribuicaoId != null);
            var registro = json.createObjectNode().put("chave", chave).put("autorId", usuario.id().toString()).put("autorNome", usuario.nome()).put("atualizadoEm", Instant.now().toString()).put("versao", revisao.versao() + 1);
            var anteriores = jdbc.query("select registro from preparacao_entrega where revisao_id = ? and chave = ? order by versao desc fetch first 1 row only",
                    (rs, n) -> ler(rs.getString(1)).path("dados"), revisaoId, chave);
            registro.set("dados", ContratoPreparacaoEntrega.preservarHistoricos(comando.dados(),
                    anteriores.isEmpty() ? json.createObjectNode() : anteriores.get(0), contribuicaoId != null));
            if (contribuicaoId != null) {
                var contribuicao = resultados.previa(usuario, revisaoId).contribuicoes().stream().filter(c -> chave.equals(c.path("id").asText())).findFirst()
                        .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "A contribuição não está atual nesta Revisão. Confira a prévia."));
                registro.set("contribuicao", contribuicao); registro.set("contextoRevisao", revisao.contexto());
            }
            jdbc.update("insert into preparacao_entrega (revisao_id, chave, versao, registro) values (?, ?, ?, ?)", revisaoId, chave, revisao.versao() + 1, registro.toString());
            jdbc.update("update revisoes set versao = versao + 1, atualizado_em = CURRENT_TIMESTAMP where id = ?", revisaoId);
            comandos.auditar(revisao.inventarioId(), contribuicaoId == null ? "SALVAR_METADADOS_ENTREGA" : "SALVAR_QUALIDADE_FLUXO", usuario.id(), revisao.versao(), revisao.versao() + 1,
                    Map.of("revisaoId", revisaoId, "registro", registro));
            return obter(usuario, revisaoId);
        });
    }
    private void pendencia(ArrayNode pendencias, ContratoPreparacaoEntrega.Campo campo, String fluxo) {
        var p = pendencias.addObject().put("campo", campo.codigo()).put("grupo", campo.grupo()).put("mensagem", "Complete: " + campo.rotulo())
                .put("secao", fluxo == null ? "EXPORTACOES" : "RESULTADOS");
        if (fluxo != null) p.put("contribuicaoId", fluxo);
    }
    private JsonNode ler(String valor) { try { return json.readTree(valor); } catch (java.io.IOException e) { throw new IllegalStateException("Preparação ilegível", e); } }
}
