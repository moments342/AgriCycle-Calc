package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.emissoes.amonia.GrupoAnimal;
import com.agricycle.p03.emissoes.amonia.TipoManure;
import com.agricycle.p03.comum.RotulosCampos;
import com.agricycle.p03.culturas.PerfilFcrCultura;
import com.agricycle.p03.emissoes.n2oar.*;
import com.agricycle.p03.emissoes.nitrateleaching.TipoResiduoCombustaoNitrateLeaching;
import com.agricycle.p03.trabalho.AdaptadorNitrogenioCiclo.Escopo;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** Leitura, precedência e validação compartilhadas; não executa motores nem persiste. */
final class DadosNitrogenioCiclo {
    private DadosNitrogenioCiclo() { }
    private static final BigDecimal CEM = new BigDecimal("100");
    record Campo(BigDecimal valor, String unidade, String fonte, String origem) {
        Campo(BigDecimal valor, String unidade, String fonte) { this(valor, unidade, fonte, null); }
        Campo comOrigem(String tipo) { return new Campo(valor, unidade, fonte, tipo); }
    }
    private static BigDecimal decimal(String raw, String campo) { return AdaptadorAmoniaCiclo.decimal(raw, campo); }
    private static ApiException bloquear(String mensagem) { return new ApiException(org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY, mensagem); }
    static PerfilFcrCultura perfilCongelado(String codigo, InventariosService.Revisao revisao) {
        for (JsonNode cultura : revisao.contexto().path("catalogos").path("culturas").path("dados")) {
            if (!codigo.equals(cultura.path("codigo").asText())) continue;
            String perfil = texto(cultura, "perfilFcr", texto(cultura, "perfil_fcr", ""));
            if (perfil.isBlank()) throw bloquear("A cultura selecionada não tem uma referência de matéria seca disponível para este cálculo. Confira a cultura e os catálogos da Revisão.");
            for (PerfilFcrCultura candidato : PerfilFcrCultura.values()) {
                if (candidato.name().equalsIgnoreCase(perfil) || candidato.getCodigoCultura().equalsIgnoreCase(perfil)) return candidato;
            }
            throw bloquear("Não conseguimos usar a referência de matéria seca salva para esta cultura. Confira os catálogos da Revisão.");
        }
        throw bloquear("Não encontramos a cultura no catálogo salvo na Revisão. Confira a cultura selecionada e as referências da Revisão.");
    }

    static Campo campoAreaQueimada(JsonNode ambiente, QueimaAgricola.Ocorrencia queima, Map<String, String> origens) {
        if (queima == null)
            return obrigatorioMedida(ambiente.path("areaQueimadaHa"), "areaQueimadaHa", Set.of("ha"), origens);
        if (queima.declaracao() == DocumentoAgricola.Declaracao.NAO_OCORREU)
            return new Campo(BigDecimal.ZERO, "ha", queima.fonte() == null || queima.fonte().isBlank() ? "DOCUMENTO_SCHEMA6" : queima.fonte());
        if (queima.areaQueimadaHa() == null)
            throw bloquear("Informe a área efetivamente queimada em Queima de biomassa.");
        String fonte = queima.fonte() == null || queima.fonte().isBlank() ? "DOCUMENTO_SCHEMA6" : queima.fonte();
        return new Campo(decimal(queima.areaQueimadaHa().valor(), "areaQueimadaHa"), queima.areaQueimadaHa().unidade(), fonte);
    }

    static Map<String, String> origensAmbientais(JsonNode ambiente, JsonNode revisao) {
        Map<String, String> result = new LinkedHashMap<>();
        ambiente.path("origens").fields().forEachRemaining(e -> result.put(e.getKey(), e.getValue().asText()));
        revisao.path("origens").fields().forEachRemaining(e -> result.putIfAbsent(e.getKey(), e.getValue().asText()));
        return result;
    }

