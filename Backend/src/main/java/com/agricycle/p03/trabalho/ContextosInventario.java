package com.agricycle.p03.trabalho;

import com.agricycle.p03.culturas.PerfilFcrCultura;
import com.agricycle.p03.fertilizantes.CatalogoComposicaoFertilizantes;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class ContextosInventario {
    private final CatalogoRegioes regioes;
    private final CatalogoComposicaoFertilizantes fertilizantes;
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public ContextosInventario(CatalogoRegioes regioes, CatalogoComposicaoFertilizantes fertilizantes, JdbcTemplate jdbc, ObjectMapper json) {
        this.regioes = regioes; this.fertilizantes = fertilizantes; this.jdbc = jdbc; this.json = json;
    }

    public ObjectNode preparar(FazendasTrabalhoService.Fazenda fazenda, List<UUID> selecionados, InventariosController.Clima clima) {
        ObjectNode contexto = json.createObjectNode();
        ObjectNode cadastro = json.valueToTree(fazenda);
        cadastro.remove("talhoes");
        cadastro.remove("bloqueadoParaEdicao"); // Disponibilidade corrente não é contexto agrícola congelado.
        contexto.set("fazenda", cadastro);
        var talhoes = contexto.putArray("talhoes");
        fazenda.talhoes().stream().filter(t -> selecionados.contains(t.id())).forEach(t -> {
            ObjectNode retrato = json.valueToTree(t);
            retrato.putNull("solo"); // Ausência de ajuste cadastral é preservada; não vira zero.
            talhoes.add(retrato);
        });
        contexto.set("fatoresRegionais", json.valueToTree(regioes.fatores(fazenda.regiao().id())));
        contexto.put("origemFatores", "fatores-regionais-br.csv; planilha BR - Calc!B948:Q1114");
        contexto.put("versaoRegional", fazenda.regiao().versaoCatalogo());
        if (clima == null) contexto.putNull("condicaoClimatica"); else contexto.put("condicaoClimatica", clima.name());
        contexto.put("origemClima", clima == null ? "PENDENTE" : "CONFIRMADO_PELO_ASSISTENTE");
        var catalogos = contexto.putObject("catalogos");
        List<Map<String, Object>> culturas = jdbc.queryForList("select id, codigo, nome, perfil_fcr, status from culturas order by codigo");
        culturas.forEach(c -> {
            if (c.get("perfil_fcr") == null) return;
            var perfil = PerfilFcrCultura.valueOf((String) c.get("perfil_fcr"));
            c.put("parametrosFcr", Map.of("nitrogenioAcimaSolo", perfil.getNitrogenioAcimaSolo().toPlainString(),
                    "nitrogenioAbaixoSolo", perfil.getNitrogenioAbaixoSolo().toPlainString(), "razaoResiduoAcimaSolo", perfil.getRazaoResiduoAcimaSolo().toPlainString(),
                    "razaoBiomassaAbaixoSolo", perfil.getRazaoBiomassaAbaixoSolo().toPlainString(), "fracaoMateriaSeca", perfil.getFracaoMateriaSeca().toPlainString()));
        });
        catalogos.set("culturas", catalogo(culturas, "culturas; PerfilFcrCultura"));
        catalogos.set("fertilizantes", catalogo(fertilizantes.listar(), "CatalogoComposicaoFertilizantes; fontes declaradas por composição"));
        contexto.putObject("referenciaResiduos").put("versao", ResiduoSolido.REFERENCIA)
                .put("fonte", "ICVCalc_jun2025_v1.1; BR - Calc!B313:C317; BR - LCI!1332:1336")
                .put("identidade", "DECLARACAO_INDIVIDUAL").put("unidade", "kg/ha");
        return contexto;
    }

    private ObjectNode catalogo(Object dados, String fonte) {
        var catalogo = json.createObjectNode();
        catalogo.set("dados", json.valueToTree(dados));
        catalogo.put("fonte", fonte);
        try {
            byte[] bytes = json.writer().with(com.fasterxml.jackson.databind.SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS).writeValueAsString(dados).getBytes(StandardCharsets.UTF_8);
            catalogo.put("versao", "sha256:" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
        } catch (JsonProcessingException | NoSuchAlgorithmException e) { throw new IllegalStateException("Não foi possível versionar o catálogo", e); }
        return catalogo;
    }
    static void migrarPersonalizacao(ObjectNode contexto) {
        FatoresSoloNitrogenio.migrarContexto(contexto);
        if (contexto.path("solo").isObject()) PersonalizacaoFatores.migrar((ObjectNode) contexto.path("solo"), "ph", false);
        for (var t : contexto.path("talhoes")) if (t.path("solo").isObject()) PersonalizacaoFatores.migrar((ObjectNode) t.path("solo"), "ph", false);
    }
}
