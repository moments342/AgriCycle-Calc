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

    @Transactional(propagation = Propagation.MANDATORY)
    public <T> T executar(UsuarioAutenticado usuario, UUID chave, String operacao,
                         Object entrada, Class<T> tipo, Supplier<T> efeito) {
        // Serializa comandos do mesmo responsável e a desativação concorrente da conta.
        var contas = jdbc.queryForList("select papel, status, senha_temporaria from usuarios where id = ? for update", usuario.id());
        if (contas.isEmpty() || !usuario.usuarioProduto()
                || !"USUARIO".equals(contas.get(0).get("papel"))
                || !"ATIVO".equals(contas.get(0).get("status"))
                || Boolean.TRUE.equals(contas.get(0).get("senha_temporaria"))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Apenas o Assistente técnico ativo pode alterar seu trabalho.");
        }
        String conteudo = escrever(entrada);
        var recibos = jdbc.queryForList("select operacao, conteudo, resposta from comandos_trabalho where ator_id = ? and chave = ?",
                usuario.id(), chave);
        if (!recibos.isEmpty()) {
            var recibo = recibos.get(0);
            if (!operacao.equals(recibo.get("operacao")) || !conteudo.equals(recibo.get("conteudo"))) {
                throw new ApiException(HttpStatus.CONFLICT, "Este comando já foi usado com outro conteúdo.");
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

    List<Evento> eventosDoProjeto(UUID projetoId) {
        return jdbc.query("""
                select * from auditoria_trabalho
                where agregado_id = ? or agregado_id in (select id from fazendas_trabalho where projeto_id = ?)
                    or agregado_id in (select i.id from inventarios i join fazendas_trabalho f on f.id = i.fazenda_id where f.projeto_id = ?)
                order by instante, id
                """, (rs, linha) -> {
            try {
                return new Evento(rs.getObject("id", UUID.class), rs.getObject("agregado_id", UUID.class), rs.getString("acao"),
                        rs.getObject("ator_id", UUID.class), rs.getObject("instante", OffsetDateTime.class).toInstant(),
                        rs.getLong("versao_anterior"), rs.getLong("versao_posterior"), json.readTree(rs.getString("dados")));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Evento de auditoria ilegível", e);
            }
        }, projetoId, projetoId, projetoId);
    }

    public record Evento(UUID id, UUID agregadoId, String acao, UUID atorId, Instant instante,
                          long versaoAnterior, long versaoPosterior, JsonNode dados) { }

    private String escrever(Object objeto) {
        try {
            return json.writeValueAsString(objeto);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Não foi possível registrar o comando", e);
        }
    }
}