    static void validarQueimaNoEscopo(DocumentoAgricola documento, QueimaAgricola.Ocorrencia queima, Escopo escopo, BigDecimal queimada) {
        if (queima != null && escopo.talhaoId() != null
                && documento.queima().modo() == DocumentoAgricola.ModoFonte.CONSOLIDADA
                && queimada != null && queimada.signum() > 0)
            throw bloquear("Queima consolidada positiva não pode ser replicada em escopos de Talhão; distribua a ocorrência por recorte.");
        if (queima == null && escopo.talhaoId() != null && queimada != null && queimada.signum() > 0)
            throw bloquear("A área de queima precisa estar distribuída por Talhão antes de calcular Nitrate Leaching.");
        if (queimada != null && escopo.areaHa() != null && queimada.compareTo(escopo.areaHa()) > 0)
            throw bloquear("A área queimada não pode superar a área produtiva considerada no cálculo. Confira a área do Ciclo ou do Talhão.");
    }

    static Campo campoComRegional(JsonNode revisao, String revisaoNome, String legadoNome, String fator,
                                   String unidade, Map<String, String> origens) {
        JsonNode manual = primeiro(revisao.path(revisaoNome), revisao.path(legadoNome));
        Campo valor = opcionalMedida(manual, legadoNome, Set.of(unidade), origens);
        if (valor != null) return valor.comOrigem("AJUSTE_REVISAO");
        String regional = fatorRegional(revisao, fator);
        if (regional == null) throw bloquear("Informe " + RotulosCampos.nome(legadoNome) + " ou confira a referência regional salva na Revisão.");
        return new Campo(decimalRegional(regional, fator), unidade, "REGIONAL_FATOR_CONGELADO:" + fator);
    }

    static Campo campoSoloComRegional(Escopo escopo, JsonNode revisao, JsonNode ambiente, String campo,
                                       String fator, String unidade, Map<String, String> origens) {
        JsonNode soloTalhao = escopo.soloTalhao() == null ? JsonNodeFactory.instance.missingNode() : escopo.soloTalhao();
        JsonNode soloRevisao = revisao.path("solo");
        JsonNode manual = primeiro(soloTalhao.path(campo), soloRevisao.path(campo), revisao.path(campo), ambiente.path(campo));
        Campo valor = opcionalMedida(manual, campo, Set.of(unidade), origens);
        if (valor != null) return valor.comOrigem(manual == soloTalhao.path(campo) ? "AJUSTE_TALHAO"
                : manual == ambiente.path(campo) ? "MANUAL" : "AJUSTE_REVISAO");
        String regional = fatorRegional(revisao, fator);
        if (regional == null) throw bloquear("Informe " + RotulosCampos.nome(campo) + " nos dados de solo ou confira a referência regional salva na Revisão.");
        return new Campo(decimalRegional(regional, fator), unidade, "REGIONAL_FATOR_CONGELADO:" + fator);
    }

    static String fatorRegional(JsonNode revisao, String chave) {
        JsonNode fatores = revisao.path("fatoresRegionais");
        JsonNode valor = fatores.path(chave);
        if (valor.isObject()) valor = valor.path("valor");
        String texto = valor.asText("");
        return texto.isBlank() ? null : texto;
    }

    static JsonNode primeiro(JsonNode... nodes) {
        for (JsonNode node : nodes) {
            if (node == null || node.isMissingNode() || node.isNull()) continue;
            if (node.isObject()) return node;
            if (!node.asText("").isBlank()) return node;
        }
        return JsonNodeFactory.instance.missingNode();
    }

    static Campo obrigatorioMedida(JsonNode node, String nome, Set<String> unidades, Map<String, String> origens) {
        Campo valor = opcionalMedida(node, nome, unidades, origens);
        if (valor == null) throw bloquear("Informe " + nome + " com valor, unidade e fonte antes de calcular Nitrate Leaching.");
        return valor;
    }

    static Campo opcionalMedida(JsonNode node, String nome, Set<String> unidades, Map<String, String> origens) {
        Campo campo = valorMedida(node, nome, unidades, origens);
        if (campo != null && campo.fonte().isBlank()) throw bloquear("Informe a fonte de " + nome + ".");
        return campo;
    }

