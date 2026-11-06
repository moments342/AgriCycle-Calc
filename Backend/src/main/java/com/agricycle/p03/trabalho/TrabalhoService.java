package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class TrabalhoService {
    private final JdbcTemplate jdbc;
    private final ComandosTrabalho comandos;
    private static final RowMapper<Projeto> PROJETO = (rs, linha) -> new Projeto(
            rs.getObject("id", UUID.class), rs.getObject("responsavel_id", UUID.class),
            rs.getString("nome"), rs.getBoolean("arquivado"), rs.getLong("versao"), rs.getBoolean("bloqueado_para_edicao"));
    private static final String CONSULTA = "select p.*, (p.arquivado or u.status <> 'ATIVO' or u.papel <> 'USUARIO' or u.senha_temporaria) as bloqueado_para_edicao from projetos p join usuarios u on u.id = p.responsavel_id";

    public TrabalhoService(JdbcTemplate jdbc, ComandosTrabalho comandos) {
        this.jdbc = jdbc;
        this.comandos = comandos;
    }

    @Transactional(readOnly = true)
    public List<Projeto> projetos(UsuarioAutenticado usuario) {
        if (usuario.administrador()) {
            return jdbc.query(CONSULTA + " order by p.nome, p.id", PROJETO);
        }
        return jdbc.query(CONSULTA + " where p.responsavel_id = ? order by p.nome, p.id", PROJETO, usuario.id());
    }

    @Transactional(readOnly = true)
    public Projeto projeto(UsuarioAutenticado usuario, UUID id) {
        var encontrados = jdbc.query(CONSULTA + " where p.id = ?", PROJETO, id);
        if (encontrados.isEmpty() || (!usuario.administrador() && !encontrados.get(0).responsavelId().equals(usuario.id()))) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Não encontramos este Projeto. Volte à lista de Projetos e confira seu acesso.");
        }
        return encontrados.get(0);
    }

    @Transactional
    public Projeto consultarProjeto(UsuarioAutenticado usuario, UUID id) {
        Projeto encontrado = projeto(usuario, id);
        if (usuario.administrador()) comandos.auditar(id, "CONSULTAR_PROJETO", usuario.id(), encontrado.versao(), encontrado.versao(), java.util.Map.of());
        return encontrado;
    }

    @Transactional
    public List<ComandosTrabalho.Evento> auditoria(UsuarioAutenticado usuario, UUID id, boolean agruparAutosaves) {
        Projeto encontrado = projeto(usuario, id);
        if (usuario.administrador()) comandos.auditar(id, "CONSULTAR_AUDITORIA", usuario.id(), encontrado.versao(), encontrado.versao(), java.util.Map.of());
        return comandos.eventosDoProjeto(id, agruparAutosaves);
    }

    @Transactional
    public Projeto renomearProjeto(UsuarioAutenticado usuario, UUID id, TrabalhoController.NomeProjeto comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "RENOMEAR_PROJETO/" + id, comando, Projeto.class, () -> {
            Projeto atual = projeto(usuario, id);
            exigirEditavel(atual, comando.versaoEsperada());
            String nome = comando.nome().strip();
            exigirNomeDisponivel(usuario.id(), nome, id);
            Projeto novo = new Projeto(id, atual.responsavelId(), nome, false, atual.versao() + 1, false);
            jdbc.update("update projetos set nome = ?, nome_ativo = ?, versao = ?, atualizado_em = ? where id = ?",
                    nome, nome.toLowerCase(Locale.ROOT), novo.versao(), OffsetDateTime.now(ZoneOffset.UTC), id);
            comandos.auditar(id, "RENOMEAR_PROJETO", usuario.id(), atual.versao(), novo.versao(), java.util.Map.of("antes", atual, "depois", novo));
            return novo;
        });
    }

    void exigirEditavel(Projeto projeto, long versao) {
        if (projeto.bloqueadoParaEdicao()) {
            throw new ApiException(HttpStatus.CONFLICT, "Este Projeto está arquivado. Desarquive-o para voltar a editar os dados; o histórico permanece disponível para consulta.");
        }
        if (projeto.versao() != versao) {
            throw new ApiException(HttpStatus.CONFLICT, "O Projeto foi alterado em outra sessão. Use a opção de recarregar os dados, confira o nome e confirme novamente.");
        }
    }

    void registrarCriacaoFazenda(Projeto projeto) {
        jdbc.update("update projetos set versao = versao + 1, atualizado_em = ? where id = ?",
                OffsetDateTime.now(ZoneOffset.UTC), projeto.id());
    }

    private void exigirNomeDisponivel(UUID responsavel, String nome, UUID exceto) {
        var repetidos = jdbc.queryForList("select id from projetos where responsavel_id = ? and nome_ativo = ? and id <> ?",
                responsavel, nome.toLowerCase(Locale.ROOT), exceto);
        if (!repetidos.isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "Já existe um Projeto ativo com esse nome. Escolha outro nome para identificá-lo.");
        }
    }

    @Transactional
    public Projeto criarProjeto(UsuarioAutenticado usuario, TrabalhoController.NomeProjeto comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "CRIAR_PROJETO", comando, Projeto.class,
                () -> inserirProjeto(usuario, comando));
    }

    private Projeto inserirProjeto(UsuarioAutenticado usuario, TrabalhoController.NomeProjeto comando) {
        if (comando.versaoEsperada() != 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Não foi possível iniciar este cadastro a partir dos dados enviados. Volte à lista e abra novamente o formulário de criação.");
        }
        UUID id = UUID.randomUUID();
        String nome = comando.nome().strip();
        exigirNomeDisponivel(usuario.id(), nome, id);
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
        jdbc.update("""
                insert into projetos (id, responsavel_id, nome, nome_ativo, arquivado, versao, criado_em, atualizado_em)
                values (?, ?, ?, ?, false, 1, ?, ?)
                """, id, usuario.id(), nome, nome.toLowerCase(Locale.ROOT), agora, agora);
        Projeto criado = new Projeto(id, usuario.id(), nome, false, 1, false);
        comandos.auditar(id, "CRIAR_PROJETO", usuario.id(), 0, 1, criado);
        return criado;
    }

    @Transactional
    public Projeto arquivar(UsuarioAutenticado usuario, UUID id, TrabalhoController.Arquivamento comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "ARQUIVAMENTO_PROJETO/" + id, comando, Projeto.class, () -> {
            Projeto atual = projeto(usuario, id);
            if (atual.versao() != comando.versaoEsperada()) throw new ApiException(HttpStatus.CONFLICT, "O Projeto mudou desde que você abriu esta tela. Use a opção de recarregar os dados, confira o nome e confirme novamente.");
            if (atual.arquivado() == comando.arquivado()) throw new ApiException(HttpStatus.CONFLICT, "O Projeto já está na situação solicitada. Confira a lista atualizada antes de tentar novamente.");
            String nome = comando.novoNome() == null || comando.novoNome().isBlank() ? atual.nome() : comando.novoNome().strip();
            if (comando.arquivado() && !nome.equals(atual.nome())) throw new ApiException(HttpStatus.BAD_REQUEST, "Mantenha o nome atual para arquivar. Você poderá escolher outro nome ao desarquivar o cadastro.");
            if (!comando.arquivado()) exigirNomeDisponivel(atual.responsavelId(), nome, id);
            jdbc.update("update projetos set arquivado = ?, nome = ?, nome_ativo = ?, versao = versao + 1, atualizado_em = ? where id = ?",
                    comando.arquivado(), nome, comando.arquivado() ? null : nome.toLowerCase(Locale.ROOT), OffsetDateTime.now(ZoneOffset.UTC), id);
            Projeto resultado = projeto(usuario, id);
            comandos.auditar(id, comando.arquivado() ? "ARQUIVAR_PROJETO" : "DESARQUIVAR_PROJETO", usuario.id(), atual.versao(), resultado.versao(), java.util.Map.of("antes", atual, "depois", resultado));
            return resultado;
        });
    }

    public record Projeto(UUID id, UUID responsavelId, String nome, boolean arquivado, long versao, boolean bloqueadoParaEdicao) { }
}
