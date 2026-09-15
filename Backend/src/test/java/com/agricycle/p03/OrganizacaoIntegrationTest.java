package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

class OrganizacaoIntegrationTest extends IntegrationTestSupport {
    @Test
    void rejeitaAdministradorEOutroAssistenteNosComandosAtivosEArquivados() throws Exception {
        String token = tokenUsuario("organizacao-autorizacao@agricycle.local"), admin = tokenAdmin(), outro = tokenUsuario("organizacao-intruso@agricycle.local");
        JsonNode inv = preparar(token, "Permissões");
        String p = "/api/trabalho/projetos/" + inv.path("projetoId").asText(), f = "/api/trabalho/fazendas/" + inv.path("fazendaId").asText(), i = "/api/trabalho/inventarios/" + inv.path("id").asText();
        JsonNode fazenda = getOk(f, token);
        String talhaoPath = f + "/talhoes/" + fazenda.path("talhoes").get(0).path("id").asText();
        var edicao = Map.of("nome", "Tentativa", "area", "30", "versaoEsperada", 1, "versaoFazenda", 2, "chaveIdempotente", UUID.randomUUID());
        var mover = Map.of("projetoDestinoId", inv.path("projetoId").asText(), "versaoEsperada", 2, "versaoProjetoOrigem", 2, "versaoProjetoDestino", 2, "chaveIdempotente", UUID.randomUUID());
        for (boolean arquivado : List.of(false, true)) {
            if (arquivado) { postOk(i + "/arquivamento", token, arquivo(true, "", 1)); postOk(f + "/arquivamento", token, arquivo(true, "", 2)); postOk(p + "/arquivamento", token, arquivo(true, "", 2)); }
            for (String ator : List.of(admin, outro)) {
                int esperado = ator.equals(admin) ? 403 : 404;
                for (String caminho : List.of(p, f, i)) assertThat(postResponse(caminho + "/arquivamento", ator, arquivo(!arquivado, "", 1)).getStatusCode().value()).isEqualTo(esperado);
                assertThat(postResponse(f + "/movimentacao", ator, mover).getStatusCode().value()).isEqualTo(esperado);
                assertThat(putResponse(talhaoPath, ator, edicao).getStatusCode().value()).isEqualTo(esperado);
                assertThat(postResponse(talhaoPath + "/exclusao", ator, Map.of("versaoEsperada", 1, "versaoFazenda", 2, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(esperado);
            }
        }
    }

    @Test
    void desativaEReativaContaPreservandoDadosEResponsavel() throws Exception {
        String token = tokenUsuario("organizacao-conta@agricycle.local"), admin = tokenAdmin();
        JsonNode inv = preparar(token, "Conta preservada");
        String p = "/api/trabalho/projetos/" + inv.path("projetoId").asText(), f = "/api/trabalho/fazendas/" + inv.path("fazendaId").asText(), i = "/api/trabalho/inventarios/" + inv.path("id").asText();
        JsonNode projeto = getOk(p, token), fazenda = getOk(f, token);
        String talhaoPath = f + "/talhoes/" + fazenda.path("talhoes").get(0).path("id").asText();
        var edicao = Map.of("nome", "Tentativa", "area", "30", "versaoEsperada", 1, "versaoFazenda", 2, "chaveIdempotente", UUID.randomUUID());
        var mover = Map.of("projetoDestinoId", inv.path("projetoId").asText(), "versaoEsperada", 2, "versaoProjetoOrigem", 2, "versaoProjetoDestino", 2, "chaveIdempotente", UUID.randomUUID());
        JsonNode antes = getOk(i, token);
        String conta = "/api/admin/usuarios/" + projeto.path("responsavelId").asText();
        putOk(conta, admin, Map.of("papel", "USUARIO", "status", "INATIVO"));
        for (String caminho : List.of(p, f, i)) {
            assertThat(postResponse(caminho + "/arquivamento", token, arquivo(true, "", 4)).getStatusCode().value()).isEqualTo(403);
            JsonNode atual = getOk(caminho, admin);
            assertThat(atual.path("arquivado").asBoolean()).isFalse();
            assertThat(atual.path("bloqueadoParaEdicao").asBoolean()).isTrue();
        }
        assertThat(putResponse(talhaoPath, token, edicao).getStatusCode().value()).isEqualTo(403);
        assertThat(postResponse(f + "/movimentacao", token, mover).getStatusCode().value()).isEqualTo(403);
        assertThat(getOk(p, admin).path("responsavelId")).isEqualTo(projeto.path("responsavelId"));
        assertThat(getOk(i, admin).path("revisao")).isEqualTo(antes.path("revisao"));
        putOk(conta, admin, Map.of("papel", "USUARIO", "status", "ATIVO"));
        String renovado = entrar("organizacao-conta@agricycle.local", "SenhaFinalP03!").path("token").asText();
        assertThat(getOk(i, renovado)).isEqualTo(antes);
        assertThat(postOk(i + "/arquivamento", renovado, arquivo(true, "", 1)).path("arquivado").asBoolean()).isTrue();
    }

    @Test
    void editaCadastroDeTalhaoComAreaValidaEVersaoEsperada() throws Exception {
        String token = tokenUsuario("organizacao-talhoes@agricycle.local");
        JsonNode inv = preparar(token, "Talhões");
        String fazendaPath = "/api/trabalho/fazendas/" + inv.path("fazendaId").asText();
        JsonNode talhao = getOk(fazendaPath, token).path("talhoes").get(0);
        String caminho = fazendaPath + "/talhoes/" + talhao.path("id").asText();
        var editar = Map.of("nome", "Talhão atualizado", "area", "35.123456", "versaoEsperada", 1, "versaoFazenda", 2, "chaveIdempotente", UUID.randomUUID());
        JsonNode editada = putOk(caminho, token, editar);
        assertThat(editada.path("talhoes").get(0).path("area").asText()).isEqualTo("35.123456");
        assertThat(putOk(caminho, token, editar)).isEqualTo(editada);
        assertThat(putResponse(caminho, token, Map.of("nome", "Inválido", "area", "81", "versaoEsperada", 2, "versaoFazenda", 3, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(400);
        assertThat(putResponse(caminho, token, Map.of("nome", "Atrasado", "area", "30", "versaoEsperada", 1, "versaoFazenda", 3, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
    }

    @Test
    void excluiTalhaoNuncaReferenciadoComReenvioIdempotente() throws Exception {
        String token = tokenUsuario("organizacao-talhao-exclusao@agricycle.local");
        JsonNode inv = preparar(token, "Excluir Talhão");
        String fazendaPath = "/api/trabalho/fazendas/" + inv.path("fazendaId").asText();
        String caminho = fazendaPath + "/talhoes/" + getOk(fazendaPath, token).path("talhoes").get(0).path("id").asText();
        var excluir = Map.of("versaoEsperada", 1, "versaoFazenda", 2, "chaveIdempotente", UUID.randomUUID());
        assertThat(postOk(caminho + "/exclusao", token, excluir).path("talhoes")).isEmpty();
        assertThat(postOk(caminho + "/exclusao", token, excluir).path("talhoes")).isEmpty();

    }

    @Test
    void preservaRetratoDoTalhaoReferenciadoAposEdicaoERecusaExclusao() throws Exception {
        String token = tokenUsuario("organizacao-talhao-revisao@agricycle.local");
        JsonNode outra = preparar(token, "Com histórico");
        String outraPath = "/api/trabalho/fazendas/" + outra.path("fazendaId").asText();
        JsonNode historico = getOk(outraPath, token).path("talhoes").get(0);
        JsonNode territorial = postOk(outraPath + "/inventarios", token, Map.of("nome", "Territorial", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31",
                "modoTerritorial", "COM_TALHOES", "talhaoIds", List.of(historico.path("id").asText()), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        String historicoPath = outraPath + "/talhoes/" + historico.path("id").asText();
        putOk(historicoPath, token, Map.of("nome", "Cadastro novo", "area", "30", "versaoEsperada", 1, "versaoFazenda", 3, "chaveIdempotente", UUID.randomUUID()));
        assertThat(getOk("/api/trabalho/inventarios/" + territorial.path("id").asText(), token).path("revisao")).isEqualTo(territorial.path("revisao"));
        assertThat(postResponse(historicoPath + "/exclusao", token, Map.of("versaoEsperada", 2, "versaoFazenda", 4, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(outraPath, token).path("talhoes")).hasSize(1);
    }

    @Test
    void preservaTalhaoReferenciadoApenasEmVersaoAntigaDoDocumento() throws Exception {
        String token = tokenUsuario("organizacao-documento-historico@agricycle.local");
        JsonNode inv = preparar(token, "Documento histórico");
        String fazendaPath = "/api/trabalho/fazendas/" + inv.path("fazendaId").asText();
        String talhaoId = getOk(fazendaPath, token).path("talhoes").get(0).path("id").asText();
        JsonNode ciclo = postOk("/api/trabalho/revisoes/" + inv.path("revisao").path("id").asText() + "/ciclos", token,
                Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        var documento = (com.fasterxml.jackson.databind.node.ObjectNode) ciclo.path("documento").deepCopy();
        documento.putArray("talhaoIds").add(talhaoId);
        String cicloPath = "/api/trabalho/ciclos/" + ciclo.path("id").asText() + "/documento";
        putOk(cicloPath, token, Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        documento.putArray("talhaoIds");
        putOk(cicloPath, token, Map.of("documento", documento, "sessaoEdicao", UUID.randomUUID(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        assertThat(postResponse(fazendaPath + "/talhoes/" + talhaoId + "/exclusao", token,
                Map.of("versaoEsperada", 1, "versaoFazenda", 2, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
    }

    @Test
    void moveFazendaComVersoesDosDoisProjetosPreservandoInventarioEAuditoria() throws Exception {
        String token = tokenUsuario("organizacao-mover@agricycle.local");
        JsonNode inventario = preparar(token, "Origem");
        String fazendaPath = "/api/trabalho/fazendas/" + inventario.path("fazendaId").asText();
        String origemPath = "/api/trabalho/projetos/" + inventario.path("projetoId").asText();
        JsonNode destino = projeto(token, "Destino");
        String destinoPath = "/api/trabalho/projetos/" + destino.path("id").asText();
        JsonNode homonima = postOk(destinoPath + "/fazendas", token, Map.of("nome", "Fazenda", "areaTotal", "100", "areaProdutiva", "80",
                "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso", "talhoes", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        assertThat(postResponse(fazendaPath + "/movimentacao", token, Map.of("projetoDestinoId", destino.path("id").asText(), "versaoEsperada", 2,
                "versaoProjetoOrigem", 2, "versaoProjetoDestino", 2, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(fazendaPath, token).path("projetoId")).isEqualTo(inventario.path("projetoId"));
        postOk("/api/trabalho/fazendas/" + homonima.path("id").asText() + "/arquivamento", token, arquivo(true, "", 1));
        var mover = Map.of("projetoDestinoId", destino.path("id").asText(), "versaoEsperada", 2,
                "versaoProjetoOrigem", 2, "versaoProjetoDestino", 2, "chaveIdempotente", UUID.randomUUID());
        JsonNode movida = postOk(fazendaPath + "/movimentacao", token, mover);
        assertThat(movida.path("projetoId")).isEqualTo(destino.path("id"));
        assertThat(postOk(fazendaPath + "/movimentacao", token, mover)).isEqualTo(movida);
        assertThat(getOk(origemPath + "/fazendas", token)).isEmpty();
        assertThat(getOk(origemPath, token).path("versao").asInt()).isEqualTo(3);
        assertThat(getOk(destinoPath, token).path("versao").asInt()).isEqualTo(3);
        JsonNode depois = getOk("/api/trabalho/inventarios/" + inventario.path("id").asText(), token);
        assertThat(depois.path("revisao")).isEqualTo(inventario.path("revisao"));
        assertThat(depois.path("versao")).isEqualTo(inventario.path("versao"));
        assertThat(getOk(destinoPath + "/auditoria", token).toString()).contains("CRIAR_FAZENDA", "CRIAR_INVENTARIO", "MOVER_FAZENDA");
        assertThat(getOk(origemPath + "/auditoria", token).toString()).contains("REMOVER_FAZENDA");
        assertThat(postResponse(fazendaPath + "/movimentacao", token, Map.of("projetoDestinoId", inventario.path("projetoId").asText(),
                "versaoEsperada", 3, "versaoProjetoOrigem", 1, "versaoProjetoDestino", 3, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        String outro = tokenUsuario("organizacao-mover-outro@agricycle.local");
        JsonNode alheio = projeto(outro, "Outro responsável");
        assertThat(postResponse(fazendaPath + "/movimentacao", token, Map.of("projetoDestinoId", alheio.path("id").asText(),
                "versaoEsperada", 3, "versaoProjetoOrigem", 3, "versaoProjetoDestino", 1, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(404);
        postOk(origemPath + "/arquivamento", token, arquivo(true, "", 3));
        assertThat(postResponse(fazendaPath + "/movimentacao", token, Map.of("projetoDestinoId", inventario.path("projetoId").asText(),
                "versaoEsperada", 3, "versaoProjetoOrigem", 3, "versaoProjetoDestino", 4, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(fazendaPath, token).path("projetoId")).isEqualTo(destino.path("id"));
    }

    @Test
    void arquivaFazendaEInventarioComNomesDisponiveisSemRenomearOContextoHistorico() throws Exception {
        String token = tokenUsuario("organizacao-descendentes@agricycle.local");
        JsonNode inventario = preparar(token, "Organização");
        String inventarioPath = "/api/trabalho/inventarios/" + inventario.path("id").asText();
        String fazendaPath = "/api/trabalho/fazendas/" + inventario.path("fazendaId").asText();
        JsonNode arquivado = postOk(inventarioPath + "/arquivamento", token, arquivo(true, "", 1));
        assertThat(arquivado.path("arquivado").asBoolean()).isTrue();
        JsonNode concorrente = postOk(fazendaPath + "/inventarios", token, novoInventario("Inventário", 2));
        assertThat(postResponse(inventarioPath + "/arquivamento", token, arquivo(false, "", 2)).getStatusCode().value()).isEqualTo(409);
        JsonNode restaurado = postOk(inventarioPath + "/arquivamento", token, arquivo(false, "Inventário retomado", 2));
        assertThat(restaurado.path("nome").asText()).isEqualTo("Inventário retomado");
        assertThat(restaurado.path("revisao")).isEqualTo(inventario.path("revisao"));
        postOk(fazendaPath + "/arquivamento", token, arquivo(true, "", 3));
        assertThat(getOk(inventarioPath, token).path("arquivado").asBoolean()).isFalse();
        assertThat(getOk(inventarioPath, token).path("bloqueadoParaEdicao").asBoolean()).isTrue();
        postOk("/api/trabalho/projetos/" + inventario.path("projetoId").asText() + "/fazendas", token, Map.of(
                "nome", "Fazenda", "areaTotal", "100", "areaProdutiva", "80", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                "talhoes", List.of(), "versaoEsperada", 2, "chaveIdempotente", UUID.randomUUID()));
        assertThat(postResponse(fazendaPath + "/arquivamento", token, arquivo(false, "", 4)).getStatusCode().value()).isEqualTo(409);
        postOk(fazendaPath + "/arquivamento", token, arquivo(false, "Fazenda retomada", 4));
        assertThat(getOk(inventarioPath, token).path("revisao")).isEqualTo(inventario.path("revisao"));
        assertThat(getOk(inventarioPath, token).path("bloqueadoParaEdicao").asBoolean()).isFalse();
        postOk(inventarioPath + "/arquivamento", token, arquivo(true, "", 3));
        postOk("/api/trabalho/projetos/" + inventario.path("projetoId").asText() + "/arquivamento", token, arquivo(true, "", 3));
        assertThat(postResponse(inventarioPath + "/arquivamento", token, arquivo(false, "", 4)).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk("/api/trabalho/inventarios/" + concorrente.path("id").asText(), token).path("arquivado").asBoolean()).isFalse();
    }

    @Test
    void arquivaProjetoSemAlterarDescendentesEResolveNomeNaRestauracaoAtomica() throws Exception {
        String token = tokenUsuario("organizacao-projeto@agricycle.local");
        JsonNode inventario = preparar(token, "Pasta original");
        String projetoId = inventario.path("projetoId").asText();
        String caminho = "/api/trabalho/projetos/" + projetoId;
        JsonNode antesFazenda = getOk("/api/trabalho/fazendas/" + inventario.path("fazendaId").asText(), token);
        var arquivar = arquivo(true, "", 2);
        JsonNode arquivado = postOk(caminho + "/arquivamento", token, arquivar);
        assertThat(arquivado.path("arquivado").asBoolean()).isTrue();
        assertThat(postOk(caminho + "/arquivamento", token, arquivar)).isEqualTo(arquivado);
        JsonNode fazenda = getOk("/api/trabalho/fazendas/" + inventario.path("fazendaId").asText(), token);
        JsonNode bloqueado = getOk("/api/trabalho/inventarios/" + inventario.path("id").asText(), token);
        assertThat(fazenda.path("arquivado").asBoolean()).isFalse();
        assertThat(bloqueado.path("arquivado").asBoolean()).isFalse();
        assertThat(fazenda.path("bloqueadoParaEdicao").asBoolean()).isTrue();
        assertThat(bloqueado.path("bloqueadoParaEdicao").asBoolean()).isTrue();
        assertThat(fazenda.path("versao")).isEqualTo(antesFazenda.path("versao"));
        assertThat(bloqueado.path("revisao")).isEqualTo(inventario.path("revisao"));
        assertThat(postResponse("/api/trabalho/revisoes/" + inventario.path("revisao").path("id").asText() + "/ciclos", token,
                Map.of("versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID())).getStatusCode().value()).isEqualTo(409);
        projeto(token, "Pasta original");
        assertThat(postResponse(caminho + "/arquivamento", token, arquivo(false, "", 3)).getStatusCode().value()).isEqualTo(409);
        assertThat(getOk(caminho, token).path("versao").asInt()).isEqualTo(3);
        JsonNode restaurado = postOk(caminho + "/arquivamento", token, arquivo(false, "Pasta restaurada", 3));
        assertThat(restaurado.path("nome").asText()).isEqualTo("Pasta restaurada");
        assertThat(restaurado.path("arquivado").asBoolean()).isFalse();
        assertThat(getOk("/api/trabalho/inventarios/" + inventario.path("id").asText(), token).path("bloqueadoParaEdicao").asBoolean()).isFalse();
    }

    private Map<String, Object> arquivo(boolean arquivado, String novoNome, long versao) {
        return Map.of("arquivado", arquivado, "novoNome", novoNome, "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID());
    }
    private JsonNode projeto(String token, String nome) throws Exception {
        return postOk("/api/trabalho/projetos", token, Map.of("nome", nome, "versaoEsperada", 0, "chaveIdempotente", UUID.randomUUID()));
    }
    private Map<String, Object> novoInventario(String nome, long versao) {
        return Map.of("nome", nome, "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES",
                "talhaoIds", List.of(), "versaoEsperada", versao, "chaveIdempotente", UUID.randomUUID());
    }
    private JsonNode preparar(String token, String nome) throws Exception {
        JsonNode projeto = projeto(token, nome);
        JsonNode fazenda = postOk("/api/trabalho/projetos/" + projeto.path("id").asText() + "/fazendas", token, Map.of(
                "nome", "Fazenda", "areaTotal", "100", "areaProdutiva", "80", "regiaoId", "UNIDADE_FEDERATIVA:Mato Grosso",
                "talhoes", List.of(Map.of("nome", "Talhão A", "area", "40")), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
        return postOk("/api/trabalho/fazendas/" + fazenda.path("id").asText() + "/inventarios", token, Map.of(
                "nome", "Inventário", "dataInicial", "2026-01-01", "dataFinal", "2026-12-31", "modoTerritorial", "SEM_TALHOES",
                "talhaoIds", List.of(), "versaoEsperada", 1, "chaveIdempotente", UUID.randomUUID()));
    }
}
