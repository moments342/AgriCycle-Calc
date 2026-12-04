package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.HashSet;

@Service
public class FazendasTrabalhoService {
    private final JdbcTemplate jdbc;
    private final TrabalhoService projetos;
    private final ComandosTrabalho comandos;
    private final CatalogoRegioes regioes;
    private final CatalogoMunicipios municipios;

    public FazendasTrabalhoService(JdbcTemplate jdbc, TrabalhoService projetos, ComandosTrabalho comandos, CatalogoRegioes regioes, CatalogoMunicipios municipios) {
        this.jdbc = jdbc;
        this.projetos = projetos;
        this.comandos = comandos;
        this.regioes = regioes;
        this.municipios = municipios;
    }

    @Transactional(readOnly = true)
    public List<Fazenda> listar(UsuarioAutenticado usuario, UUID projetoId) {
        projetos.projeto(usuario, projetoId);
        return jdbc.query("select id from fazendas_trabalho where projeto_id = ? order by nome, id",
                (rs, linha) -> rs.getObject("id", UUID.class), projetoId).stream().map(this::ler).toList();
    }

    @Transactional
    public Fazenda obter(UsuarioAutenticado usuario, UUID id) {
        Fazenda fazenda = ler(id);
        projetos.projeto(usuario, fazenda.projetoId());
        if (usuario.administrador()) comandos.auditar(id, "CONSULTAR_FAZENDA", usuario.id(), fazenda.versao(), fazenda.versao(), Map.of());
        return fazenda;
    }

