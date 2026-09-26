package com.agricycle.p03.trabalho;

import com.agricycle.p03.fertilizantes.AplicacaoFertilizante;
import com.agricycle.p03.fertilizantes.CatalogoComposicaoFertilizantes;
import com.agricycle.p03.fertilizantes.ComposicaoFertilizante;
import com.agricycle.p03.fertilizantes.NormalizadorNutrientesFertilizante;
import com.agricycle.p03.fertilizantes.NutrientesFertilizanteResultado;
import com.agricycle.p03.emissoes.co2fossil.EntradaCo2FossilRequest;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Seleciona somente origens explícitas do contrato de CO2 fóssil. */
@Component
class AdaptadorCo2FossilCiclo {
    static final String VERSAO = "ciclo-co2-fossil-v1";
    private static final BigDecimal MIL = new BigDecimal("1000");
    private static final Set<String> TIPOS = Set.of("CALCARIO_NAO_DOLOMITICO", "CALCARIO_DOLOMITICO", "UREIA", "UAN", "UAS");
    private final ObjectMapper json;

    AdaptadorCo2FossilCiclo(ObjectMapper json) { this.json = json; }

    boolean ausenciaDeclarada(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        var catalogo = catalogoDaRevisao(revisao);
        List<DocumentoAgricola.Entrada> entradas = new ArrayList<>();
        for (var etapa : documento.etapas()) {
            entradas.addAll(etapa.entradas());
            if (etapa.recortes() != null) etapa.recortes().forEach(r -> entradas.addAll(r.entradas()));
        }
        var fontes = entradas.stream().filter(e -> exigeMapeamentoCo2(e, catalogo)).toList();
        return !fontes.isEmpty() && fontes.stream().allMatch(e -> e.declaracao() == DocumentoAgricola.Declaracao.NAO_OCORREU);
    }

    record Plano(ObjectNode consolidado, EntradaCo2FossilRequest entrada, BigDecimal areaHa,
                 BigDecimal producaoTon, List<ObjectNode> subexecucoes) { }

    private record Classificacao(String tipo, String fonte, String origem, String produtoCanonico,
                                 ComposicaoFertilizante composicao) { }
    private record Totais(BigDecimal calcarioNaoDolomitico, BigDecimal calcarioDolomitico,
                          BigDecimal ureia, BigDecimal uan, BigDecimal uas) {
        Totais() { this(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO); }
        Totais adicionar(String tipo, BigDecimal quantidade) {
            return switch (tipo) {
                case "CALCARIO_NAO_DOLOMITICO" -> new Totais(calcarioNaoDolomitico.add(quantidade), calcarioDolomitico, ureia, uan, uas);
                case "CALCARIO_DOLOMITICO" -> new Totais(calcarioNaoDolomitico, calcarioDolomitico.add(quantidade), ureia, uan, uas);
                case "UREIA" -> new Totais(calcarioNaoDolomitico, calcarioDolomitico, ureia.add(quantidade), uan, uas);
                case "UAN" -> new Totais(calcarioNaoDolomitico, calcarioDolomitico, ureia, uan.add(quantidade), uas);
                case "UAS" -> new Totais(calcarioNaoDolomitico, calcarioDolomitico, ureia, uan, uas.add(quantidade));
                default -> throw AdaptadorCarbonoComum.bloquear("Tipo de fonte de CO2 fóssil não reconhecido.");
            };
        }
    }

    Plano planejar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        BigDecimal areaTotal = AdaptadorCarbonoComum.positivo(documento.area(), "Área do Ciclo");
        BigDecimal producaoTotal = AdaptadorCarbonoComum.positivoToneladas(documento.producaoTotal());
        CatalogoComposicaoFertilizantes catalogo = catalogoDaRevisao(revisao);
        NormalizadorNutrientesFertilizante normalizador = new NormalizadorNutrientesFertilizante(catalogo);
        Totais totais = new Totais();
        ArrayNode origens = json.createArrayNode();
        List<ObjectNode> subexecucoes = new ArrayList<>();

