package com.agricycle.p03.trabalho;

import com.agricycle.p03.culturas.PerfilFcrCultura;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.util.*;

/** Frações compartilhadas: seleção vazia é pendência; zero conserva o retorno ao padrão do método. */
final class FatoresProducao {
    static final String BASE_PRODUCAO = "MASSA_FRESCA";
    static final String FONTE_BASE_PRODUCAO = "Produção informada considerada massa fresca colhida por regra do sistema";
    static final String SECA = "fracaoMateriaSecaManual", CARBONO = "fracaoCarbonoMateriaSeca", NECESSARIA = "fracaoMateriaSecaNecessaria";
    static final Set<String> CAMPOS = Set.of(SECA, CARBONO);
    record Decisao(String valor, String unidade, String origem, String disponibilidade, String fonte, String motivo, boolean manual) {
        BigDecimal exigir() {
            if (!"DISPONIVEL".equals(disponibilidade)) throw AdaptadorCarbonoComum.bloquear(motivo);
            return new BigDecimal(valor);
        }
        String destinoMateriaSeca() { return "DADO_NECESSARIO".equals(origem) ? NECESSARIA : SECA; }
        String canonico() { return "DISPONIVEL".equals(disponibilidade) ? new BigDecimal(valor).stripTrailingZeros().toPlainString() : valor; }
    }
    static Decisao seca(DocumentoAgricola doc, InventariosService.Revisao revisao) {
        var a = doc.contextoAmbiental();
        return resolver(a == null ? null : a.fracaoMateriaSecaManual(), a == null ? null : a.fracaoMateriaSecaNecessaria(), a == null ? null : a.personalizacaoProducao(), SECA,
                AdaptadorCarbonoComum.origemContexto(a, SECA, ""), AdaptadorCarbonoComum.origemContexto(a, NECESSARIA, ""), referenciaSeca(doc.culturaCodigo(), revisao.contexto()));
    }
    static Decisao carbono(DocumentoAgricola doc) {
        var a = doc.contextoAmbiental(); var c = doc.contextoCarbono();
        return resolver(c == null ? null : c.fracaoCarbonoMateriaSeca(), null, a == null ? null : a.personalizacaoProducao(), CARBONO,
                c == null ? "" : c.fonteFracaoCarbono(), "", referenciaCarbono());
    }
    static Decisao seca(JsonNode doc, JsonNode contexto) { return resolver(medida(doc.path("contextoAmbiental").path(SECA)), medida(doc.path("contextoAmbiental").path(NECESSARIA)), modo(doc), SECA, doc.at("/contextoAmbiental/origens/" + SECA).asText(""), doc.at("/contextoAmbiental/origens/" + NECESSARIA).asText(""), referenciaSeca(doc.path("culturaCodigo").asText(), contexto)); }
    static Decisao carbono(JsonNode doc) { return resolver(medida(doc.path("contextoCarbono").path(CARBONO)), null, modo(doc), CARBONO, doc.at("/contextoCarbono/fonteFracaoCarbono").asText(""), "", referenciaCarbono()); }
    private static PersonalizacaoFatores modo(JsonNode doc) {
        var m = doc.at("/contextoAmbiental/personalizacaoProducao");
        if (!m.isObject()) return null;
        List<String> campos = new ArrayList<>(); m.path("campos").forEach(c -> campos.add(c.asText()));
        return new PersonalizacaoFatores(m.path("ativo").asBoolean(), campos, List.of());
    }
    private static DocumentoAgricola.Medida medida(JsonNode node) {
        return node.isObject() ? new DocumentoAgricola.Medida(node.path("valor").asText(""), node.path("unidade").asText("fracao"), node.path("escala").asInt(6)) : null;
    }
    private static Decisao resolver(DocumentoAgricola.Medida medida, DocumentoAgricola.Medida dadoNecessario, PersonalizacaoFatores modo, String campo, String fonte, String fonteNecessaria, Decisao referencia) {
        boolean selecionado = modo == null ? medida != null : modo.ativo() && modo.campos() != null && modo.campos().contains(campo);
        boolean necessario = SECA.equals(campo) && !"DISPONIVEL".equals(referencia.disponibilidade());
        if (!selecionado && !necessario) return referencia;
        if (!selecionado && necessario) { medida = dadoNecessario; fonte = fonteNecessaria; }
        String valor = medida == null ? "" : Objects.toString(medida.valor(), "");
        String origem = selecionado ? "AJUSTE_CICLO" : "DADO_NECESSARIO";
        String mensagem = "Informe a fração de " + (SECA.equals(campo) ? "matéria seca" : "carbono") + (necessario ? "; a cultura não tem referência válida." : " ou use Voltar ao valor default.");
        if (valor.isBlank()) return new Decisao("", medida == null ? "fracao" : medida.unidade(), origem, "AUSENTE", Objects.toString(fonte, ""), mensagem, true);
        try {
            BigDecimal numero = new BigDecimal(valor);
            if (!valor.matches("\\d+(\\.\\d+)?") || medida == null || !Set.of("fracao", "%").contains(medida.unidade()) || numero.scale() > medida.escala()) throw new IllegalArgumentException();
            if ("%".equals(medida.unidade())) numero = numero.movePointLeft(2);
            if (numero.signum() < 0 || numero.compareTo(BigDecimal.ONE) > 0) throw new IllegalArgumentException();
            if (numero.signum() == 0) {
                if ("DISPONIVEL".equals(referencia.disponibilidade())) return referencia; // Exceção dos motores existentes.
                return new Decisao(valor, medida.unidade(), origem, "AUSENTE", Objects.toString(fonte, ""),
                        "A cultura não tem referência válida de matéria seca. Informe uma fração maior que zero.", true);
            }
            return new Decisao(numero.toPlainString(), "fracao", origem, "DISPONIVEL", Objects.toString(fonte, ""), "Fração manual em uso; sem citação obrigatória.", true);
        } catch (IllegalArgumentException erro) {
            return new Decisao(valor, medida == null ? "fracao" : medida.unidade(), origem, "INVALIDO", Objects.toString(fonte, ""), (SECA.equals(campo) ? "Matéria seca colhida: " : "Carbono da matéria seca: ") + "informe fração entre zero e um ou percentual entre zero e cem, respeitando as casas decimais.", true);
        }
    }
    private static Decisao referenciaCarbono() { return new Decisao("0.475", "fracao", "PADRAO_MODELO", "DISPONIVEL", "WFLDB 2019; Carbon Uptake", "Padrão metodológico de carbono; zero retorna a este padrão.", false); }
    static Decisao referenciaSeca(String codigo, JsonNode contexto) {
        for (var cultura : contexto.at("/catalogos/culturas/dados")) if (codigo.equals(cultura.path("codigo").asText())) {
            String nome = cultura.path("perfilFcr").asText(cultura.path("perfil_fcr").asText(""));
            if (nome.isBlank()) return semReferencia("AUSENTE", "A cultura não tem referência de matéria seca. Informe a fração necessária.");
            for (var perfil : PerfilFcrCultura.values()) if (perfil.name().equalsIgnoreCase(nome) || perfil.getCodigoCultura().equalsIgnoreCase(nome)) {
                try {
                    var valor = new BigDecimal(cultura.at("/parametrosFcr/fracaoMateriaSeca").asText(""));
                    if (valor.compareTo(perfil.getFracaoMateriaSeca()) != 0 || valor.signum() <= 0 || valor.compareTo(BigDecimal.ONE) > 0) break;
                    return new Decisao(valor.toPlainString(), "fracao", "CATALOGO_CONGELADO", "DISPONIVEL", contexto.at("/catalogos/culturas/fonte").asText("Catálogo da Revisão"), "Referência congelada da cultura; zero retorna ao catálogo.", false);
                } catch (NumberFormatException ignorada) { break; }
            }
            return semReferencia("INVALIDO", "A referência de matéria seca está incompleta ou incompatível. Informe a fração necessária ou confira o catálogo da Revisão.");
        }
        return semReferencia("AUSENTE", "Cultura ausente do catálogo congelado. Confira a cultura e informe a matéria seca necessária.");
    }
    private static Decisao semReferencia(String situacao, String motivo) { return new Decisao("", "fracao", "CATALOGO_CONGELADO", situacao, "Catálogo da Revisão", motivo, false); }
    static void migrar(ObjectNode documento) {
        if (!documento.path("contextoAmbiental").isObject() && !documento.path("contextoCarbono").has(CARBONO)) return;
        var a = documento.withObject("/contextoAmbiental");
        boolean modoAnterior = a.path("personalizacaoProducao").isObject();
        var modo = a.withObject("/personalizacaoProducao");
        if (modoAnterior && !modo.hasNonNull("camposConvertidos")) {
            modo.putArray("camposConvertidos").add(SECA).add(CARBONO);
            return;
        }
        if (!modo.has("ativo")) modo.put("ativo", false);
        var campos = modo.withArray("campos");
        var convertidos = modo.withArray("camposConvertidos");
        for (String campo : List.of(SECA, CARBONO)) {
            if (contem(convertidos, campo)) continue;
            boolean iniciado = (SECA.equals(campo) ? a : documento.path("contextoCarbono")).has(campo);
            if (iniciado && !contem(campos, campo)) { campos.add(campo); if (!modoAnterior) modo.put("ativo", true); }
            convertidos.add(campo);
        }
    }
    private static boolean contem(JsonNode itens, String campo) { for (var item : itens) if (campo.equals(item.asText())) return true; return false; }
}
