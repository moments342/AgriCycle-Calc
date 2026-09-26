package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class RevisoesService {
    private final CiclosService ciclos;
    private final ResultadosCicloService resultados;
    private final PreparacaoEntregaService preparacao;
    private final ComandosTrabalho comandos;
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final InventariosService inventarios;
    private final CopiaRevisao copia;
    public RevisoesService(CiclosService ciclos, ResultadosCicloService resultados, PreparacaoEntregaService preparacao,
                           ComandosTrabalho comandos, JdbcTemplate jdbc, ObjectMapper json, InventariosService inventarios, CopiaRevisao copia) {
        this.ciclos = ciclos; this.resultados = resultados; this.preparacao = preparacao;
        this.comandos = comandos; this.jdbc = jdbc; this.json = json;
        this.inventarios = inventarios;
        this.copia = copia;
    }

    @Transactional
    public Prontidao prontidao(UsuarioAutenticado usuario, UUID id) {
        var revisao = ciclos.autorizarRevisao(usuario, id, false);
        var lista = ciclos.listar(usuario, id).ciclos();
        var previa = resultados.previa(usuario, id);
        var ativos = lista.stream().filter(c -> !"DESCARTADO".equals(c.estado())).toList();
        List<ItemProntidao> checklist = new ArrayList<>();
        checklist.add(new ItemProntidao("SEM_CICLOS_ATIVOS", "Ao menos um Ciclo ativo", !ativos.isEmpty()));
        checklist.add(new ItemProntidao("CICLOS_EM_RASCUNHO", "Todos os Ciclos ativos concluídos", !ativos.isEmpty() && ativos.stream().allMatch(c -> "CONCLUIDO".equals(c.estado()))));
        checklist.add(new ItemProntidao("DADOS_AGRICOLAS_PENDENTES", "Dados agrícolas e distribuição conferidos", ativos.stream().allMatch(c -> c.pendencias().isEmpty())));
        checklist.add(new ItemProntidao("MOTORES_NAO_ATUAIS", "Todos os cálculos aplicáveis atuais", !ativos.isEmpty() && previa.motores().stream().allMatch(m -> Set.of("ATUAL", "NAO_APLICAVEL").contains(m.path("situacao").asText()))));
        checklist.add(new ItemProntidao("SEM_CONTRIBUICOES_NUMERICAS", "Contribuição numérica válida, incluindo zero calculado", !previa.subtotalValidado().isEmpty()));
        checklist.add(new ItemProntidao("PUBLICACAO_BLOQUEADA", "Mapeamentos, declarações, quantidades e períodos válidos", previa.bloqueiosPublicacao().isEmpty()));
        checklist.add(new ItemProntidao("CAPACIDADES_NAO_INTEGRADAS", "Capacidades necessárias de cálculo disponíveis", previa.capacidadesNaoIntegradas().isEmpty()));
        var bloqueios = checklist.stream().filter(i -> !i.atendido()).toList();
        var entrega = preparacao.obter(usuario, id);
        Map<UUID, Long> versoes = new LinkedHashMap<>(); lista.forEach(c -> versoes.put(c.id(), c.versao()));
        return new Prontidao(id, revisao.versao(), versoes, "RASCUNHO".equals(revisao.estado()) && bloqueios.isEmpty(),
                checklist, bloqueios, previa.bloqueiosPublicacao(), entrega.path("preparacaoCompleta").asBoolean(), entrega.path("pendencias"));
    }

    @Transactional
    public JsonNode finalizar(UsuarioAutenticado usuario, UUID id, RevisoesController.Finalizar comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "FINALIZAR_REVISAO/" + id, comando, JsonNode.class, () -> {
            var revisao = ciclos.autorizarRevisao(usuario, id, true);
            var pronta = prontidao(usuario, id);
            if (pronta.revisaoVersao() != comando.versaoEsperada() || !pronta.versoesCiclos().equals(comando.versoesCiclos()))
                throw new ApiException(HttpStatus.CONFLICT, "A Revisão ou seus Ciclos mudaram. Confira a prontidão novamente.");
            if (!pronta.pronta()) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Complete o checklist de prontidão antes de finalizar.");
            var instante = java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC);
            jdbc.update("update revisoes set estado = 'FINALIZADA', rascunho_do_inventario = null, versao = versao + 1, atualizado_em = ? where id = ?", instante, id);
            jdbc.update("update inventarios set revisao_oficial_id = ?, rascunho_ativo_id = null, versao = versao + 1, atualizado_em = ? where id = ?", id, instante, revisao.inventarioId());
            var registro = json.createObjectNode().put("schemaVersao", 1).put("finalizadaEm", instante.toInstant().toString())
                    .put("autorId", usuario.id().toString()).put("autorNome", usuario.nome()).put("exportacaoDisponivel", false);
            registro.set("revisao", json.valueToTree(ciclos.autorizarRevisao(usuario, id, false)));
            registro.set("resultados", json.valueToTree(resultados.previa(usuario, id)));
            registro.set("preparacaoEntrega", preparacao.obter(usuario, id));
            registro.set("versoesCiclos", json.valueToTree(pronta.versoesCiclos()));
            jdbc.update("insert into finalizacoes_revisao (revisao_id, autor_id, finalizada_em, registro) values (?, ?, ?, ?)", id, usuario.id(), instante, registro.toString());
            comandos.auditar(id, "FINALIZAR_REVISAO", usuario.id(), revisao.versao(), revisao.versao() + 1,
                    Map.of("inventarioId", revisao.inventarioId(), "versoesCiclos", pronta.versoesCiclos(), "finalizadaEm", instante));
            return registro;
        });
    }
    @Transactional
    public JsonNode oficial(UsuarioAutenticado usuario, UUID id) {
        var inventario = inventarios.obter(usuario, id);
        if (inventario.revisaoOficialId() == null) throw new ApiException(HttpStatus.NOT_FOUND, "Este Inventário ainda não tem Resultado oficial.");
        return finalizado(usuario, inventario.revisaoOficialId());
    }
    @Transactional
    public JsonNode finalizado(UsuarioAutenticado usuario, UUID id) {
        var revisao = ciclos.autorizarRevisao(usuario, id, false);
        if (!"FINALIZADA".equals(revisao.estado())) throw new ApiException(HttpStatus.CONFLICT, "Esta Revisão ainda não foi finalizada.");
        var registros = jdbc.query("select registro from finalizacoes_revisao where revisao_id = ?", (rs, n) -> {
            try { return json.readTree(rs.getString(1)); } catch (java.io.IOException e) { throw new IllegalStateException("Resultado oficial ilegível", e); }
        }, id);
        if (registros.isEmpty()) throw new ApiException(HttpStatus.CONFLICT, "A Revisão não possui registro de finalização verificável.");
        return registros.get(0);
    }
    @Transactional
    public List<InventariosService.Revisao> listar(UsuarioAutenticado usuario, UUID id) { return inventarios.revisoes(usuario, id); }
    @Transactional
    public InventariosService.Revisao obter(UsuarioAutenticado usuario, UUID id) { return inventarios.revisao(usuario, id); }

    @Transactional
    public InventariosService.Inventario criar(UsuarioAutenticado usuario, UUID id, RevisoesController.NovaRevisao comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "CRIAR_REVISAO/" + id, comando, InventariosService.Inventario.class, () -> {
            var inventario = inventarios.obter(usuario, id);
            if (inventario.bloqueadoParaEdicao() || inventario.versao() != comando.versaoEsperada() || inventario.rascunhoAtivoId() != null)
                throw new ApiException(HttpStatus.CONFLICT, "Confira a versão e o acesso ao Inventário. Só pode existir um rascunho ativo.");
            if (!Objects.equals(inventario.revisaoOficialId(), comando.origemRevisaoId()))
                throw new ApiException(HttpStatus.CONFLICT, "A correção deve partir da Revisão oficial mais recente.");
            var origem = inventario.revisaoOficialId() == null ? null : inventarios.revisao(usuario, inventario.revisaoOficialId());
            if (origem != null && !"FINALIZADA".equals(origem.estado())) throw new ApiException(HttpStatus.CONFLICT, "A origem precisa ser uma Revisão finalizada.");
            UUID nova = copia.criar(usuario, inventario, origem, comando);
            jdbc.update("update inventarios set rascunho_ativo_id = ?, versao = versao + 1, atualizado_em = CURRENT_TIMESTAMP where id = ?", nova, id);
            comandos.auditar(id, "CRIAR_REVISAO", usuario.id(), inventario.versao(), inventario.versao() + 1,
                    Map.of("revisaoId", nova, "origem", origem == null ? "SEM_OFICIAL" : origem.id().toString()));
            return inventarios.obter(usuario, id);
        });
    }
    @Transactional
    public InventariosService.Inventario transicionar(UsuarioAutenticado usuario, UUID id, RevisoesController.AlterarEstado comando, boolean restaurar) {
        String acao = restaurar ? "RESTAURAR_REVISAO" : "DESCARTAR_REVISAO";
        return comandos.executar(usuario, comando.chaveIdempotente(), acao + "/" + id, comando, InventariosService.Inventario.class, () -> {
            var revisao = inventarios.revisao(usuario, id);
            var inventario = inventarios.obter(usuario, revisao.inventarioId());
            if (inventario.bloqueadoParaEdicao() || inventario.versao() != comando.inventarioVersaoEsperada() || revisao.versao() != comando.versaoEsperada())
                throw new ApiException(HttpStatus.CONFLICT, "O Inventário ou a Revisão mudou ou está somente leitura. Recarregue antes de continuar.");
            if (restaurar ? !"DESCARTADA".equals(revisao.estado()) || inventario.rascunhoAtivoId() != null
                    : !"RASCUNHO".equals(revisao.estado()) || !id.equals(inventario.rascunhoAtivoId()))
                throw new ApiException(HttpStatus.CONFLICT, restaurar ? "A restauração exige uma Revisão descartada e nenhum outro rascunho ativo."
                        : "Somente o rascunho ativo pode ser descartado. A Revisão finalizada é imutável.");
            jdbc.update("update revisoes set estado = ?, rascunho_do_inventario = ?, versao = versao + 1, atualizado_em = CURRENT_TIMESTAMP where id = ?",
                    restaurar ? "RASCUNHO" : "DESCARTADA", restaurar ? inventario.id() : null, id);
            jdbc.update("update inventarios set rascunho_ativo_id = ?, versao = versao + 1, atualizado_em = CURRENT_TIMESTAMP where id = ?", restaurar ? id : null, inventario.id());
            comandos.auditar(id, acao, usuario.id(), revisao.versao(), revisao.versao() + 1, Map.of("inventarioId", inventario.id(), "estadoAnterior", revisao.estado(), "estadoPosterior", restaurar ? "RASCUNHO" : "DESCARTADA"));
            return inventarios.obter(usuario, inventario.id());
        });
    }
    public record ItemProntidao(String codigo, String mensagem, boolean atendido) { }
    public record Prontidao(UUID revisaoId, long revisaoVersao, Map<UUID, Long> versoesCiclos, boolean pronta,
                            List<ItemProntidao> checklist, List<ItemProntidao> bloqueios, List<String> motivosPublicacao,
                            boolean preparacaoCompleta, JsonNode pendenciasEntrega) { }
}