        for (DocumentoAgricola.Etapa etapa : documento.etapas()) {
            if (etapa.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
            if (etapa.fonte().modo() == DocumentoAgricola.ModoFonte.CONSOLIDADA) {
                totais = processarEntradas(etapa.id(), null, etapa.entradas(), areaTotal, catalogo, normalizador, totais, origens);
                continue;
            }
            for (RecortesCiclo.Recorte recorte : RecortesCiclo.daEtapa(documento, etapa, revisao)) {
                if (recorte.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
                // A massa usa a área ocupada; a produção territorial permanece opcional.
                boolean fonteNoRecorte = possuiFonteCo2(recorte.entradas(), catalogo);
                if (!fonteNoRecorte) continue;
                BigDecimal areaRecorte = recorte.areaHa();
                if (areaRecorte == null || areaRecorte.signum() <= 0)
                    throw AdaptadorCarbonoComum.bloquear("Confira a área de cada Talhão antes de calcular CO₂ fóssil. Todas as áreas utilizadas precisam ser maiores que zero.");
                ArrayNode origensRecorte = json.createArrayNode();
                totais = processarEntradas(etapa.id(), recorte.talhaoId(), recorte.entradas(), areaRecorte,
                        catalogo, normalizador, totais, origensRecorte);
                origens.addAll(origensRecorte);
                ObjectNode subexecucao = json.createObjectNode().put("etapaId", etapa.id().toString())
                        .put("talhaoId", recorte.talhaoId().toString()).put("situacao", "AGREGADO_NO_CICLO");
                ObjectNode adaptacaoRecorte = subexecucao.putObject("adaptacao")
                        .put("versaoAdaptador", VERSAO).put("escopo", "RECORTE")
                        .put("areaHa", areaRecorte);
                if (recorte.producaoTon() != null) {
                    adaptacaoRecorte.put("producaoTon", recorte.producaoTon())
                            .put("produtividadeTonHa", recorte.producaoTon().divide(areaRecorte, 12, RoundingMode.HALF_UP));
                } else {
                    adaptacaoRecorte.putNull("producaoTon").putNull("produtividadeTonHa");
                }
                adaptacaoRecorte.set("origensAplicacoes", origensRecorte.deepCopy());
                adaptacaoRecorte.set("aplicacoesNormalizadas", origensRecorte.deepCopy());
                // O motor executa o agregado; o recorte preserva as aplicações que o compõem.
                subexecucao.putNull("resultado");
                subexecucoes.add(subexecucao);
            }
        }
        if (origens.isEmpty()) return null;
        EntradaCo2FossilRequest entrada = new EntradaCo2FossilRequest(
                totais.calcarioNaoDolomitico(), totais.calcarioDolomitico(), totais.ureia(), totais.uan(), totais.uas());
        ObjectNode adaptacao = json.createObjectNode().put("motor", "CO2_FOSSIL").put("versaoAdaptador", VERSAO)
                .put("escopo", "CICLO_AGREGADO").put("areaHa", areaTotal).put("producaoTon", producaoTotal)
                .put("produtividadeTonHa", producaoTotal.divide(areaTotal, 12, RoundingMode.HALF_UP))
                .put("fonteQuantidade", "DocumentoAgricola.Entrada.quantidade");
        adaptacao.set("entrada", json.valueToTree(entrada));
        adaptacao.set("origensAplicacoes", origens);
        adaptacao.set("aplicacoesNormalizadas", origens.deepCopy());
        adaptacao.putObject("catalogoFertilizantes").put("versao", revisao.contexto().path("catalogos").path("fertilizantes").path("versao").asText())
                .put("fonte", revisao.contexto().path("catalogos").path("fertilizantes").path("fonte").asText());
        return new Plano(adaptacao, entrada, areaTotal, producaoTotal, List.copyOf(subexecucoes));
    }

    private boolean possuiFonteCo2(List<DocumentoAgricola.Entrada> entradas, CatalogoComposicaoFertilizantes catalogo) {
        return entradas.stream().anyMatch(e -> e.declaracao() == DocumentoAgricola.Declaracao.INFORMADO
                && exigeMapeamentoCo2(e, catalogo));
    }

    private boolean exigeMapeamentoCo2(DocumentoAgricola.Entrada entrada, CatalogoComposicaoFertilizantes catalogo) {
        if (entrada.tipo() == DocumentoAgricola.TipoEntrada.OPERACAO) return false;
        if (entrada.co2Fossil() != null || entrada.tipo() == DocumentoAgricola.TipoEntrada.CORRETIVO) return true;
        if (entrada.tipo() != DocumentoAgricola.TipoEntrada.FERTILIZANTE_MINERAL) return false;
        var composicao = catalogo.buscar(entrada.produto());
        // Um produto desconhecido não comprova ausência de carbono fóssil.
        return composicao.isEmpty() || composicao.flatMap(c -> tipoProduto(c.nome())).isPresent();
    }

    private Totais processarEntradas(UUID etapaId, UUID talhaoId, List<DocumentoAgricola.Entrada> entradas,
                                     BigDecimal areaHa, CatalogoComposicaoFertilizantes catalogo,
                                     NormalizadorNutrientesFertilizante normalizador, Totais totais,
                                     ArrayNode origens) {
        for (DocumentoAgricola.Entrada entrada : entradas) {
            if (entrada.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
            if (entrada.tipo() == DocumentoAgricola.TipoEntrada.OPERACAO) continue;
            if (entrada.tipo() == DocumentoAgricola.TipoEntrada.CORRETIVO && entrada.co2Fossil() == null)
                throw AdaptadorCarbonoComum.bloquear("Classifique a fonte de CO2 fóssil de cada corretivo informado.");
            Classificacao classificacao = classificar(entrada, catalogo);
            if (classificacao == null) continue;
            BigDecimal quantidadeKg = quantidadeKg(entrada, areaHa);
            BigDecimal doseKgHa = quantidadeKg.divide(areaHa, 12, RoundingMode.HALF_UP);
            NutrientesFertilizanteResultado normalizado = null;
            if (Set.of("UREIA", "UAN", "UAS").contains(classificacao.tipo())) {
                BigDecimal n = null, p = null, k = null;
                DocumentoAgricola.ComposicaoManual manual = entrada.mineral() == null ? null : entrada.mineral().composicaoManual();
                if (classificacao.composicao() == null) {
                    if (manual == null || manual.percentualN() == null || manual.percentualN().isBlank()
                            || manual.percentualP2o5() == null || manual.percentualP2o5().isBlank()
                            || manual.percentualK2o() == null || manual.percentualK2o().isBlank()
                            || manual.fonte() == null || manual.fonte().isBlank()) {
                        throw AdaptadorCarbonoComum.bloquear("Produto de fertilizante classificado manualmente como "
                                + classificacao.tipo() + " exige composição original manual de N, P2O5, K2O e sua fonte.");
                    }
                }
                if (manual != null) {
                    n = fracaoPercentual(manual.percentualN()); p = fracaoPercentual(manual.percentualP2o5()); k = fracaoPercentual(manual.percentualK2o());
                }
                String produtoNormalizador = classificacao.composicao() == null ? entrada.produto() : classificacao.produtoCanonico();
                normalizado = normalizador.normalizar(new AplicacaoFertilizante(produtoNormalizador, doseKgHa, n, p, k));
            }
            ObjectNode origem = json.createObjectNode().put("entradaId", entrada.id().toString())
                    .put("etapaId", etapaId.toString()).put("produto", entrada.produto())
                    .put("tipoEntrada", entrada.tipo().name()).put("classificacao", classificacao.tipo())
                    .put("origemClassificacao", classificacao.origem()).put("fonte", classificacao.fonte())
                    .put("fonteClassificacao", classificacao.fonte())
                    .put("quantidadeKg", quantidadeKg).put("quantidadeKgHa", doseKgHa)
                    .put("unidadeQuantidade", "kg").put("areaHa", areaHa)
                    .put("areaAtividadeHa", areaHa).put("doseKgHa", doseKgHa)
                    .put("mapeamento", VERSAO);
            origem.set("quantidadeOriginal", json.valueToTree(entrada.quantidade()));
            // Classificação e composição mantêm fontes próprias quando ambas existem.
            origem.put("fonteComposicao", classificacao.fonte());
            if (talhaoId != null) origem.put("talhaoId", talhaoId.toString());
            if (normalizado != null) {
                origem.put("fertilizantePadronizado", normalizado.fertilizantePadronizado())
                        .put("quantidadeNormalizadaKgHa", normalizado.quantidadeKgHa())
                        .put("nitrogenioKgHa", normalizado.nitrogenioKgHa())
                        .put("fonteComposicao", normalizado.fonte())
                        .put("origemComposicao", normalizado.origem().name());
                if (classificacao.composicao() == null && entrada.mineral() != null
                        && entrada.mineral().composicaoManual() != null) {
                    origem.put("fonteComposicao", entrada.mineral().composicaoManual().fonte());
                }
            }
            origens.add(origem);
            totais = totais.adicionar(classificacao.tipo(), quantidadeKg);
        }
        return totais;
    }

    private Classificacao classificar(DocumentoAgricola.Entrada entrada, CatalogoComposicaoFertilizantes catalogo) {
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

    private BigDecimal quantidadeKg(DocumentoAgricola.Entrada entrada, BigDecimal areaHa) {
        BigDecimal valor = AdaptadorCarbonoComum.decimal(entrada.quantidade().valor(), "Quantidade de CO2 fóssil");
        String unidade = entrada.quantidade().unidade();
        BigDecimal densidade = null;
        if (Set.of("L/ha", "L", "m3/ha", "m3").contains(unidade)) {
            if (entrada.mineral() == null || entrada.mineral().densidadeKgM3() == null || entrada.mineral().densidadeKgM3().isBlank())
                throw AdaptadorCarbonoComum.bloquear("Informe densidade para converter a aplicação de CO2 fóssil.");
            densidade = AdaptadorCarbonoComum.decimal(entrada.mineral().densidadeKgM3(), "Densidade");
            if (densidade.signum() <= 0) throw AdaptadorCarbonoComum.bloquear("A densidade precisa ser positiva.");
        }
        return switch (unidade) {
            case "kg/ha" -> valor.multiply(areaHa);
            case "t/ha" -> valor.multiply(MIL).multiply(areaHa);
            case "kg" -> valor;
            case "t" -> valor.multiply(MIL);
            case "L/ha" -> valor.multiply(densidade).divide(MIL, 12, RoundingMode.HALF_UP).multiply(areaHa);
            case "L" -> valor.multiply(densidade).divide(MIL, 12, RoundingMode.HALF_UP);
            case "m3/ha" -> valor.multiply(densidade).multiply(areaHa);
            case "m3" -> valor.multiply(densidade);
            default -> throw AdaptadorCarbonoComum.bloquear("Unidade de aplicação não é compatível com CO2 fóssil.");
        };
    }

    private CatalogoComposicaoFertilizantes catalogoDaRevisao(InventariosService.Revisao revisao) {
        List<ComposicaoFertilizante> dados = json.convertValue(revisao.contexto().path("catalogos").path("fertilizantes").path("dados"),
                new TypeReference<List<ComposicaoFertilizante>>() { });
        if (dados.isEmpty()) throw AdaptadorCarbonoComum.bloquear("A Revisão não tem referências de fertilizantes salvas. Confira os catálogos na atualização do contexto da Revisão.");
        return new CatalogoComposicaoFertilizantes(dados);
    }

    private BigDecimal fracaoPercentual(String raw) {
        if (raw == null || raw.isBlank()) return null;
        return AdaptadorCarbonoComum.decimal(raw, "Composição manual").divide(new BigDecimal("100"), 12, RoundingMode.HALF_UP);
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
