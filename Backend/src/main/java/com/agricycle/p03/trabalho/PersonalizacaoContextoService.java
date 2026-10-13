package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

/** Edita apenas ajustes da Revisão corrente; não consulta catálogos nem cadastros. */
@Service
public class PersonalizacaoContextoService {
    private final CiclosService ciclos;
    private final ComandosTrabalho comandos;
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    public PersonalizacaoContextoService(CiclosService ciclos, ComandosTrabalho comandos, JdbcTemplate jdbc, ObjectMapper json) {
        this.ciclos = ciclos; this.comandos = comandos; this.jdbc = jdbc; this.json = json;
    }
    @Transactional
    public InventariosService.Revisao salvar(UsuarioAutenticado usuario, UUID id, PersonalizacaoContextoController.Salvar comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "PERSONALIZAR_CONTEXTO/" + id, comando, InventariosService.Revisao.class, () -> {
            var revisao = ciclos.autorizarRevisao(usuario, id, true);
            if (comando.schemaVersao() != 2 || revisao.schemaVersao() != 2 || revisao.versao() != comando.versaoEsperada())
                throw new ApiException(HttpStatus.CONFLICT, "O contexto mudou ou usa uma versão anterior. Recarregue a Revisão e confira os ajustes antes de salvar.");
            ObjectNode contexto = revisao.contexto().deepCopy();
            if (comando.solo() != null) aplicar(contexto, comando.solo());
            Set<UUID> alterados = new HashSet<>();
            for (var ajuste : comando.solosTalhoes() == null ? List.<PersonalizacaoContextoController.PhTalhao>of() : comando.solosTalhoes()) {
                if (!alterados.add(ajuste.talhaoId())) throw new ApiException(HttpStatus.BAD_REQUEST, "Não repita o ajuste de um Talhão.");
                ObjectNode talhao = null;
                for (var t : contexto.path("talhoes")) if (t.path("id").asText().equals(ajuste.talhaoId().toString())) talhao = (ObjectNode) t;
                if (talhao == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Ajuste somente Talhões selecionados nesta Revisão.");
                aplicar(talhao, ajuste.solo());
            }
            jdbc.update("update revisoes set contexto = ?, versao = versao + 1, atualizado_em = CURRENT_TIMESTAMP where id = ?", contexto.toString(), id);
            var atual = ciclos.autorizarRevisao(usuario, id, false);
            comandos.auditar(id, "PERSONALIZAR_CONTEXTO", usuario.id(), revisao.versao(), atual.versao(), Map.of("antes", revisao.contexto(), "depois", contexto));
            return atual;
        });
    }
    private void aplicar(ObjectNode pai, PersonalizacaoContextoController.AjustePh ajuste) {
        ajuste.personalizacao().validar(Set.of("ph"));
        ObjectNode solo = pai.path("solo").isObject() ? pai.path("solo").deepCopy() : json.createObjectNode();
        if (ajuste.ph() != null) {
            if (!ajuste.ph().isNull() && (!ajuste.ph().isTextual() || ajuste.ph().asText().length() > 80))
                throw new ApiException(HttpStatus.BAD_REQUEST, "Informe o pH como texto decimal com até 80 caracteres.");
            solo.put("ph", ajuste.ph().isNull() ? "" : ajuste.ph().asText());
        }
        if (ajuste.fonte() != null) solo.put("fonte", ajuste.fonte());
        solo.set("personalizacao", json.valueToTree(ajuste.personalizacao()));
        PersonalizacaoFatores.migrar(solo, "ph", false);
        pai.set("solo", solo);
    }
    @Transactional
    public InventariosService.Revisao migrar(UsuarioAutenticado usuario, UUID id, CiclosController.Comando comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "MIGRAR_PERSONALIZACAO_CONTEXTO/" + id, comando, InventariosService.Revisao.class, () -> {
            var revisao = ciclos.autorizarRevisao(usuario, id, true);
            if (revisao.versao() != comando.versaoEsperada()) throw new ApiException(HttpStatus.CONFLICT, "A Revisão mudou. Recarregue antes de atualizar o contexto.");
            if (revisao.schemaVersao() >= 2) return revisao;
            ObjectNode contexto = revisao.contexto().deepCopy();
            ContextosInventario.migrarPersonalizacao(contexto);
            jdbc.update("update revisoes set contexto = ?, schema_versao = 2, versao = versao + 1, atualizado_em = CURRENT_TIMESTAMP where id = ?", contexto.toString(), id);
            var atual = ciclos.autorizarRevisao(usuario, id, false);
            comandos.auditar(id, "MIGRAR_PERSONALIZACAO_CONTEXTO", usuario.id(), revisao.versao(), atual.versao(),
                    Map.of("schemaAnterior", revisao.schemaVersao(), "schemaPosterior", 2, "antes", revisao.contexto(), "depois", contexto));
            return atual;
        });
    }
}