    static Campo valorMedida(JsonNode node, String nome, Set<String> unidades, Map<String, String> origens) {
        if (node == null || node.isMissingNode() || node.isNull() || node.isTextual() && node.asText().isBlank()) return null;
        String raw = node.has("valor") ? node.path("valor").asText("") : node.asText("");
        if (raw.isBlank()) return null;
        String unidade = node.has("unidade") ? node.path("unidade").asText("") : "";
        if (!unidades.contains(unidade)) throw bloquear("Unidade de " + nome + " não é compatível: esperado " + unidades + ".");
        BigDecimal valor = decimal(raw, nome);
        if (valor.signum() < 0) throw bloquear(nome + " não pode ser negativo.");
        String fonte = node.path("fonte").asText("");
        if (fonte.isBlank()) fonte = origens.getOrDefault(nome, "");
        return new Campo(valor, unidade, fonte);
    }

    static void exigirExtensivoDistribuido(Campo campo, Escopo escopo, String nome) {
        if (escopo.talhaoId() != null && campo != null && campo.valor().signum() > 0
                && Set.of("kg N", "t C", "kg C").contains(campo.unidade()))
            throw bloquear(nome + " está em unidade extensiva e não pode ser replicado em cada Talhão; informe kg N/ha ou a distribuição territorial.");
    }

    static BigDecimal fracao(Campo campo) {
        if (campo == null) return null;
        BigDecimal valor = "%".equals(campo.unidade())
                ? campo.valor().divide(CEM, 12, RoundingMode.HALF_UP)
                : campo.valor();
        if (valor.compareTo(BigDecimal.ONE) > 0)
            throw bloquear("Uma medida de fração deve estar entre 0 e 1 (ou percentual entre 0 e 100).");
        return valor;
    }

    static TipoResiduoCombustaoNitrateLeaching tipoQueimadoNitrate(String valor) {
        if (valor == null || valor.isBlank()) return null;
        for (TipoResiduoCombustaoNitrateLeaching tipo : TipoResiduoCombustaoNitrateLeaching.values())
            if (tipo.name().equalsIgnoreCase(valor) || tipo.descricao().equalsIgnoreCase(valor)) return tipo;
        throw bloquear("Selecione um tipo de resíduo queimado disponível para o cálculo de lixiviação de nitrato.");
    }

    static TipoResiduoCombustaoN2OAr tipoQueimadoN2o(String valor) {
        if (valor == null || valor.isBlank()) return null;
        for (TipoResiduoCombustaoN2OAr tipo : TipoResiduoCombustaoN2OAr.values())
            if (tipo.name().equalsIgnoreCase(valor) || tipo.descricao().equalsIgnoreCase(valor)) return tipo;
        throw bloquear("Selecione um tipo de resíduo queimado disponível para o cálculo de N₂O.");
    }

    static TipoSoloOrganicoN2OAr tipoSolo(String valor) {
        if (valor == null || valor.isBlank()) return null;
        for (TipoSoloOrganicoN2OAr tipo : TipoSoloOrganicoN2OAr.values())
            if (tipo.name().equalsIgnoreCase(valor) || tipo.descricao().equalsIgnoreCase(valor)) return tipo;
        throw bloquear("Selecione um tipo de solo orgânico disponível para o cálculo de N₂O.");
    }

    static BigDecimal decimalRegional(String raw, String campo) {
        try {
            if (raw == null || !raw.matches("\\d+(\\.\\d+)?")) throw new NumberFormatException();
            BigDecimal valor = new BigDecimal(raw);
            if (valor.precision() - valor.scale() > 18) throw new NumberFormatException();
            return valor;
        } catch (NumberFormatException ex) {
            throw bloquear("Não conseguimos ler a referência regional de " + RotulosCampos.nome(campo) + ". Confira os dados salvos na Revisão.");
        }
    }

    static String texto(JsonNode node, String campo, String padrao) {
        if (node == null || node.isMissingNode() || node.isNull()) return padrao;
        String valor = node.path(campo).asText("");
        return valor.isBlank() ? padrao : valor;
    }

