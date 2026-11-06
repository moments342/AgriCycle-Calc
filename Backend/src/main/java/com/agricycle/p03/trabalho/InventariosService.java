package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.HashSet;

@Service
public class InventariosService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final ComandosTrabalho comandos;
    private final FazendasTrabalhoService fazendas;
    private final TrabalhoService projetos;
    private final ContextosInventario contextos;

    public InventariosService(JdbcTemplate jdbc, ObjectMapper json, ComandosTrabalho comandos,
                              FazendasTrabalhoService fazendas, TrabalhoService projetos, ContextosInventario contextos) {
        this.jdbc = jdbc; this.json = json; this.comandos = comandos; this.fazendas = fazendas; this.projetos = projetos;
        this.contextos = contextos;
    }

    @Transactional
    public Inventario criar(UsuarioAutenticado usuario, UUID fazendaId, InventariosController.NovoInventario comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "CRIAR_INVENTARIO/" + fazendaId, comando, Inventario.class, () -> {
            var fazenda = fazendas.obter(usuario, fazendaId);
            var projeto = projetos.projeto(usuario, fazenda.projetoId());
            if (projeto.arquivado() || fazenda.arquivado()) throw new ApiException(HttpStatus.CONFLICT, "Este cadastro está arquivado. Restaure-o para voltar a editar; os dados existentes continuam disponíveis para consulta.");
            if (fazenda.versao() != comando.versaoEsperada()) throw new ApiException(HttpStatus.CONFLICT, "A Fazenda foi alterada desde que você abriu esta tela. Use a opção de recarregar os dados, confira os campos e confirme novamente.");
            validarPreparacao(fazenda, comando);
            UUID id = UUID.randomUUID();
            UUID revisaoId = UUID.randomUUID();
            OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
            var contexto = contextos.preparar(fazenda, comando.talhaoIds(), comando.condicaoClimatica());
            if (comando.solo() != null) contexto.set("solo", json.valueToTree(comando.solo()));
            if (comando.personalizacaoPrecipitacao() != null) { comando.personalizacaoPrecipitacao().validar(java.util.Set.of("precipitacao")); contexto.set("personalizacaoPrecipitacao", json.valueToTree(comando.personalizacaoPrecipitacao())); }
            if (comando.precipitacaoNecessaria() != null) contexto.set("precipitacaoNecessaria", json.valueToTree(comando.precipitacaoNecessaria()));
            if (comando.precipitacao() != null) contexto.set("precipitacao", json.valueToTree(comando.precipitacao()));
            if (comando.solosTalhoes() != null) for (var ajuste : comando.solosTalhoes()) {
                for (JsonNode talhao : contexto.path("talhoes")) if (talhao.path("id").asText().equals(ajuste.talhaoId().toString()))
                    ((com.fasterxml.jackson.databind.node.ObjectNode) talhao).set("solo", json.valueToTree(ajuste.solo()));
            }
            ContextosInventario.migrarPersonalizacao(contexto);
            jdbc.update("""
                    insert into inventarios (id, fazenda_id, nome, nome_ativo, versao, criado_em, atualizado_em)
                    values (?, ?, ?, ?, 1, ?, ?)
                    """, id, fazendaId, comando.nome().strip(), comando.nome().strip().toLowerCase(Locale.ROOT), agora, agora);
            jdbc.update("""
                    insert into revisoes (id, inventario_id, numero, estado, rascunho_do_inventario, nome,
                        data_inicial, data_final, modo_territorial, schema_versao, contexto, versao, autor_id, criado_em, atualizado_em)
                    values (?, ?, 1, 'RASCUNHO', ?, ?, ?, ?, ?, 2, ?, 1, ?, ?, ?)
                    """, revisaoId, id, id, comando.nome().strip(), comando.dataInicial(), comando.dataFinal(),
                    comando.modoTerritorial().name(), contexto.toString(), usuario.id(), agora, agora);
            for (UUID talhaoId : comando.talhaoIds()) jdbc.update("insert into revisao_talhoes (revisao_id, talhao_id) values (?, ?)", revisaoId, talhaoId);
            jdbc.update("update inventarios set rascunho_ativo_id = ? where id = ?", revisaoId, id);
            jdbc.update("update fazendas_trabalho set versao = versao + 1, atualizado_em = ? where id = ?", agora, fazendaId);
            Inventario criado = ler(id);
            comandos.auditar(id, "CRIAR_INVENTARIO", usuario.id(), 0, 1, criado);
            comandos.auditar(fazendaId, "ADICIONAR_INVENTARIO", usuario.id(), fazenda.versao(), fazenda.versao() + 1, Map.of("inventarioId", id));
            return criado;
        });
    }

    private void validarPreparacao(FazendasTrabalhoService.Fazenda fazenda, InventariosController.NovoInventario comando) {
        if (comando.personalizacaoPrecipitacao() == null) validarDadoAmbiental(comando.precipitacao(), "mm/ano", null);
        validarSolo(comando.solo());
        if (comando.dataFinal().isBefore(comando.dataInicial())) throw new ApiException(HttpStatus.BAD_REQUEST, "A data final está antes da data inicial. Confira as duas datas; o período pode começar e terminar no mesmo dia.");
        boolean comTalhoes = comando.modoTerritorial() == InventariosController.ModoTerritorial.COM_TALHOES;
        if (comTalhoes == comando.talhaoIds().isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST,
                comTalhoes ? "Selecione ao menos um Talhão." : "Este Inventário está organizado sem Talhões. Retire a seleção de Talhões ou escolha a organização com Talhões.");
        var selecionados = new HashSet<>(comando.talhaoIds());
        if (selecionados.size() != comando.talhaoIds().size()
                || !fazenda.talhoes().stream().map(FazendasTrabalhoService.Talhao::id).toList().containsAll(selecionados)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selecione apenas Talhões desta Fazenda, sem repetir o mesmo Talhão.");
        }
        if (comando.solosTalhoes() != null) {
            comando.solosTalhoes().forEach(ajuste -> validarSolo(ajuste.solo()));
            var ajustes = comando.solosTalhoes().stream().map(InventariosController.SoloTalhao::talhaoId).toList();
            if (ajustes.size() != new HashSet<>(ajustes).size() || !selecionados.containsAll(ajustes))
                throw new ApiException(HttpStatus.BAD_REQUEST, "Informe ajustes de solo apenas para Talhões distintos selecionados nesta Revisão.");
        }
        if (!jdbc.queryForList("select id from inventarios where fazenda_id = ? and nome_ativo = ?",
                fazenda.id(), comando.nome().strip().toLowerCase(Locale.ROOT)).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "Já existe um Inventário ativo com esse nome nesta Fazenda. Escolha outro nome para diferenciá-los.");
        }
    }

    private void validarSolo(InventariosController.Solo solo) {
        if (solo == null) return;
        if (solo.personalizacao() != null) solo.personalizacao().validar(java.util.Set.of("ph"));
        if (solo.personalizacaoNitrogenio() != null) solo.personalizacaoNitrogenio().validar(FatoresSoloNitrogenio.SOLO);
        if (solo.personalizacaoNitrogenio() == null) validarDadoAmbiental(solo.teorArgilaPercentual(), "%", new java.math.BigDecimal("100"));
        if (solo.personalizacaoNitrogenio() == null) validarDadoAmbiental(solo.carbonoOrganicoSolo(), "t C/ha", null);
        if (solo.ph() == null && solo.phNecessario() == null && solo.teorArgilaPercentual() == null && solo.carbonoOrganicoSolo() == null && solo.personalizacao() == null && solo.personalizacaoNitrogenio() == null && solo.dadosNecessarios() == null)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe ao menos um dado de solo.");
    }

    private void validarDadoAmbiental(InventariosController.DadoAmbiental dado, String unidade, java.math.BigDecimal maximo) {
        if (dado == null) return;
        if (dado.valor() == null || !dado.valor().matches("\\d{1,18}(\\.\\d{1,6})?")) throw new ApiException(HttpStatus.BAD_REQUEST, "Confira o valor do dado ambiental.");
        if (!unidade.equals(dado.unidade()) || (maximo != null && new java.math.BigDecimal(dado.valor()).compareTo(maximo) > 0))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Confira a unidade e os limites do dado ambiental: " + unidade + ".");
    }

    @Transactional
    public JsonNode conferirContexto(UsuarioAutenticado usuario, UUID fazendaId) {
        var fazenda = fazendas.obter(usuario, fazendaId);
        return contextos.preparar(fazenda, fazenda.talhoes().stream().map(FazendasTrabalhoService.Talhao::id).toList(), null);
    }

    @Transactional(readOnly = true)
    public List<Inventario> listar(UsuarioAutenticado usuario, UUID fazendaId) {
        autorizarFazenda(usuario, fazendaId);
        return jdbc.query("select id from inventarios where fazenda_id = ? order by criado_em desc, id",
                (rs, linha) -> rs.getObject("id", UUID.class), fazendaId).stream().map(this::ler).toList();
    }

    @Transactional(readOnly = true)
    public List<Inventario> acessiveis(UsuarioAutenticado usuario) {
        String filtro = usuario.administrador() ? "" : " where p.responsavel_id = ?";
        Object[] parametros = usuario.administrador() ? new Object[0] : new Object[] { usuario.id() };
        return jdbc.query("select i.id from inventarios i join fazendas_trabalho f on f.id = i.fazenda_id join projetos p on p.id = f.projeto_id"
                + filtro + " order by i.criado_em desc, i.id", (rs, linha) -> rs.getObject(1, UUID.class), parametros).stream().map(this::ler).toList();
    }

    @Transactional
    public Inventario obter(UsuarioAutenticado usuario, UUID id) {
        Inventario inventario = autorizarInventario(usuario, id);
        if (usuario.administrador()) comandos.auditar(id, "CONSULTAR_INVENTARIO", usuario.id(), inventario.versao(), inventario.versao(), Map.of());
        return inventario;
    }

    Inventario autorizarInventario(UsuarioAutenticado usuario, UUID id) {
        Inventario inventario = ler(id);
        autorizarFazenda(usuario, inventario.fazendaId());
        return inventario;
    }

    private void autorizarFazenda(UsuarioAutenticado usuario, UUID id) {
        var pais = jdbc.query("select projeto_id from fazendas_trabalho where id = ?", (rs, linha) -> rs.getObject(1, UUID.class), id);
        if (pais.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "Não encontramos esta Fazenda. Volte à lista e confira o cadastro.");
        projetos.projeto(usuario, pais.get(0));
    }

    @Transactional
    public Inventario arquivar(UsuarioAutenticado usuario, UUID id, TrabalhoController.Arquivamento comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "ARQUIVAMENTO_INVENTARIO/" + id, comando, Inventario.class, () -> {
            Inventario atual = obter(usuario, id);
            var fazenda = fazendas.obter(usuario, atual.fazendaId());
            if (fazenda.bloqueadoParaEdicao()) throw new ApiException(HttpStatus.CONFLICT, "Restaure a Fazenda e o Projeto antes de alterar o Inventário.");
            if (atual.versao() != comando.versaoEsperada()) throw new ApiException(HttpStatus.CONFLICT, "O Inventário mudou desde que você abriu esta tela. Confira os dados mais recentes antes de confirmar novamente.");
            if (atual.arquivado() == comando.arquivado()) throw new ApiException(HttpStatus.CONFLICT, "O Inventário já está na situação solicitada. Confira a lista atualizada antes de tentar novamente.");
            String nome = comando.novoNome() == null || comando.novoNome().isBlank() ? atual.nome() : comando.novoNome().strip();
            if (comando.arquivado() && !nome.equals(atual.nome())) throw new ApiException(HttpStatus.BAD_REQUEST, "Mantenha o nome atual para arquivar. Você poderá escolher outro nome ao desarquivar o cadastro.");
            if (!comando.arquivado() && !jdbc.queryForList("select id from inventarios where fazenda_id = ? and nome_ativo = ? and id <> ?",
                    atual.fazendaId(), nome.toLowerCase(Locale.ROOT), id).isEmpty()) throw new ApiException(HttpStatus.CONFLICT, "Já existe um Inventário ativo com esse nome nesta Fazenda. Escolha outro nome para diferenciá-los.");
            jdbc.update("update inventarios set arquivado = ?, nome = ?, nome_ativo = ?, versao = versao + 1, atualizado_em = ? where id = ?",
                    comando.arquivado(), nome, comando.arquivado() ? null : nome.toLowerCase(Locale.ROOT), OffsetDateTime.now(ZoneOffset.UTC), id);
            Inventario resultado = ler(id);
            comandos.auditar(id, comando.arquivado() ? "ARQUIVAR_INVENTARIO" : "DESARQUIVAR_INVENTARIO", usuario.id(), atual.versao(), resultado.versao(), Map.of("antes", atual, "depois", resultado));
            return resultado;
        });
    }

    private Inventario ler(UUID id) {
        var encontrados = jdbc.query("select i.*, f.projeto_id, (i.arquivado or f.arquivado or p.arquivado or u.status <> 'ATIVO' or u.papel <> 'USUARIO' or u.senha_temporaria) as bloqueado_para_edicao from inventarios i join fazendas_trabalho f on f.id = i.fazenda_id join projetos p on p.id = f.projeto_id join usuarios u on u.id = p.responsavel_id where i.id = ?", (rs, linha) -> new Inventario(id,
                rs.getObject("fazenda_id", UUID.class), rs.getObject("projeto_id", UUID.class), rs.getBoolean("arquivado"), rs.getLong("versao"),
                rs.getObject("rascunho_ativo_id", UUID.class), rs.getObject("revisao_oficial_id", UUID.class), null, rs.getBoolean("bloqueado_para_edicao"), rs.getString("nome")), id);
        if (encontrados.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "Não encontramos este Inventário. Volte à Fazenda e confira a lista de Inventários.");
        Inventario inventario = encontrados.get(0);
        UUID revisaoId = inventario.rascunhoAtivoId() != null ? inventario.rascunhoAtivoId() : inventario.revisaoOficialId();
        if (revisaoId == null) revisaoId = jdbc.queryForObject("select id from revisoes where inventario_id = ? order by numero desc fetch first 1 row only", UUID.class, id);
        return new Inventario(id, inventario.fazendaId(), inventario.projetoId(), inventario.arquivado(), inventario.versao(), inventario.rascunhoAtivoId(), inventario.revisaoOficialId(), lerRevisao(revisaoId), inventario.bloqueadoParaEdicao(), inventario.nome());
    }

    /** Reusa a autorização existente sem gerar eventos de consulta durante o diagnóstico. */
    ConsultaRevisao revisaoParaDiagnostico(UsuarioAutenticado usuario, UUID id) {
        var revisao = lerRevisao(id);
        var inventario = ler(revisao.inventarioId());
        autorizarFazenda(usuario, inventario.fazendaId());
        return new ConsultaRevisao(revisao, usuario.administrador() || inventario.bloqueadoParaEdicao()
                || !id.equals(inventario.rascunhoAtivoId()));
    }
    record ConsultaRevisao(Revisao revisao, boolean somenteLeitura) { }

    @Transactional
    public Revisao revisao(UsuarioAutenticado usuario, UUID id) {
        var revisao = autorizarRevisao(usuario, id);
        if (usuario.administrador()) comandos.auditar(id, "CONSULTAR_REVISAO", usuario.id(), revisao.versao(), revisao.versao(), Map.of());
        return revisao;
    }

    Revisao autorizarRevisao(UsuarioAutenticado usuario, UUID id) {
        var revisao = lerRevisao(id);
        autorizarInventario(usuario, revisao.inventarioId());
        return revisao;
    }

    @Transactional
    public List<Revisao> revisoes(UsuarioAutenticado usuario, UUID id) {
        autorizarInventario(usuario, id);
        return jdbc.query("select id from revisoes where inventario_id = ? order by numero desc", (rs, n) -> rs.getObject(1, UUID.class), id)
                .stream().map(this::lerRevisao).toList();
    }

    private Revisao lerRevisao(UUID revisaoId) {
        var encontradas = jdbc.query("select * from revisoes where id = ?", (rs, linha) -> {
            try {
                return new Revisao(revisaoId, rs.getObject("inventario_id", UUID.class), rs.getInt("numero"), rs.getString("estado"), rs.getString("nome"),
                        rs.getObject("data_inicial", LocalDate.class), rs.getObject("data_final", LocalDate.class),
                        rs.getString("modo_territorial"), rs.getInt("schema_versao"), json.readTree(rs.getString("contexto")),
                        rs.getLong("versao"), rs.getObject("autor_id", UUID.class), rs.getObject("criado_em", OffsetDateTime.class).toInstant(), rs.getObject("origem_id", UUID.class));
            } catch (JsonProcessingException e) { throw new IllegalStateException("Contexto do Inventário ilegível", e); }
        }, revisaoId);
        if (encontradas.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "Não encontramos esta Revisão. Abra o histórico do Inventário e confira as revisões disponíveis.");
        return encontradas.get(0);
    }

    public record Inventario(UUID id, UUID fazendaId, UUID projetoId, boolean arquivado, long versao, UUID rascunhoAtivoId, UUID revisaoOficialId, Revisao revisao, boolean bloqueadoParaEdicao, String nome) { }
    public record Revisao(UUID id, UUID inventarioId, int numero, String estado, String nome, LocalDate dataInicial,
                           LocalDate dataFinal, String modoTerritorial, int schemaVersao, JsonNode contexto, long versao,
                           UUID autorId, Instant criadoEm, UUID origemId) { }
}
