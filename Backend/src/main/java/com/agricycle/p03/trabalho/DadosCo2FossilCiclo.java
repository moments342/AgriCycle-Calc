package com.agricycle.p03.trabalho;

import com.agricycle.p03.fertilizantes.CatalogoComposicaoFertilizantes;
import com.agricycle.p03.fertilizantes.ComposicaoFertilizante;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** Leitura e classificação puras, compartilhadas pela preparação e pelo diagnóstico. */
@Component
class DadosCo2FossilCiclo {
    static final Set<String> TIPOS = Set.of("CALCARIO_NAO_DOLOMITICO", "CALCARIO_DOLOMITICO", "UREIA", "UAN", "UAS");
    private final ObjectMapper json;
    DadosCo2FossilCiclo(ObjectMapper json) { this.json = json; }
    record Classificacao(String tipo, String fonte, String origem, String produtoCanonico,
                                 ComposicaoFertilizante composicao) { }
    boolean exigeMapeamentoCo2(DocumentoAgricola.Entrada entrada, CatalogoComposicaoFertilizantes catalogo) {
        if (entrada.tipo() == DocumentoAgricola.TipoEntrada.OPERACAO) return false;
        if (entrada.co2Fossil() != null || entrada.tipo() == DocumentoAgricola.TipoEntrada.CORRETIVO) return true;
        if (entrada.tipo() != DocumentoAgricola.TipoEntrada.FERTILIZANTE_MINERAL) return false;
        var composicao = catalogo.buscar(entrada.produto());
        // Um produto desconhecido não comprova ausência de carbono fóssil.
        return composicao.isEmpty() || composicao.flatMap(c -> tipoProduto(c.nome())).isPresent();
    }

    Classificacao classificar(DocumentoAgricola.Entrada entrada, CatalogoComposicaoFertilizantes catalogo) {
        Optional<ComposicaoFertilizante> composicao = entrada.tipo() == DocumentoAgricola.TipoEntrada.FERTILIZANTE_MINERAL
                ? catalogo.buscar(entrada.produto()) : Optional.empty();
        String conhecido = composicao.flatMap(item -> tipoProduto(item.nome())).orElse(null);
        DocumentoAgricola.Co2Fossil declarado = entrada.co2Fossil();
        String tipo = declarado == null || declarado.tipo() == null ? "" : declarado.tipo().strip().toUpperCase(Locale.ROOT);
        if (declarado != null) {
            if (!TIPOS.contains(tipo)) throw AdaptadorCarbonoComum.bloquear("Selecione uma das fontes de CO₂ fóssil disponíveis no formulário.");
            if (declarado.fonte() == null || declarado.fonte().isBlank())
                throw AdaptadorCarbonoComum.bloquear("A classificação manual de CO2 fóssil exige sua fonte.");
        }
        if (conhecido != null) {
            if (declarado != null && !conhecido.equals(tipo))
                throw AdaptadorCarbonoComum.bloquear("A classificação de CO2 fóssil de " + entrada.produto()
                        + " difere da referência salva. Retire a classificação manual para usar a referência do catálogo.");
            return new Classificacao(conhecido, declarado == null ? composicao.get().fonte() : declarado.fonte(),
                    declarado == null ? "CATALOGO_CONGELADO" : "DECLARADA", nomeCanonico(conhecido), composicao.get());
        }
        if (declarado == null) {
            if (entrada.tipo() == DocumentoAgricola.TipoEntrada.FERTILIZANTE_MINERAL && composicao.isEmpty())
                throw AdaptadorCarbonoComum.bloquear("O produto " + entrada.produto()
                        + " não possui uma classificação de CO₂ fóssil salva na Revisão. Informe a classificação e sua fonte.");
            return null;
        }
        // A manual classification is metadata only.  It must not replace an
        // unknown product name with a catalog name and silently import a catalog
        // composition.  If it is a fertilizer, processarEntradas requires the
        // original product composition explicitly.
        return new Classificacao(tipo, declarado.fonte(), "DECLARADA", null, null);
    }

    CatalogoComposicaoFertilizantes catalogoDaRevisao(InventariosService.Revisao revisao) {
        List<ComposicaoFertilizante> dados = json.convertValue(revisao.contexto().path("catalogos").path("fertilizantes").path("dados"),
                new TypeReference<List<ComposicaoFertilizante>>() { });
        if (dados.isEmpty()) throw AdaptadorCarbonoComum.bloquear("A Revisão não tem referências de fertilizantes salvas. Confira os catálogos na atualização do contexto da Revisão.");
        return new CatalogoComposicaoFertilizantes(dados);
    }

    private Optional<String> tipoProduto(String nome) {
        String chave = chave(nome);
        if (Set.of("UREA", "UREIA").contains(chave)) return Optional.of("UREIA");
        if (Set.of("UREAAMMONIUMNITRATEUAN", "UAN").contains(chave)) return Optional.of("UAN");
        if (Set.of("UREAAMMONIUMSULPHATEUAS", "UAS").contains(chave)) return Optional.of("UAS");
        return Optional.empty();
    }

    private String nomeCanonico(String tipo) {
        return switch (tipo) {
            case "UREIA" -> "Urea";
            case "UAN" -> "Urea Ammonium Nitrate (UAN)";
            case "UAS" -> "Urea Ammonium Sulphate (UAS)";
            default -> null;
        };
    }

    private String chave(String valor) {
        String semAcentos = Normalizer.normalize(valor == null ? "" : valor, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcentos.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }
}
