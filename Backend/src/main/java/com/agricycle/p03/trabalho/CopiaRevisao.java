package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.time.*;
import java.util.*;

/** Copia entradas para uma nova identidade; nunca consulta nem copia resultados de motores. */
@Component
class CopiaRevisao {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final CiclosService ciclos;
    private final ContextosInventario contextos;
    private final FazendasTrabalhoService fazendas;
    private final ComandosTrabalho comandos;
    CopiaRevisao(JdbcTemplate jdbc, ObjectMapper json, CiclosService ciclos, ContextosInventario contextos, FazendasTrabalhoService fazendas, ComandosTrabalho comandos) {
        this.jdbc = jdbc; this.json = json; this.ciclos = ciclos; this.contextos = contextos; this.fazendas = fazendas; this.comandos = comandos;
    }

    UUID criar(UsuarioAutenticado usuario, InventariosService.Inventario inventario, InventariosService.Revisao origem, RevisoesController.NovaRevisao comando) {
        var fazenda = fazendas.obter(usuario, inventario.fazendaId());
        var preparacao = comando.preparacao();
        if (origem == null && preparacao == null) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Informe o período da nova Revisão e escolha se ela será organizada com ou sem Talhões.");
        if (origem != null && preparacao != null) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "A correção deve começar com os dados da Revisão oficial. Confira e atualize as referências depois de criar a cópia.");
        List<UUID> selecionados = new ArrayList<>();
        if (origem != null) origem.contexto().path("talhoes").forEach(t -> selecionados.add(UUID.fromString(t.path("id").asText())));
        else selecionados.addAll(preparacao.talhaoIds());
        LocalDate inicio = origem == null ? preparacao.dataInicial() : origem.dataInicial();
        LocalDate fim = origem == null ? preparacao.dataFinal() : origem.dataFinal();
        String modo = origem == null ? preparacao.modoTerritorial().name() : origem.modoTerritorial();
        if (fim.isBefore(inicio) || "COM_TALHOES".equals(modo) == selecionados.isEmpty() || new HashSet<>(selecionados).size() != selecionados.size()
                || !fazenda.talhoes().stream().map(FazendasTrabalhoService.Talhao::id).toList().containsAll(selecionados))
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Confira o período e selecione Talhões distintos desta Fazenda.");
        var clima = origem == null ? preparacao.condicaoClimatica() : origem.contexto().path("condicaoClimatica").isTextual()
                ? InventariosController.Clima.valueOf(origem.contexto().path("condicaoClimatica").asText()) : null;
        var contexto = contextos.preparar(fazenda, selecionados, clima);
        if (origem != null) {
            for (String campo : List.of("solo", "precipitacao")) if (origem.contexto().has(campo)) contexto.set(campo, origem.contexto().path(campo));
            for (var t : contexto.path("talhoes")) for (var anterior : origem.contexto().path("talhoes"))
                if (t.path("id").equals(anterior.path("id")) && anterior.hasNonNull("solo")) ((ObjectNode) t).set("solo", anterior.path("solo"));
        }
        UUID id = UUID.randomUUID(); var agora = OffsetDateTime.now(ZoneOffset.UTC);
        int numero = jdbc.queryForObject("select coalesce(max(numero), 0) + 1 from revisoes where inventario_id = ?", Integer.class, inventario.id());
        jdbc.update("""
                insert into revisoes (id, inventario_id, numero, origem_id, estado, rascunho_do_inventario, nome,
                    data_inicial, data_final, modo_territorial, schema_versao, contexto, versao, autor_id, criado_em, atualizado_em)
                values (?, ?, ?, ?, 'RASCUNHO', ?, ?, ?, ?, ?, 1, ?, 1, ?, ?, ?)
                """, id, inventario.id(), numero, origem == null ? null : origem.id(), inventario.id(), origem == null ? inventario.nome() : origem.nome(),
                inicio, fim, modo, contexto.toString(), usuario.id(), agora, agora);
        for (UUID talhao : selecionados) jdbc.update("insert into revisao_talhoes (revisao_id, talhao_id) values (?, ?)", id, talhao);
        if (origem != null) { copiarCiclos(usuario, origem.id(), id, comando.chaveIdempotente(), agora); copiarMetadados(origem.id(), id); }
        return id;
    }
    private void copiarCiclos(UsuarioAutenticado usuario, UUID origem, UUID destino, UUID sessao, OffsetDateTime agora) {
        var registros = jdbc.queryForList("select c.id, c.numero, d.documento from ciclos c join documentos_ciclo d on d.ciclo_id = c.id and d.versao = c.documento_versao where c.revisao_id = ? order by c.numero", origem);
        Map<UUID, UUID> identidades = new LinkedHashMap<>(); registros.forEach(r -> identidades.put((UUID) r.get("id"), UUID.randomUUID()));
        for (var r : registros) {
            UUID anterior = (UUID) r.get("id"), id = identidades.get(anterior);
            ObjectNode original = ler((String) r.get("documento"));
            ObjectNode documento = json.valueToTree(ciclos.migrarDocumento(original));
            for (var ocupacao : documento.path("ocupacoes")) {
                UUID par = UUID.fromString(ocupacao.path("cicloId").asText());
                if (!identidades.containsKey(par)) throw new ApiException(HttpStatus.CONFLICT, "Uma declaração de ocupação se refere a um Ciclo de outra Revisão. Confira os Ciclos relacionados antes de copiar.");
                ((ObjectNode) ocupacao).put("cicloId", identidades.get(par).toString());
            }
            jdbc.update("insert into ciclos (id, revisao_id, numero, origem_id, estado, versao, documento_versao, criado_em, atualizado_em) values (?, ?, ?, ?, 'RASCUNHO', 1, 1, ?, ?)", id, destino, r.get("numero"), anterior, agora, agora);
            jdbc.update("insert into documentos_ciclo (ciclo_id, versao, schema_versao, documento, autor_id, sessao_edicao, criado_em) values (?, 1, ?, ?, ?, ?, ?)", id, documento.path("schemaVersao").asInt(), documento.toString(), usuario.id(), sessao, agora);
            comandos.auditar(id, "COPIAR_CICLO_REVISAO", usuario.id(), 0, 1, Map.of("origemId", anterior, "revisaoId", destino,
                    "schemaAnterior", original.path("schemaVersao").asInt(), "schemaPosterior", documento.path("schemaVersao").asInt()));
        }
    }
    private void copiarMetadados(UUID origem, UUID destino) {
        var registros = jdbc.query("select registro from preparacao_entrega where revisao_id = ? and chave = 'dataset' order by versao desc fetch first 1 row only", (rs, n) -> ler(rs.getString(1)), origem);
        if (registros.isEmpty()) return;
        var registro = registros.get(0).put("origemRevisaoId", origem.toString()).put("versao", 1);
        jdbc.update("insert into preparacao_entrega (revisao_id, chave, versao, registro) values (?, 'dataset', 1, ?)", destino, registro.toString());
    }
    private ObjectNode ler(String valor) { try { return (ObjectNode) json.readTree(valor); } catch (java.io.IOException e) { throw new IllegalStateException("Documento de origem ilegível", e); } }
}
