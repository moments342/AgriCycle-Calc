package com.agricycle.p03.trabalho;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import com.agricycle.p03.fertilizantes.CatalogoComposicaoFertilizantes;
import com.agricycle.p03.fertilizantes.ComposicaoFertilizante;

/** Visão derivada de preenchimento; nunca é usada como entrada de motor. */
public final class OverviewCiclo {
    private OverviewCiclo() { }
    public record Produtos(String situacao, List<String> valores) { }
    public record Quantidade(DocumentoAgricola.TipoEntrada tipo, DocumentoAgricola.Medida medida, String regra) { }
    public record Etapa(UUID etapaId, String situacao, Produtos produtos, List<Quantidade> quantidades, List<CamposOverview.Campo> campos) { }
    private record Chave(DocumentoAgricola.TipoEntrada tipo, String unidade) { }

    static List<Etapa> derivar(DocumentoAgricola documento, List<DocumentoAgricola.Pendencia> pendencias, InventariosService.Revisao revisao) {
        List<ComposicaoFertilizante> composicoes = new ArrayList<>();
        revisao.contexto().path("catalogos").path("fertilizantes").path("dados").forEach(c -> composicoes.add(new ComposicaoFertilizante(c.path("nome").asText(),
                new BigDecimal(c.path("fracaoNitrogenio").asText()), new BigDecimal(c.path("fracaoP2o5").asText()), new BigDecimal(c.path("fracaoK2o").asText()), c.path("fonte").asText())));
        var catalogo = new CatalogoComposicaoFertilizantes(composicoes);
        return documento.etapas().stream().map(e -> derivarEtapa(documento, e, pendencias, catalogo, revisao)).toList();
    }

    private static Etapa derivarEtapa(DocumentoAgricola documento, DocumentoAgricola.Etapa etapa, List<DocumentoAgricola.Pendencia> pendencias, CatalogoComposicaoFertilizantes catalogo, InventariosService.Revisao revisao) {
        Set<String> campos = new HashSet<>(Set.of("area", "areasTalhoes", "talhaoIds"));
        etapa.entradas().forEach(e -> campos.add("entrada:" + e.id()));
        if (etapa.recortes() != null) etapa.recortes().forEach(r -> r.entradas().forEach(e -> campos.add("entrada:" + e.id())));
        if (pendencias.stream().anyMatch(p -> campos.stream().anyMatch(c -> p.campo().equals(c) || p.campo().startsWith(c + "/")) || p.campo().startsWith("etapa:" + etapa.id())))
            return new Etapa(etapa.id(), "PENDENTE", new Produtos("PENDENTE", List.of()), List.of(), List.of());
        BigDecimal areaCiclo = new BigDecimal(documento.area().valor());
        var recortes = RecortesCiclo.daEtapa(documento, etapa, revisao);
        Map<Chave, BigDecimal> somas = new LinkedHashMap<>();
        Map<Chave, Integer> escalas = new HashMap<>();
        Set<String> produtos = new LinkedHashSet<>();
        boolean haEntradasInformadas = false;
        List<Set<String>> porRecorte = new ArrayList<>();
        for (var recorte : recortes) {
            Set<String> nomes = new TreeSet<>();
            for (var entrada : recorte.entradas()) {
                if (entrada.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
                haEntradasInformadas = true;
                if (!entrada.produto().isBlank()) { nomes.add(entrada.produto()); produtos.add(entrada.produto()); }
                if (entrada.tipo() == DocumentoAgricola.TipoEntrada.DEFENSIVO && entrada.quantidade().valor().isBlank()) continue;
                BigDecimal valor = new BigDecimal(entrada.quantidade().valor());
                String unidade = entrada.quantidade().unidade();
                if ("t".equals(unidade) || "t/ha".equals(unidade)) {
                    valor = valor.movePointRight(3); unidade = unidade.replace("t", "kg");
                } else if ("L".equals(unidade) || "L/ha".equals(unidade)) {
                    valor = valor.movePointLeft(3); unidade = unidade.replace("L", "m3");
                } else if ("mm".equals(unidade)) {
                    valor = valor.movePointRight(1); unidade = "m3/ha";
                }
                var chave = new Chave(entrada.tipo(), unidade);
                escalas.merge(chave, Math.max(6, valor.scale()), Math::max);
                if (unidade.endsWith("/ha")) valor = valor.multiply(recorte.areaHa());
                somas.merge(chave, valor, BigDecimal::add);
            }
            porRecorte.add(nomes);
        }
        List<Quantidade> quantidades = somas.entrySet().stream().map(item -> {
            boolean porHa = item.getKey().unidade().endsWith("/ha");
            BigDecimal valor = porHa ? item.getValue().divide(areaCiclo, escalas.get(item.getKey()), RoundingMode.HALF_UP) : item.getValue();
            return new Quantidade(item.getKey().tipo(), new DocumentoAgricola.Medida(valor.stripTrailingZeros().toPlainString(), item.getKey().unidade(), Math.max(6, valor.stripTrailingZeros().scale())),
                    porHa ? "PONDERACAO_POR_AREA" : "SOMA");
        }).toList();
        String situacaoProdutos = porRecorte.stream().distinct().count() > 1 ? "VARIA_POR_TALHAO" : produtos.isEmpty() ? haEntradasInformadas ? "NAO_INFORMADO" : "NAO_OCORREU" : "INFORMADO";
        return new Etapa(etapa.id(), "DISPONIVEL", new Produtos(situacaoProdutos, List.copyOf(produtos)), quantidades, CamposOverview.derivar(recortes, catalogo));
    }
}
