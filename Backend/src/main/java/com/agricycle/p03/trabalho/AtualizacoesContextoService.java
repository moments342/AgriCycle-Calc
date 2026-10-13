package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

@Service
public class AtualizacoesContextoService {
    private final CiclosService ciclos;
    private final FazendasTrabalhoService fazendas;
    private final ContextosInventario contextos;
    private final ComandosTrabalho comandos;
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    AtualizacoesContextoService(CiclosService ciclos, FazendasTrabalhoService fazendas, ContextosInventario contextos, ComandosTrabalho comandos, JdbcTemplate jdbc, ObjectMapper json) {
        this.ciclos = ciclos; this.fazendas = fazendas; this.contextos = contextos; this.comandos = comandos; this.jdbc = jdbc; this.json = json;
    }

    @Transactional
    public Comparacao comparar(UsuarioAutenticado usuario, UUID id) {
        return comparar(usuario, id, null);
    }

    @Transactional
    public Comparacao comparar(UsuarioAutenticado usuario, UUID id, InventariosController.Clima climaConfirmado) {
        var revisao = ciclos.autorizarRevisao(usuario, id, false);
        var anterior = revisao.contexto();
        var fazenda = fazendas.obter(usuario, UUID.fromString(anterior.path("fazenda").path("id").asText()));
        List<UUID> selecionados = new ArrayList<>();
        anterior.path("talhoes").forEach(t -> selecionados.add(UUID.fromString(t.path("id").asText())));
        var clima = climaConfirmado == null ? anterior.path("condicaoClimatica").asText(null) : climaConfirmado.name();
        var proposto = contextos.preparar(fazenda, selecionados, clima == null ? null : InventariosController.Clima.valueOf(clima));
        // Ajustes confirmados da Revisão continuam explícitos; cadastro novo não apaga medições locais.
        for (String campo : List.of("solo", "precipitacao", "personalizacaoPrecipitacao", "precipitacaoNecessaria")) if (anterior.has(campo)) proposto.set(campo, anterior.path(campo));
        for (var talhao : proposto.path("talhoes")) for (var salvo : anterior.path("talhoes"))
            if (talhao.path("id").equals(salvo.path("id")) && salvo.hasNonNull("solo")) ((ObjectNode) talhao).set("solo", salvo.path("solo"));
        // Compara a mesma representação usada na persistência (inclusive números de catálogo).
        try { proposto = (ObjectNode) json.readTree(proposto.toString()); }
        catch (java.io.IOException e) { throw new IllegalStateException("Contexto ilegível", e); }
        List<Diferenca> diferencas = new ArrayList<>();
        diferencas(anterior, proposto, "", diferencas);
        var simulada = new InventariosService.Revisao(revisao.id(), revisao.inventarioId(), revisao.numero(), revisao.estado(), revisao.nome(), revisao.dataInicial(),
                revisao.dataFinal(), revisao.modoTerritorial(), revisao.schemaVersao(), proposto, revisao.versao(), revisao.autorId(), revisao.criadoEm(), revisao.origemId());
        var reabrir = ciclos.invariantesRompidos(usuario, simulada);
        return new Comparacao(revisao.versao(), assinatura(proposto), anterior, proposto, List.copyOf(diferencas), reabrir);
    }

    @Transactional
    public InventariosService.Revisao adotar(UsuarioAutenticado usuario, UUID id, AtualizacoesContextoController.Adotar comando) {
        return comandos.executar(usuario, comando.chaveIdempotente(), "ATUALIZAR_CONTEXTO/" + id, comando, InventariosService.Revisao.class, () -> {
            var revisao = ciclos.autorizarRevisao(usuario, id, true);
            var comparacao = comparar(usuario, id, comando.condicaoClimatica());
            if (revisao.versao() != comando.versaoEsperada() || !comparacao.comparacao().equals(comando.comparacao()))
                throw new ApiException(HttpStatus.CONFLICT, "A Revisão ou os dados da Fazenda foram atualizados. Faça uma nova comparação antes de confirmar quais dados deseja usar.");
            if (comparacao.diferencas().isEmpty()) throw new ApiException(HttpStatus.CONFLICT, "O contexto já corresponde aos cadastros e catálogos disponíveis.");
            jdbc.update("update revisoes set contexto = ?, versao = versao + 1, atualizado_em = CURRENT_TIMESTAMP where id = ?", comparacao.proposto().toString(), id);
            for (UUID cicloId : comparacao.ciclosReabertura()) {
                var ciclo = ciclos.obter(usuario, cicloId);
                ciclos.transicionar(usuario, cicloId, new CiclosController.Comando(ciclo.versao(), UUID.randomUUID()), "REABRIR_POR_CONTEXTO", "CONCLUIDO", "RASCUNHO");
            }
            var atualizada = ciclos.autorizarRevisao(usuario, id, false);
            comandos.auditar(id, "ATUALIZAR_CONTEXTO", usuario.id(), revisao.versao(), atualizada.versao(), comparacao);
            return atualizada;
        });
    }

    private void diferencas(JsonNode anterior, JsonNode proposto, String caminho, List<Diferenca> saida) {
        if (anterior.equals(proposto)) return;
        if (anterior.isObject() && proposto.isObject()) {
            Set<String> campos = new TreeSet<>(); anterior.fieldNames().forEachRemaining(campos::add); proposto.fieldNames().forEachRemaining(campos::add);
            for (String campo : campos) {
                if (Set.of("versao", "atualizadoEm", "criadoEm", "arquivado", "projetoId").contains(campo) && caminho.equals("fazenda")) continue;
                diferencas(anterior.path(campo), proposto.path(campo), caminho.isEmpty() ? campo : caminho + "." + campo, saida);
            }
        } else saida.add(new Diferenca(caminho, anterior.isMissingNode() ? json.nullNode() : anterior, proposto.isMissingNode() ? json.nullNode() : proposto));
    }
    private String assinatura(JsonNode contexto) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contexto.toString().getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    public record Diferenca(String campo, JsonNode anterior, JsonNode proposto) { }
    public record Comparacao(long versaoEsperada, String comparacao, JsonNode anterior, JsonNode proposto, List<Diferenca> diferencas, List<UUID> ciclosReabertura) { }
}
