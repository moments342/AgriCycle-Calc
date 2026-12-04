package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class TalhoesTrabalhoService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final ComandosTrabalho comandos;
    private final FazendasTrabalhoService fazendas;

    public TalhoesTrabalhoService(JdbcTemplate jdbc, ObjectMapper json, ComandosTrabalho comandos, FazendasTrabalhoService fazendas) {
        this.jdbc = jdbc; this.json = json; this.comandos = comandos; this.fazendas = fazendas;
    }

    @Transactional
    public FazendasTrabalhoService.Fazenda editar(UsuarioAutenticado usuario, UUID fazendaId, UUID id, TrabalhoController.EditarTalhao comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "EDITAR_TALHAO/" + fazendaId + "/" + id, comando, FazendasTrabalhoService.Fazenda.class, () -> {
            var fazenda = fazendas.obter(usuario, fazendaId);
            var atual = exigirEditavel(fazenda, id, comando.versaoEsperada(), comando.versaoFazenda());
            String nome = comando.nome().strip();
            if (fazenda.talhoes().stream().anyMatch(t -> !t.id().equals(id) && t.nome().toLowerCase(Locale.ROOT).equals(nome.toLowerCase(Locale.ROOT)))) {
                throw new ApiException(HttpStatus.CONFLICT, "Já existe um Talhão com esse nome nesta Fazenda. Escolha outro nome para diferenciá-los.");
            }
            BigDecimal soma = fazenda.talhoes().stream().filter(t -> !t.id().equals(id)).map(t -> new BigDecimal(t.area())).reduce(comando.area(), BigDecimal::add);
            if (soma.compareTo(new BigDecimal(fazenda.areaProdutiva())) > 0) throw new ApiException(HttpStatus.BAD_REQUEST, "A soma das áreas dos Talhões não pode superar a área produtiva da Fazenda. Confira as áreas antes de salvar.");
            OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
            jdbc.update("update talhoes_trabalho set nome = ?, nome_normalizado = ?, area = ?, versao = versao + 1, atualizado_em = ? where id = ?",
                    nome, nome.toLowerCase(Locale.ROOT), comando.area(), agora, id);
            atualizarFazenda(fazendaId, agora);
            var resultado = fazendas.obter(usuario, fazendaId);
            var depois = resultado.talhoes().stream().filter(t -> t.id().equals(id)).findFirst().orElseThrow();
            comandos.auditar(fazendaId, "EDITAR_TALHAO", usuario.id(), fazenda.versao(), resultado.versao(), Map.of("antes", atual, "depois", depois));
            return resultado;
        });
    }

    @Transactional
    public FazendasTrabalhoService.Fazenda excluir(UsuarioAutenticado usuario, UUID fazendaId, UUID id, TrabalhoController.ExcluirTalhao comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "EXCLUIR_TALHAO/" + fazendaId + "/" + id, comando, FazendasTrabalhoService.Fazenda.class, () -> {
            var fazenda = fazendas.obter(usuario, fazendaId);
            var atual = exigirEditavel(fazenda, id, comando.versaoEsperada(), comando.versaoFazenda());
            if (!jdbc.queryForList("select revisao_id from revisao_talhoes where talhao_id = ?", id).isEmpty() || referenciadoEmDocumento(id)) {
                throw new ApiException(HttpStatus.CONFLICT, "Este Talhão já foi usado em um Inventário e não pode ser excluído, pois faz parte do histórico. Você ainda pode editar seu nome e sua área.");
            }
            jdbc.update("delete from talhoes_trabalho where id = ?", id);
            atualizarFazenda(fazendaId, OffsetDateTime.now(ZoneOffset.UTC));
            var resultado = fazendas.obter(usuario, fazendaId);
            comandos.auditar(fazendaId, "EXCLUIR_TALHAO", usuario.id(), fazenda.versao(), resultado.versao(), Map.of("talhao", atual));
            return resultado;
        });
    }

    @Transactional
    public FazendasTrabalhoService.Fazenda criar(UsuarioAutenticado usuario, UUID fazendaId, TrabalhoController.CriarTalhao comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "CRIAR_TALHAO/" + fazendaId, comando, FazendasTrabalhoService.Fazenda.class, () -> {
            var fazenda = fazendas.obter(usuario, fazendaId);
            if (fazenda.bloqueadoParaEdicao()) throw new ApiException(HttpStatus.CONFLICT, "Esta Fazenda está disponível somente para consulta.");
            if (fazenda.versao() != comando.versaoEsperada()) throw new ApiException(HttpStatus.CONFLICT, "O cadastro mudou. Recarregue a Fazenda e confira os campos antes de confirmar novamente.");
            String nome = comando.nome().strip();
            if (fazenda.talhoes().stream().anyMatch(t -> t.nome().equalsIgnoreCase(nome)))
                throw new ApiException(HttpStatus.CONFLICT, "Já existe um Talhão com esse nome nesta Fazenda.");
            BigDecimal soma = fazenda.talhoes().stream().map(t -> new BigDecimal(t.area())).reduce(comando.area(), BigDecimal::add);
            if (soma.compareTo(new BigDecimal(fazenda.areaProdutiva())) > 0)
                throw new ApiException(HttpStatus.BAD_REQUEST, "A soma das áreas dos Talhões não pode superar a área produtiva da Fazenda.");
            UUID id = UUID.randomUUID();
            var agora = OffsetDateTime.now(ZoneOffset.UTC);
            Integer ordem = jdbc.queryForObject("select coalesce(max(ordem), -1) + 1 from talhoes_trabalho where fazenda_id = ?", Integer.class, fazendaId);
            jdbc.update("insert into talhoes_trabalho (id, fazenda_id, nome, nome_normalizado, area, ordem, versao, criado_em, atualizado_em) values (?, ?, ?, ?, ?, ?, 1, ?, ?)",
                    id, fazendaId, nome, nome.toLowerCase(Locale.ROOT), comando.area(), ordem, agora, agora);
            atualizarFazenda(fazendaId, agora);
            var resultado = fazendas.obter(usuario, fazendaId);
            comandos.auditar(fazendaId, "CRIAR_TALHAO", usuario.id(), fazenda.versao(), resultado.versao(), Map.of("talhaoId", id, "nome", nome, "area", comando.area()));
            return resultado;
        });
    }

    private FazendasTrabalhoService.Talhao exigirEditavel(FazendasTrabalhoService.Fazenda fazenda, UUID id, long versao, long versaoFazenda) {
        if (fazenda.bloqueadoParaEdicao()) throw new ApiException(HttpStatus.CONFLICT, "Esta Fazenda está disponível somente para consulta. Confira se a Fazenda ou o Projeto está arquivado e se a conta responsável está ativa.");
        var talhao = fazenda.talhoes().stream().filter(t -> t.id().equals(id)).findFirst().orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Não encontramos este Talhão na Fazenda selecionada. Confira a lista de Talhões."));
        if (fazenda.versao() != versaoFazenda || talhao.versao() != versao) throw new ApiException(HttpStatus.CONFLICT, "O cadastro mudou desde que você abriu esta tela. Use a opção de recarregar os dados, confira os campos e confirme novamente.");
        return talhao;
    }

    private void atualizarFazenda(UUID id, OffsetDateTime agora) {
        jdbc.update("update fazendas_trabalho set versao = versao + 1, atualizado_em = ? where id = ?", agora, id);
    }

    private boolean referenciadoEmDocumento(UUID id) {
        // Todas as versões são imutáveis. O filtro reduz a leitura; só campos territoriais contam como referência.
        return jdbc.queryForList("select documento from documentos_ciclo where documento like ?", String.class, "%" + id + "%").stream().anyMatch(texto -> {
            try {
                return json.readValue(texto, DocumentoAgricola.class).referenciaTalhao(id);
            } catch (JsonProcessingException e) { throw new IllegalStateException("Documento agrícola ilegível", e); }
        });
    }

}
