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
            if (comando.personalizacaoPrecipitacao() != null) {
                comando.personalizacaoPrecipitacao().validar(Set.of("precipitacao"));
                contexto.set("personalizacaoPrecipitacao", json.valueToTree(comando.personalizacaoPrecipitacao()));
            }
            guardarMedida(contexto, "precipitacao", comando.precipitacao());
            guardarMedida(contexto, "precipitacaoNecessaria", comando.precipitacaoNecessaria());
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
            ciclos.atualizarRevisaoEditavel(usuario, atual, comando.chaveIdempotente(), false);
            comandos.auditar(id, "PERSONALIZAR_CONTEXTO", usuario.id(), revisao.versao(), atual.versao(), Map.of("antes", revisao.contexto(), "depois", contexto));
            return atual;
        });
    }
    private void aplicar(ObjectNode pai, PersonalizacaoContextoController.AjustePh ajuste) {
        if (ajuste.personalizacao() != null) ajuste.personalizacao().validar(Set.of("ph"));
        ObjectNode solo = pai.path("solo").isObject() ? pai.path("solo").deepCopy() : json.createObjectNode();
        if (ajuste.ph() != null) {
            if (!ajuste.ph().isNull() && (!ajuste.ph().isTextual() || ajuste.ph().asText().length() > 80))
                throw new ApiException(HttpStatus.BAD_REQUEST, "Informe o pH como texto decimal com até 80 caracteres.");
            solo.put("ph", ajuste.ph().isNull() ? "" : ajuste.ph().asText());
        }
        if (ajuste.fonte() != null) solo.put("fonte", ajuste.fonte());
        if (ajuste.phNecessario() != null) {
            if (!ajuste.phNecessario().isNull() && (!ajuste.phNecessario().isTextual() || ajuste.phNecessario().asText().length() > 80))
                throw new ApiException(HttpStatus.BAD_REQUEST, "Informe o pH necessário como texto decimal com até 80 caracteres.");
            solo.put("phNecessario", ajuste.phNecessario().isNull() ? "" : ajuste.phNecessario().asText());
        }
        if (ajuste.personalizacao() != null) solo.set("personalizacao", json.valueToTree(ajuste.personalizacao()));
        if (ajuste.personalizacaoNitrogenio() != null) {
            ajuste.personalizacaoNitrogenio().validar(FatoresSoloNitrogenio.SOLO);
            solo.set("personalizacaoNitrogenio", json.valueToTree(ajuste.personalizacaoNitrogenio()));
        }
        guardarMedida(solo, "teorArgilaPercentual", ajuste.teorArgilaPercentual());
        guardarMedida(solo, "carbonoOrganicoSolo", ajuste.carbonoOrganicoSolo());
        if (ajuste.dadosNecessarios() != null) {
            if (!ajuste.dadosNecessarios().isObject()) throw new ApiException(HttpStatus.BAD_REQUEST, "Confira os dados necessários do solo.");
            var necessarios = solo.withObject("/dadosNecessarios");
            ajuste.dadosNecessarios().fields().forEachRemaining(e -> {
                if (!FatoresSoloNitrogenio.SOLO.contains(e.getKey())) throw new ApiException(HttpStatus.BAD_REQUEST, "Confira o campo do solo.");
                guardarMedida(necessarios, e.getKey(), e.getValue());
            });
        }
        PersonalizacaoFatores.migrar(solo, "ph", false);
        pai.set("solo", solo);
    }
    private void guardarMedida(ObjectNode alvo, String campo, com.fasterxml.jackson.databind.JsonNode valor) {
        if (valor == null) return;
        if (!valor.isObject() || valor.path("valor").asText().length() > 80 || valor.path("unidade").asText().length() > 40 || valor.path("fonte").asText().length() > 240)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Confira valor e unidade do dado ambiental.");
        ObjectNode medida = alvo.path(campo).isObject() ? alvo.path(campo).deepCopy() : json.createObjectNode();
        valor.fields().forEachRemaining(e -> { if (!Set.of("valor", "unidade", "fonte").contains(e.getKey()) || !e.getValue().isTextual()) throw new ApiException(HttpStatus.BAD_REQUEST, "Confira a estrutura do dado ambiental."); medida.set(e.getKey(), e.getValue()); });
        alvo.set(campo, medida);
    }
    @Transactional
    public InventariosService.Revisao migrar(UsuarioAutenticado usuario, UUID id, CiclosController.Comando comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "MIGRAR_PERSONALIZACAO_CONTEXTO/" + id, comando, InventariosService.Revisao.class, () -> {
            var revisao = ciclos.autorizarRevisao(usuario, id, true);
            if (revisao.versao() != comando.versaoEsperada()) throw new ApiException(HttpStatus.CONFLICT, "A Revisão mudou. Recarregue antes de atualizar o contexto.");
            ObjectNode contexto = revisao.contexto().deepCopy();
            ContextosInventario.migrarPersonalizacao(contexto);
            if (revisao.schemaVersao() >= 2 && contexto.equals(revisao.contexto())) return revisao;
            jdbc.update("update revisoes set contexto = ?, schema_versao = 2, versao = versao + 1, atualizado_em = CURRENT_TIMESTAMP where id = ?", contexto.toString(), id);
            var atual = ciclos.autorizarRevisao(usuario, id, false);
            ciclos.atualizarRevisaoEditavel(usuario, atual, comando.chaveIdempotente(), false);
            comandos.auditar(id, "MIGRAR_PERSONALIZACAO_CONTEXTO", usuario.id(), revisao.versao(), atual.versao(),
                    Map.of("schemaAnterior", revisao.schemaVersao(), "schemaPosterior", 2, "antes", revisao.contexto(), "depois", contexto));
            return atual;
        });
    }
}