    @Transactional
    public Fazenda criar(UsuarioAutenticado usuario, UUID projetoId, TrabalhoController.NovaFazenda comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "CRIAR_FAZENDA/" + projetoId, comando, Fazenda.class, () -> {
            TrabalhoService.Projeto projeto = projetos.projeto(usuario, projetoId);
            projetos.exigirEditavel(projeto, comando.versaoEsperada());
            // regiaoId mantém compatibilidade com os clientes anteriores. O formulário atual envia municipioId.
            CatalogoMunicipios.Municipio municipio = comando.municipioId() == null ? null : municipios.exigir(comando.municipioId());
            if (municipio == null && (comando.regiaoId() == null || comando.regiaoId().isBlank()))
                throw new ApiException(HttpStatus.BAD_REQUEST, "Escolha um Município do catálogo.");
            CatalogoRegioes.Regiao regiao = regioes.exigir(municipio == null ? comando.regiaoId() : municipio.regiaoId());
            if (municipio != null && comando.regiaoId() != null && !comando.regiaoId().equals(regiao.id()))
                throw new ApiException(HttpStatus.BAD_REQUEST, "A referência regional deve corresponder ao Município escolhido.");
            validarCadastro(projetoId, comando);
            String nome = comando.nome().strip();
            String produtor = comando.produtor() == null || comando.produtor().isBlank() ? null : comando.produtor().strip();
            UUID id = UUID.randomUUID();
            OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
            jdbc.update("""
                    insert into fazendas_trabalho (id, projeto_id, nome, nome_ativo, produtor, area_total, area_produtiva,
                        regiao_id, municipio_id, arquivado, versao, criado_em, atualizado_em)
                    values (?, ?, ?, ?, ?, ?, ?, ?, ?, false, 1, ?, ?)
                    """, id, projetoId, nome, nome.toLowerCase(Locale.ROOT), produtor, comando.areaTotal(), comando.areaProdutiva(),
                    regiao.id(), municipio == null ? null : municipio.id(), agora, agora);
            List<Talhao> talhoes = new ArrayList<>();
            for (var entrada : comando.talhoes()) {
                UUID talhaoId = UUID.randomUUID();
                String nomeTalhao = entrada.nome().strip();
                jdbc.update("""
                        insert into talhoes_trabalho (id, fazenda_id, nome, nome_normalizado, area, ordem, versao, criado_em, atualizado_em)
                        values (?, ?, ?, ?, ?, ?, 1, ?, ?)
                        """, talhaoId, id, nomeTalhao, nomeTalhao.toLowerCase(Locale.ROOT), entrada.area(), talhoes.size(), agora, agora);
                talhoes.add(new Talhao(talhaoId, id, nomeTalhao, entrada.area().setScale(6).toPlainString(), 1));
            }
            Fazenda criada = new Fazenda(id, projetoId, nome, produtor, comando.areaTotal().setScale(6).toPlainString(),
                    comando.areaProdutiva().setScale(6).toPlainString(), regiao, false, 1, List.copyOf(talhoes), false, municipio);
            projetos.registrarCriacaoFazenda(projeto);
            comandos.auditar(id, "CRIAR_FAZENDA", usuario.id(), 0, 1, criada);
            comandos.auditar(projetoId, "ADICIONAR_FAZENDA", usuario.id(), projeto.versao(), projeto.versao() + 1, Map.of("fazendaId", id));
            return criada;
        });
    }

    @Transactional
    public Fazenda editar(UsuarioAutenticado usuario, UUID id, TrabalhoController.EditarFazenda comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "EDITAR_FAZENDA/" + id, comando, Fazenda.class, () -> {
            Fazenda atual = obter(usuario, id);
            exigirEditavel(atual, comando.versaoEsperada());
            String nome = comando.nome().strip();
            exigirNomeDisponivel(atual.projetoId(), nome, id);
            if (comando.areaProdutiva().compareTo(comando.areaTotal()) > 0)
                throw new ApiException(HttpStatus.BAD_REQUEST, "A área produtiva não pode superar a área total da Fazenda.");
            BigDecimal soma = atual.talhoes().stream().map(t -> new BigDecimal(t.area())).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (soma.compareTo(comando.areaProdutiva()) > 0)
                throw new ApiException(HttpStatus.BAD_REQUEST, "A área produtiva não pode ser menor que a soma das áreas dos Talhões cadastrados.");
            var municipio = comando.municipioId() == null ? atual.municipio() : municipios.exigir(comando.municipioId());
            String regiao = municipio == null ? atual.regiao().id() : municipio.regiaoId();
            String produtor = comando.produtor() == null || comando.produtor().isBlank() ? null : comando.produtor().strip();
            jdbc.update("update fazendas_trabalho set nome = ?, nome_ativo = ?, produtor = ?, area_total = ?, area_produtiva = ?, municipio_id = ?, regiao_id = ?, versao = versao + 1, atualizado_em = ? where id = ?",
                    nome, nome.toLowerCase(Locale.ROOT), produtor, comando.areaTotal(), comando.areaProdutiva(),
                    municipio == null ? null : municipio.id(), regiao, OffsetDateTime.now(ZoneOffset.UTC), id);
            Fazenda resultado = ler(id);
            comandos.auditar(id, "EDITAR_FAZENDA", usuario.id(), atual.versao(), resultado.versao(), Map.of("antes", atual, "depois", resultado));
            return resultado;
        });
    }

    private void validarCadastro(UUID projetoId, TrabalhoController.NovaFazenda comando) {
        if (comando.areaProdutiva().compareTo(comando.areaTotal()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A área produtiva não pode superar a área total da Fazenda. Confira os dois valores em hectares.");
        }
        String chaveNome = comando.nome().strip().toLowerCase(Locale.ROOT);
        if (!jdbc.queryForList("select id from fazendas_trabalho where projeto_id = ? and nome_ativo = ?", projetoId, chaveNome).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "Já existe uma Fazenda ativa com esse nome neste Projeto. Escolha outro nome para diferenciá-las.");
        }
        var nomes = new HashSet<String>();
        BigDecimal soma = BigDecimal.ZERO;
        for (var talhao : comando.talhoes()) {
            if (!nomes.add(talhao.nome().strip().toLowerCase(Locale.ROOT))) {
                throw new ApiException(HttpStatus.CONFLICT, "Use um nome diferente para cada Talhão da Fazenda.");
            }
            soma = soma.add(talhao.area());
        }
        if (soma.compareTo(comando.areaProdutiva()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A soma das áreas dos Talhões não pode superar a área produtiva da Fazenda. Confira as áreas antes de salvar.");
        }
    }

    @Transactional
    public Fazenda arquivar(UsuarioAutenticado usuario, UUID id, TrabalhoController.Arquivamento comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "ARQUIVAMENTO_FAZENDA/" + id, comando, Fazenda.class, () -> {
            Fazenda atual = obter(usuario, id);
            if (projetos.projeto(usuario, atual.projetoId()).bloqueadoParaEdicao()) throw new ApiException(HttpStatus.CONFLICT, "Restaure o Projeto antes de alterar a Fazenda.");
            if (atual.versao() != comando.versaoEsperada()) throw new ApiException(HttpStatus.CONFLICT, "A Fazenda mudou desde que você abriu esta tela. Use a opção de recarregar os dados, confira os campos e confirme novamente.");
            if (atual.arquivado() == comando.arquivado()) throw new ApiException(HttpStatus.CONFLICT, "A Fazenda já está na situação solicitada. Confira a lista atualizada antes de tentar novamente.");
            String nome = comando.novoNome() == null || comando.novoNome().isBlank() ? atual.nome() : comando.novoNome().strip();
            if (comando.arquivado() && !nome.equals(atual.nome())) throw new ApiException(HttpStatus.BAD_REQUEST, "Mantenha o nome atual para arquivar. Você poderá escolher outro nome ao desarquivar o cadastro.");
            if (!comando.arquivado()) exigirNomeDisponivel(atual.projetoId(), nome, id);
            jdbc.update("update fazendas_trabalho set arquivado = ?, nome = ?, nome_ativo = ?, versao = versao + 1, atualizado_em = ? where id = ?",
                    comando.arquivado(), nome, comando.arquivado() ? null : nome.toLowerCase(Locale.ROOT), OffsetDateTime.now(ZoneOffset.UTC), id);
            Fazenda resultado = ler(id);
            comandos.auditar(id, comando.arquivado() ? "ARQUIVAR_FAZENDA" : "DESARQUIVAR_FAZENDA", usuario.id(), atual.versao(), resultado.versao(), Map.of("antes", atual, "depois", resultado));
            return resultado;
        });
    }

    private void exigirNomeDisponivel(UUID projetoId, String nome, UUID exceto) {
        if (!jdbc.queryForList("select id from fazendas_trabalho where projeto_id = ? and nome_ativo = ? and id <> ?",
                projetoId, nome.toLowerCase(Locale.ROOT), exceto).isEmpty()) throw new ApiException(HttpStatus.CONFLICT, "Já existe uma Fazenda ativa com esse nome neste Projeto. Escolha outro nome para diferenciá-las.");
    }

    @Transactional
    public Fazenda mover(UsuarioAutenticado usuario, UUID id, TrabalhoController.MoverFazenda comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "MOVER_FAZENDA/" + id, comando, Fazenda.class, () -> {
            Fazenda atual = obter(usuario, id);
            var origem = projetos.projeto(usuario, atual.projetoId());
            var destino = projetos.projeto(usuario, comando.projetoDestinoId());
            if (!origem.responsavelId().equals(destino.responsavelId())) throw new ApiException(HttpStatus.FORBIDDEN, "A Fazenda só pode ser movida para um Projeto do mesmo Assistente técnico. Selecione um Projeto sob sua responsabilidade.");
            if (origem.id().equals(destino.id())) throw new ApiException(HttpStatus.BAD_REQUEST, "Selecione outro Projeto de destino.");
            exigirEditavel(atual, comando.versaoEsperada());
            projetos.exigirEditavel(origem, comando.versaoProjetoOrigem());
            projetos.exigirEditavel(destino, comando.versaoProjetoDestino());
            exigirNomeDisponivel(destino.id(), atual.nome(), id);
            OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
            jdbc.update("update fazendas_trabalho set projeto_id = ?, versao = versao + 1, atualizado_em = ? where id = ?", destino.id(), agora, id);
            jdbc.update("update projetos set versao = versao + 1, atualizado_em = ? where id in (?, ?)", agora, origem.id(), destino.id());
            Fazenda resultado = ler(id);
            comandos.auditar(id, "MOVER_FAZENDA", usuario.id(), atual.versao(), resultado.versao(), Map.of("antes", atual, "depois", resultado));
            comandos.auditar(origem.id(), "REMOVER_FAZENDA", usuario.id(), origem.versao(), origem.versao() + 1, Map.of("fazendaId", id, "projetoDestinoId", destino.id()));
            comandos.auditar(destino.id(), "RECEBER_FAZENDA", usuario.id(), destino.versao(), destino.versao() + 1, Map.of("fazendaId", id, "projetoOrigemId", origem.id()));
            return resultado;
        });
    }

    private void exigirEditavel(Fazenda fazenda, long versao) {
        if (fazenda.bloqueadoParaEdicao()) throw new ApiException(HttpStatus.CONFLICT, "Esta Fazenda está disponível somente para consulta. Confira se a Fazenda ou o Projeto está arquivado e se a conta responsável está ativa.");
        if (fazenda.versao() != versao) throw new ApiException(HttpStatus.CONFLICT, "A Fazenda mudou desde que você abriu esta tela. Use a opção de recarregar os dados, confira os campos e confirme novamente.");
    }

    private Fazenda ler(UUID id) {
        var encontrados = jdbc.query("select f.*, (f.arquivado or p.arquivado or u.status <> 'ATIVO' or u.papel <> 'USUARIO' or u.senha_temporaria) as bloqueado_para_edicao from fazendas_trabalho f join projetos p on p.id = f.projeto_id join usuarios u on u.id = p.responsavel_id where f.id = ?", (rs, linha) -> new Fazenda(
                rs.getObject("id", UUID.class), rs.getObject("projeto_id", UUID.class), rs.getString("nome"), rs.getString("produtor"),
                rs.getBigDecimal("area_total").toPlainString(), rs.getBigDecimal("area_produtiva").toPlainString(),
                regioes.exigir(rs.getString("regiao_id")), rs.getBoolean("arquivado"), rs.getLong("versao"), List.of(), rs.getBoolean("bloqueado_para_edicao"),
                rs.getString("municipio_id") == null ? null : municipios.exigir(rs.getString("municipio_id"))), id);
        if (encontrados.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "Não encontramos esta Fazenda. Volte à lista e confira o cadastro.");
        Fazenda fazenda = encontrados.get(0);
        List<Talhao> talhoes = jdbc.query("select * from talhoes_trabalho where fazenda_id = ? order by ordem", (rs, linha) -> new Talhao(
                rs.getObject("id", UUID.class), id, rs.getString("nome"), rs.getBigDecimal("area").toPlainString(), rs.getLong("versao")), id);
        return new Fazenda(id, fazenda.projetoId(), fazenda.nome(), fazenda.produtor(), fazenda.areaTotal(), fazenda.areaProdutiva(),
                fazenda.regiao(), fazenda.arquivado(), fazenda.versao(), talhoes, fazenda.bloqueadoParaEdicao(), fazenda.municipio());
    }

    public record Talhao(UUID id, UUID fazendaId, String nome, String area, long versao) { }
    public record Fazenda(UUID id, UUID projetoId, String nome, String produtor, String areaTotal, String areaProdutiva,
                          CatalogoRegioes.Regiao regiao, boolean arquivado, long versao, List<Talhao> talhoes, boolean bloqueadoParaEdicao,
                          @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
                          CatalogoMunicipios.Municipio municipio) { }
}
