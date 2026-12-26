package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** Um comando, seu recibo idempotente e sua auditoria usam a mesma transação. */
@Component
public class ComandosTrabalho {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public ComandosTrabalho(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    void bloquearResponsavel(UsuarioAutenticado usuario) {
        // Serializa comandos do mesmo responsável e a desativação concorrente da conta.
        var contas = jdbc.queryForList("select papel, status, senha_temporaria from usuarios where id = ? for update", usuario.id());
        if (contas.isEmpty() || !usuario.usuarioProduto()
                || !"USUARIO".equals(contas.get(0).get("papel"))
                || !"ATIVO".equals(contas.get(0).get("status"))
                || Boolean.TRUE.equals(contas.get(0).get("senha_temporaria"))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Somente o Assistente técnico responsável, com a conta ativa, pode alterar estes dados. Se precisar, confira seu acesso com o administrador.");
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public <T> T executar(UsuarioAutenticado usuario, UUID chave, String operacao,
                         Object entrada, Class<T> tipo, Supplier<T> efeito) {
        bloquearResponsavel(usuario);
        String conteudo = escrever(entrada);
        var recibos = jdbc.queryForList("select operacao, conteudo, resposta from comandos_trabalho where ator_id = ? and chave = ?",
                usuario.id(), chave);
        if (!recibos.isEmpty()) {
            var recibo = recibos.get(0);
            if (!operacao.equals(recibo.get("operacao")) || !conteudo.equals(recibo.get("conteudo"))) {
                throw new ApiException(HttpStatus.CONFLICT, "Esta tentativa já foi enviada com outros dados. Confira o que foi salvo antes de iniciar uma nova tentativa.");
            }
            try {
                return json.readValue((String) recibo.get("resposta"), tipo);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Recibo de comando ilegível", e);
            }
        }
        T resposta = efeito.get();
        jdbc.update("insert into comandos_trabalho (ator_id, chave, operacao, conteudo, resposta, criado_em) values (?, ?, ?, ?, ?, ?)",
                usuario.id(), chave, operacao, conteudo, escrever(resposta), OffsetDateTime.now(ZoneOffset.UTC));
        return resposta;
    }

    void auditar(UUID agregado, String acao, UUID ator, long anterior, long posterior, Object dados) {
        jdbc.update("""
                insert into auditoria_trabalho (id, agregado_id, acao, ator_id, instante, versao_anterior, versao_posterior, dados)
                values (?, ?, ?, ?, ?, ?, ?, ?)
                """, UUID.randomUUID(), agregado, acao, ator, OffsetDateTime.now(ZoneOffset.UTC), anterior, posterior, escrever(dados));
    }

    List<Evento> eventosDoProjeto(UUID projetoId, boolean agrupados) {
        List<Evento> eventos = jdbc.query("""
                select a.*, u.nome as ator_nome from auditoria_trabalho a join usuarios u on u.id = a.ator_id
                where agregado_id = ? or agregado_id in (select id from fazendas_trabalho where projeto_id = ?)
                    or agregado_id in (select i.id from inventarios i join fazendas_trabalho f on f.id = i.fazenda_id where f.projeto_id = ?)
                    or agregado_id in (select r.id from revisoes r join inventarios i on i.id = r.inventario_id join fazendas_trabalho f on f.id = i.fazenda_id where f.projeto_id = ?)
                    or agregado_id in (select c.id from ciclos c join revisoes r on r.id = c.revisao_id
                        join inventarios i on i.id = r.inventario_id join fazendas_trabalho f on f.id = i.fazenda_id where f.projeto_id = ?)
                order by a.instante, a.id
                """, (rs, linha) -> {
            try {
                return new Evento(rs.getObject("id", UUID.class), rs.getObject("agregado_id", UUID.class), rs.getString("acao"),
                        rs.getObject("ator_id", UUID.class), rs.getObject("instante", OffsetDateTime.class).toInstant(),
                        rs.getLong("versao_anterior"), rs.getLong("versao_posterior"), json.readTree(rs.getString("dados")), rs.getString("ator_nome"));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Evento de auditoria ilegível", e);
            }
        }, projetoId, projetoId, projetoId, projetoId, projetoId);
        return agrupados ? agruparAutosaves(eventos) : List.copyOf(eventos);
    }

    private List<Evento> agruparAutosaves(List<Evento> eventos) {
        List<Evento> apresentados = new java.util.ArrayList<>();
        for (Evento evento : eventos) {
            if (!"SALVAR_CICLO".equals(evento.acao())) { apresentados.add(evento); continue; }
            Evento anterior = apresentados.isEmpty() ? null : apresentados.get(apresentados.size() - 1);
            boolean consecutivo = anterior != null && anterior.acao().equals(evento.acao())
                    && anterior.agregadoId().equals(evento.agregadoId()) && anterior.atorId().equals(evento.atorId())
                    && anterior.dados().path("sessaoEdicao").equals(evento.dados().path("sessaoEdicao"));
            var dados = json.createObjectNode();
            dados.set("sessaoEdicao", evento.dados().path("sessaoEdicao"));
            dados.set("primeiroValor", consecutivo ? anterior.dados().path("primeiroValor") : evento.dados().path("documento"));
            dados.set("ultimoValor", evento.dados().path("documento"));
            dados.put("quantidadeVersoes", consecutivo ? anterior.dados().path("quantidadeVersoes").asInt() + 1 : 1);
            dados.put("primeiroInstante", consecutivo ? anterior.dados().path("primeiroInstante").asText() : evento.instante().toString());
            dados.put("ultimoInstante", evento.instante().toString());
            Evento grupo = new Evento(consecutivo ? anterior.id() : evento.id(), evento.agregadoId(), evento.acao(), evento.atorId(),
                    evento.instante(), consecutivo ? anterior.versaoAnterior() : evento.versaoAnterior(), evento.versaoPosterior(), dados, evento.atorNome());
            if (consecutivo) apresentados.set(apresentados.size() - 1, grupo); else apresentados.add(grupo);
        }
        return List.copyOf(apresentados);
    }

    public record Evento(UUID id, UUID agregadoId, String acao, UUID atorId, Instant instante,
                          long versaoAnterior, long versaoPosterior, JsonNode dados, String atorNome) { }

    private String escrever(Object objeto) {
        try {
            return json.writeValueAsString(objeto);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Não foi possível registrar o comando", e);
        }
    }
}
