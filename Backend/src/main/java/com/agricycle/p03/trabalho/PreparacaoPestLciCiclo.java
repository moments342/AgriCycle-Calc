package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.*;
import static com.agricycle.p03.trabalho.PestLciAgricola.Campo.*;
import static com.agricycle.p03.trabalho.PestLciAgricola.valor;

/** Seleção e validade da entrada manual. Não projeta destinos nem calcula emissões. */
final class PreparacaoPestLciCiclo {
    private PreparacaoPestLciCiclo() { }
    record Selecao(BigDecimal ar, boolean arInicial, BigDecimal campo, BigDecimal foraCampo,
            boolean parInicial, BigDecimal fora, boolean foraInicial) { }
    static Selecao selecionar(PestLciAgricola r) {
        var ar = valor(r.inicial(), AIR);
        boolean inicial = valor(r.inicial(), FIELD_SOIL_SURFACE) != null || valor(r.inicial(), OFF_FIELD_SURFACE) != null;
        var par = inicial ? r.inicial() : r.secundaria();
        var fora = valor(r.inicial(), OFF_FIELD_SURFACE);
        return new Selecao(ar != null ? ar : valor(r.secundaria(), AIR), ar != null,
                valor(par, FIELD_SOIL_SURFACE), valor(par, OFF_FIELD_SURFACE), inicial,
                fora != null ? fora : valor(r.secundaria(), OFF_FIELD_SURFACE), fora != null);
    }
    record Fator(String chave, String nome, String situacao, String valor, String motivo) { }
    static List<Fator> fatores(JsonNode contexto) {
        var itens = new ArrayList<Fator>();
        var chaves = List.of("agriculturalSoilFactor", "naturalVegetationFactor", "waterFactor");
        var nomes = List.of("Fração destinada ao solo agrícola", "Fração destinada ao solo natural", "Fração destinada à água superficial");
        BigDecimal soma = BigDecimal.ZERO;
        for (int i = 0; i < chaves.size(); i++) {
            var node = contexto.path("fatoresRegionais").path(chaves.get(i));
            String situacao = node.isMissingNode() || node.isNull() || node.asText().isBlank() ? "AUSENTE" : "DISPONIVEL";
            try {
                if (!node.isNumber() && !node.isTextual()) throw new NumberFormatException();
                var numero = new BigDecimal(node.asText());
                if (numero.signum() < 0 || numero.compareTo(BigDecimal.ONE) > 0) throw new NumberFormatException();
                soma = soma.add(numero);
            } catch (NumberFormatException e) { if (!situacao.equals("AUSENTE")) situacao = "INVALIDO"; }
            itens.add(new Fator(chaves.get(i), nomes.get(i), situacao, node.asText(""),
                    "Fração preservada na Revisão, entre zero e um. Confira a referência regional; o formulário não substitui esse contexto congelado."));
        }
        boolean legiveis = itens.stream().allMatch(f -> f.situacao().equals("DISPONIVEL"));
        itens.add(new Fator("somaDestinos", "Distribuição regional completa", !legiveis ? "DISPENSADO"
                : soma.subtract(BigDecimal.ONE).abs().compareTo(new BigDecimal("0.000000001")) > 0 ? "INVALIDO" : "DISPONIVEL", "",
                "As três frações de destino devem somar um, com tolerância de 0,000000001. Sem uma repartição válida, nenhuma projeção parcial é publicada."));
        return List.copyOf(itens);
    }
    static void exigirFatores(JsonNode contexto) {
        fatores(contexto).stream().filter(f -> List.of("AUSENTE", "INVALIDO").contains(f.situacao())).findFirst()
                .ifPresent(f -> { throw new IllegalArgumentException(f.motivo()); });
    }
}