    static void exigirFonte(Map<String, String> origens, String campo, String mensagem) {
        if (origens.getOrDefault(campo, "").isBlank()) throw bloquear(mensagem);
    }

    static boolean temAplicacao(List<DocumentoAgricola.Entrada> entradas) {
        if (entradas == null) return false;
        return entradas.stream().anyMatch(e -> e != null && e.declaracao() == DocumentoAgricola.Declaracao.INFORMADO
                && Set.of(DocumentoAgricola.TipoEntrada.FERTILIZANTE_MINERAL,
                DocumentoAgricola.TipoEntrada.FERTILIZANTE_ORGANICO,
                DocumentoAgricola.TipoEntrada.VINHACA).contains(e.tipo()));
    }
    static String campoManure(GrupoAnimal grupo, TipoManure tipo) {
        return switch (grupo) {
            case CATTLE -> switch (tipo) {
                case LIQUID_MANURE, LOW_EXCREMENT_LIQUID_MANURE -> "cattleLiquidManureKgNHa";
                case CATTLE_SLURRY -> "cattleSlurryKgNHa";
                case STAPLE_MANURE -> "cattleStapleManureKgNHa";
                case SOLID_MANURE_FORM_LOOSE_HOUSING -> "cattleLooseHousingManureKgNHa";
                default -> throw bloquear("Esta combinação de grupo animal e tipo de esterco não tem referência de nitrogênio total disponível. Confira as opções selecionadas.");
            };
            case PIGS -> switch (tipo) {
                case LIQUID_MANURE -> "pigLiquidManureKgNHa";
                case SOLID_MANURE -> "pigSolidManureKgNHa";
                default -> throw bloquear("Esta combinação de grupo animal e tipo de esterco não tem referência de nitrogênio total disponível. Confira as opções selecionadas.");
            };
            case POULTRY -> switch (tipo) {
                case LAYING_HEN_LITTER -> "layingHenLitterKgNHa";
                case BROILER_MANURE, DRIED_POULTRY_LITTER -> "broilerLitterKgNHa";
                case LAYING_HEN_MANURE -> "layingHenManureKgNHa";
                default -> throw bloquear("Esta combinação de grupo animal e tipo de esterco não tem referência de nitrogênio total disponível. Confira as opções selecionadas.");
            };
        };
    }
    static boolean escoposDistribuidos(DocumentoAgricola doc) {
        return doc.queima() != null && doc.queima().modo() == DocumentoAgricola.ModoFonte.DISTRIBUIDA
                || doc.etapas().stream().filter(e -> e.declaracao() == DocumentoAgricola.Declaracao.INFORMADO && e.fonte().modo() == DocumentoAgricola.ModoFonte.DISTRIBUIDA)
                .flatMap(e -> e.recortes() == null ? java.util.stream.Stream.<DocumentoAgricola.RecorteEtapa>empty() : e.recortes().stream())
                .anyMatch(r -> r.declaracao() == DocumentoAgricola.Declaracao.INFORMADO && temAplicacao(r.entradas()));
    }
    static String incompatibilidadeEscopos(DocumentoAgricola doc) {
        boolean consolidada = doc.etapas().stream().anyMatch(e -> e.declaracao() == DocumentoAgricola.Declaracao.INFORMADO
                && e.fonte().modo() == DocumentoAgricola.ModoFonte.CONSOLIDADA && temAplicacao(e.entradas()));
        if (!consolidada || !escoposDistribuidos(doc)) return null;
        return doc.queima() != null && doc.queima().modo() == DocumentoAgricola.ModoFonte.DISTRIBUIDA
                ? "Nitrate Leaching exige aplicações por Talhão quando a queima é distribuída; não é permitido somar escopos incompatíveis nem ratear aplicações consolidadas."
                : "Nitrate Leaching exige aplicações todas consolidadas ou todas distribuídas; não é permitido somar escopos incompatíveis.";
    }
}
