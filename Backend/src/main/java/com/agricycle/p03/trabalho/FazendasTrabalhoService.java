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

    public FazendasTrabalhoService(JdbcTemplate jdbc, TrabalhoService projetos, ComandosTrabalho comandos, CatalogoRegioes regioes) {
        this.jdbc = jdbc;
        this.projetos = projetos;
        this.comandos = comandos;
        this.regioes = regioes;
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
            CatalogoRegioes.Regiao regiao = regioes.exigir(comando.regiaoId());
            validarCadastro(projetoId, comando);
            String nome = comando.nome().strip();
            String produtor = comando.produtor() == null || comando.produtor().isBlank() ? null : comando.produtor().strip();
            UUID id = UUID.randomUUID();
            OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
            jdbc.update("""
                    insert into fazendas_trabalho (id, projeto_id, nome, nome_ativo, produtor, area_total, area_produtiva,
                        regiao_id, arquivado, versao, criado_em, atualizado_em)
                    values (?, ?, ?, ?, ?, ?, ?, ?, false, 1, ?, ?)
                    """, id, projetoId, nome, nome.toLowerCase(Locale.ROOT), produtor, comando.areaTotal(), comando.areaProdutiva(),
                    regiao.id(), agora, agora);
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
                    comando.areaProdutiva().setScale(6).toPlainString(), regiao, false, 1, List.copyOf(talhoes));
            projetos.registrarCriacaoFazenda(projeto);
            comandos.auditar(id, "CRIAR_FAZENDA", usuario.id(), 0, 1, criada);
            comandos.auditar(projetoId, "ADICIONAR_FAZENDA", usuario.id(), projeto.versao(), projeto.versao() + 1, Map.of("fazendaId", id));
            return criada;
        });
    }

    private void validarCadastro(UUID projetoId, TrabalhoController.NovaFazenda comando) {
        if (comando.areaProdutiva().compareTo(comando.areaTotal()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A área produtiva não pode superar a área total.");
        }
        String chaveNome = comando.nome().strip().toLowerCase(Locale.ROOT);
        if (!jdbc.queryForList("select id from fazendas_trabalho where projeto_id = ? and nome_ativo = ?", projetoId, chaveNome).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "Já existe uma Fazenda ativa com esse nome neste Projeto.");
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
            throw new ApiException(HttpStatus.BAD_REQUEST, "A soma das áreas dos Talhões não pode superar a área produtiva.");
        }
    }

    private Fazenda ler(UUID id) {
        var encontrados = jdbc.query("select * from fazendas_trabalho where id = ?", (rs, linha) -> new Fazenda(
                rs.getObject("id", UUID.class), rs.getObject("projeto_id", UUID.class), rs.getString("nome"), rs.getString("produtor"),
                rs.getBigDecimal("area_total").toPlainString(), rs.getBigDecimal("area_produtiva").toPlainString(),
                regioes.exigir(rs.getString("regiao_id")), rs.getBoolean("arquivado"), rs.getLong("versao"), List.of()), id);
        if (encontrados.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "Fazenda não encontrada.");
        Fazenda fazenda = encontrados.get(0);
        List<Talhao> talhoes = jdbc.query("select * from talhoes_trabalho where fazenda_id = ? order by ordem", (rs, linha) -> new Talhao(
                rs.getObject("id", UUID.class), id, rs.getString("nome"), rs.getBigDecimal("area").toPlainString(), rs.getLong("versao")), id);
        return new Fazenda(id, fazenda.projetoId(), fazenda.nome(), fazenda.produtor(), fazenda.areaTotal(), fazenda.areaProdutiva(),
                fazenda.regiao(), fazenda.arquivado(), fazenda.versao(), talhoes);
    }

    public record Talhao(UUID id, UUID fazendaId, String nome, String area, long versao) { }
    public record Fazenda(UUID id, UUID projetoId, String nome, String produtor, String areaTotal, String areaProdutiva,
                          CatalogoRegioes.Regiao regiao, boolean arquivado, long versao, List<Talhao> talhoes) { }
}
