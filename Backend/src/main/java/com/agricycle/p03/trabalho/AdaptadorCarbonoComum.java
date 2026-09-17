package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.culturas.PerfilFcrCultura;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Fronteira comum dos adaptadores de carbono: somente Documento e Revisão congelada. */
final class AdaptadorCarbonoComum {
    private static final BigDecimal MIL = new BigDecimal("1000");

    private AdaptadorCarbonoComum() { }

    record Escopo(UUID talhaoId, BigDecimal areaHa, BigDecimal producaoTon) { }
    static List<Escopo> escopos(DocumentoAgricola documento) {
        boolean distribuido = documento.producaoTerritorial() != null
                && documento.producaoTerritorial().modo() == DocumentoAgricola.ModoFonte.DISTRIBUIDA;
        if (!distribuido) {
            return List.of(new Escopo(null, positivo(documento.area(), "Área do Ciclo"), positivoToneladas(documento.producaoTotal())));
        }
        if (documento.areasTalhoes() == null || documento.producaoTerritorial().parcelas() == null)
            throw bloquear("O cálculo de carbono exige área e produção informadas em todos os recortes territoriais.");
        Map<UUID, BigDecimal> areas = new LinkedHashMap<>();
        documento.areasTalhoes().forEach(item -> areas.put(item.talhaoId(), positivo(item.area(), "Área do Talhão")));
        Map<UUID, BigDecimal> producoes = new HashMap<>();
        java.util.Set<UUID> semColheita = new java.util.HashSet<>();
        documento.producaoTerritorial().parcelas().forEach(item -> {
            if (item.declaracao() == DocumentoAgricola.Declaracao.INFORMADO)
                producoes.put(item.talhaoId(), positivoToneladas(item.quantidade()));
            else if (item.declaracao() == DocumentoAgricola.Declaracao.NAO_OCORREU)
                semColheita.add(item.talhaoId());
        });
        List<Escopo> escopos = new ArrayList<>();
        for (UUID talhaoId : documento.talhaoIds()) {
            BigDecimal area = areas.get(talhaoId);
            BigDecimal producao = producoes.get(talhaoId);
            if (area == null || (producao == null && !semColheita.contains(talhaoId)))
                throw bloquear("O cálculo de carbono foi bloqueado: há um recorte sem área ou produção positiva.");
            escopos.add(new Escopo(talhaoId, area, producao));
        }
        if (escopos.isEmpty()) throw bloquear("O cálculo de carbono não possui recortes territoriais.");
        return List.copyOf(escopos);
    }

    static PerfilFcrCultura perfilCongelado(String culturaCodigo, InventariosService.Revisao revisao) {
        for (JsonNode cultura : revisao.contexto().path("catalogos").path("culturas").path("dados")) {
            if (!culturaCodigo.equals(cultura.path("codigo").asText())) continue;
            String nomePerfil = texto(cultura, "perfilFcr", texto(cultura, "perfil_fcr", ""));
            if (nomePerfil.isBlank()) return null;
            PerfilFcrCultura perfil = null;
            for (PerfilFcrCultura candidato : PerfilFcrCultura.values()) {
                if (candidato.name().equalsIgnoreCase(nomePerfil)
                        || candidato.getCodigoCultura().equalsIgnoreCase(nomePerfil)) {
                    perfil = candidato;
                    break;
                }
            }
            if (perfil == null) throw bloquear("Perfil FCR congelado não reconhecido para a cultura.");
            JsonNode parametros = cultura.path("parametrosFcr");
            String fracao = parametros.path("fracaoMateriaSeca").asText("");
            if (fracao.isBlank()) throw bloquear("O perfil FCR congelado não possui fração de matéria seca.");
            if (decimal(fracao, "fracaoMateriaSecaFcr").compareTo(perfil.getFracaoMateriaSeca()) != 0)
                throw bloquear("A fração de matéria seca do perfil FCR congelado diverge do motor versionado.");
            return perfil;
        }
        throw bloquear("Cultura não encontrada no catálogo congelado da Revisão.");
    }

    static BigDecimal fracao(DocumentoAgricola.Medida medida, String campo) {
        if (medida == null || medida.valor() == null || medida.valor().isBlank()) return null;
        BigDecimal valor = decimal(medida.valor(), campo);
        if ("%".equals(medida.unidade())) valor = valor.divide(new BigDecimal("100"), 12, RoundingMode.HALF_UP);
        if (valor.signum() < 0 || valor.compareTo(BigDecimal.ONE) > 0)
            throw bloquear(campo + " deve estar entre 0 e 1 ou 0 e 100%.");
        return valor;
    }

    static BigDecimal decimal(String valor, String campo) {
        return AdaptadorAmoniaCiclo.decimal(valor, campo);
    }

    static BigDecimal positivo(DocumentoAgricola.Medida medida, String campo) {
        if (medida == null || medida.valor() == null || medida.valor().isBlank()) throw bloquear(campo + " não informada.");
        BigDecimal valor = decimal(medida.valor(), campo);
        if (valor.signum() <= 0) throw bloquear(campo + " precisa ser positiva.");
        return valor;
    }

    static BigDecimal positivoToneladas(DocumentoAgricola.Medida medida) {
        if (medida == null || medida.valor() == null || medida.valor().isBlank())
            throw bloquear("A produção do Ciclo precisa ser positiva.");
        BigDecimal valor;
        try {
            if (!medida.valor().matches("\\d+(\\.\\d+)?")) throw new NumberFormatException();
            valor = new BigDecimal(medida.valor());
            // Cada entrada já foi validada; a soma derivada pode exceder seu limite de dígitos.
        } catch (NumberFormatException erro) {
            throw bloquear("Confira o decimal da produção.");
        }
        if ("kg".equals(medida.unidade())) valor = valor.divide(MIL, 12, RoundingMode.HALF_UP);
        if (valor.signum() <= 0) throw bloquear("A produção do Ciclo precisa ser positiva.");
        return valor;
    }

    static BigDecimal produtividade(Escopo escopo) {
        return escopo.producaoTon().divide(escopo.areaHa(), 36, RoundingMode.HALF_UP);
    }

    static BigDecimal totalArea(List<Escopo> escopos) {
        return escopos.stream().map(Escopo::areaHa).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static BigDecimal totalProducao(List<Escopo> escopos) {
        return escopos.stream().map(Escopo::producaoTon).filter(java.util.Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static ArrayNode origens(ObjectMapper json) {
        return json.createArrayNode();
    }

    static void origemAmbiental(ObjectMapper json, ArrayNode origens, String campo, BigDecimal valor,
                                String unidade, String fonte) {
        if (valor == null) return;
        origens.addObject().put("tipo", "AMBIENTAL").put("campo", campo).put("valor", valor)
                .put("unidade", unidade).put("fonte", fonte == null ? "" : fonte);
    }

    static String origemContexto(DocumentoAgricola.ContextoAmbiental contexto, String campo, String fallback) {
        if (contexto != null && contexto.origens() != null && contexto.origens().get(campo) != null)
            return contexto.origens().get(campo);
        return fallback;
    }

    static String texto(JsonNode node, String campo, String padrao) {
        JsonNode valor = node == null ? null : node.path(campo);
        return valor == null || valor.isMissingNode() || valor.isNull() || valor.asText("").isBlank()
                ? padrao : valor.asText();
    }

    static ApiException bloquear(String mensagem) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, mensagem);
    }
}
