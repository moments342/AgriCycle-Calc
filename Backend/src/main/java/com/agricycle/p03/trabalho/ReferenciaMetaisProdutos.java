package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;

/** Referência imutável da ICVCalc. Lacunas permanecem ausentes; análises manuais prevalecem. */
final class ReferenciaMetaisProdutos {
    record Produto(String id, String nome, String rotulo, TipoEntrada tipoEntrada, List<String> aliases,
                   String unidade, String fonte, MetaisAgricolas.Valores valores) {
        MetaisAgricolas.Teores teores() { return new MetaisAgricolas.Teores(unidade, "Catálogo de teores de metais", valores); }
    }
    record Catalogo(String versao, String fonte, String sha256Origem, List<Produto> produtos) { }
    static final Catalogo CATALOGO = carregar();

    private ReferenciaMetaisProdutos() { }

    static Optional<Produto> buscar(Entrada entrada) {
        String referencia = entrada.metais() == null ? null : entrada.metais().produtoReferencia();
        if (referencia != null && !referencia.isBlank()) return CATALOGO.produtos().stream()
                .filter(p -> p.tipoEntrada() == entrada.tipo() && p.id().equals(referencia)).findFirst();
        String nome = entrada.produto();
        if (entrada.tipo() == TipoEntrada.CORRETIVO && entrada.co2Fossil() != null
                && ("CALCARIO_DOLOMITICO".equals(entrada.co2Fossil().tipo()) || "CALCARIO_NAO_DOLOMITICO".equals(entrada.co2Fossil().tipo()))) nome = "Limestone";
        String chave = chave(nome);
        return CATALOGO.produtos().stream().filter(p -> p.tipoEntrada() == entrada.tipo()
                && (chave(p.nome()).equals(chave) || chave(p.rotulo()).equals(chave)
                || p.aliases().stream().anyMatch(a -> chave(a).equals(chave)))).findFirst();
    }

    static boolean manual(Entrada entrada) { return entrada.metais() != null && entrada.metais().teores() != null && !Boolean.TRUE.equals(entrada.metais().usarReferencia()); }

    static MetaisAgricolas.Composicao efetiva(Entrada entrada) {
        var original = entrada.metais();
        if (manual(entrada)) return original;
        var referencia = buscar(entrada).orElse(null);
        if (referencia == null && original == null) return null;
        return new MetaisAgricolas.Composicao(referencia == null ? null : referencia.teores(), original == null ? null : original.fracaoMateriaSeca(),
                original == null ? null : original.fonteMateriaSeca(), original == null ? null : original.densidadeKgM3(),
                original == null ? null : original.fonteDensidade(), referencia == null ? original.produtoReferencia() : referencia.id(), true);
    }

    private static String chave(String nome) {
        return Normalizer.normalize(nome == null ? "" : nome, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }

    private static Catalogo carregar() {
        try (var arquivo = ReferenciaMetaisProdutos.class.getResourceAsStream("/metais-produtos-icv-v1.json")) {
            if (arquivo == null) throw new IllegalStateException("Referência de metais não encontrada.");
            return new ObjectMapper().readValue(arquivo, Catalogo.class);
        } catch (IOException e) { throw new IllegalStateException("Não foi possível carregar a referência de metais.", e); }
    }
}
