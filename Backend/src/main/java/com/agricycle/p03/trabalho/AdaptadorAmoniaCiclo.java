package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.RotulosCampos;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.emissoes.amonia.*;
import com.agricycle.p03.fertilizantes.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** Adapta dados agrícolas sem executar fórmulas durante o autosave. */
@Component
class AdaptadorAmoniaCiclo {
    static final String VERSAO = "documento-amonia-v2";
    private final ObjectMapper json;
    AdaptadorAmoniaCiclo(ObjectMapper json) { this.json = json; }

    record RecortePreparado(UUID etapaId, UUID talhaoId, Adaptacao adaptacao) { }
    record Plano(Adaptacao consolidado, List<RecortePreparado> recortes) { }
    private record AplicacoesEtapa(DocumentoAgricola.Etapa etapa, List<DocumentoAgricola.Entrada> entradas) { }

    Plano planejar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        if (documento.etapas().stream().noneMatch(e -> e.fonte().modo() == DocumentoAgricola.ModoFonte.DISTRIBUIDA || e.solo() != null)) {
            var adaptacao = preparar(documento, revisao);
            return new Plano(adaptacao, List.of(new RecortePreparado(null, null, adaptacao)));
        }
        var pendencias = documento.pendencias(revisao);
        if (!pendencias.isEmpty()) throw invalido(pendencias.get(0).mensagem());
        BigDecimal area = decimal(documento.area().valor(), "Área");
        if (area.compareTo(new BigDecimal(revisao.contexto().path("fazenda").path("areaProdutiva").asText())) > 0)
            throw invalido("A área do Ciclo é maior que a área produtiva registrada na Revisão. Confira as áreas antes de continuar.");
        BigDecimal producao = toneladas(documento.producaoTotal());
        List<RecortePreparado> recortes = new ArrayList<>();
        for (var etapa : documento.etapas()) {
            if (etapa.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
            for (var recorte : RecortesCiclo.daEtapa(documento, etapa, revisao)) {
                if (recorte.declaracao() != DocumentoAgricola.Declaracao.INFORMADO || !temAplicacao(recorte.entradas())) continue;
                recortes.add(new RecortePreparado(etapa.id(), recorte.talhaoId(), prepararAplicacoes(List.of(new AplicacoesEtapa(etapa, recorte.entradas())),
                        recorte.areaHa(), recorte.producaoTon(), revisao, recorte.soloTalhao())));
            }
        }
        if (recortes.isEmpty()) throw invalido("Informe ao menos uma aplicação calculável para Amônia.");
        var primeira = recortes.get(0).adaptacao();
        if (recortes.size() == 1 && recortes.get(0).talhaoId() == null) return new Plano(primeira, List.copyOf(recortes));
        var resumo = new Adaptacao(new EntradaAmoniaRequest(null, List.of(), List.of(), List.of()), area, producao,
                producao.divide(area, 18, RoundingMode.HALF_UP), recortes.stream().flatMap(r -> r.adaptacao().aplicacoes().stream()).toList(), VERSAO,
                primeira.catalogoFertilizantesVersao(), "POR_RECORTE", primeira.catalogo());
        return new Plano(resumo, List.copyOf(recortes));
    }

    private boolean temAplicacao(List<DocumentoAgricola.Entrada> entradas) {
        return entradas.stream().anyMatch(e -> e.declaracao() == DocumentoAgricola.Declaracao.INFORMADO && Set.of(DocumentoAgricola.TipoEntrada.FERTILIZANTE_MINERAL,
                DocumentoAgricola.TipoEntrada.FERTILIZANTE_ORGANICO, DocumentoAgricola.TipoEntrada.VINHACA).contains(e.tipo()));
    }
    private BigDecimal toneladas(DocumentoAgricola.Medida medida) {
        var valor = new BigDecimal(medida.valor());
        return "kg".equals(medida.unidade()) ? valor.movePointLeft(3) : valor;
    }

    Adaptacao preparar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        var pendencias = documento.pendencias(revisao);
        if (!pendencias.isEmpty()) throw invalido(pendencias.get(0).mensagem());
        if (documento.etapas().stream().anyMatch(e -> e.fonte().modo() == DocumentoAgricola.ModoFonte.DISTRIBUIDA))
            throw invalido("Nesta Revisão, as etapas precisam informar os dados para o Ciclo inteiro. Confira a forma de preenchimento de cada etapa.");
        BigDecimal area = decimal(documento.area().valor(), "Área");
        if (area.compareTo(new BigDecimal(revisao.contexto().path("fazenda").path("areaProdutiva").asText())) > 0)
            throw invalido("A área do Ciclo é maior que a área produtiva registrada na Revisão. Confira as áreas antes de continuar.");
        BigDecimal producao = toneladas(documento.producaoTotal());
        return prepararAplicacoes(documento.etapas().stream().map(e -> new AplicacoesEtapa(e, e.entradas())).toList(), area, producao, revisao, null);
    }

    private Adaptacao prepararAplicacoes(List<AplicacoesEtapa> blocos, BigDecimal area, BigDecimal producao, InventariosService.Revisao revisao, JsonNode soloTalhao) {
        var catalogo = new CatalogoComposicaoFertilizantes(json.convertValue(revisao.contexto().path("catalogos").path("fertilizantes").path("dados"), new TypeReference<List<ComposicaoFertilizante>>() { }));
        List<FertilizanteMineralEntrada> minerais = new ArrayList<>();
        List<ManureEntrada> estercos = new ArrayList<>();
        List<VinhacaEntrada> vinhacas = new ArrayList<>();
        List<OrigemAplicacao> aplicacoes = new ArrayList<>();
        for (var bloco : blocos) for (var entrada : bloco.entradas()) {
            var etapa = bloco.etapa();
            if (etapa.declaracao() != DocumentoAgricola.Declaracao.INFORMADO || entrada.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
            if (entrada.tipo() == DocumentoAgricola.TipoEntrada.FERTILIZANTE_ORGANICO) {
                estercos.add(esterco(entrada));
                boolean liquido = entrada.esterco().tipo().equals("LIQUID_MANURE") || entrada.esterco().tipo().equals("LOW_EXCREMENT_LIQUID_MANURE");
                aplicacoes.add(origem(etapa, entrada, "ESTERCO", "Unidade original → massa kg/ha → TAN kg N/ha pelo motor; fator sazonal informado em %",
                        null, "TAN_AGRAMMON", "amonia/Manure.md; tabela TAN por grupo e tipo; amonia-br-v1", liquido ? "kg TAN-N/m3" : "kg TAN-N/t")); continue;
            }
            if (entrada.tipo() == DocumentoAgricola.TipoEntrada.VINHACA) {
                vinhacas.add(vinhaca(entrada));
                aplicacoes.add(origem(etapa, entrada, "VINHACA", "m3/ha direto; L/ha ÷ 1000; mm × 10. Teor de N e TAN normalizados pelo motor.",
                        null, entrada.vinhaca().origemTeorN(), "PADRAO_BR".equals(entrada.vinhaca().origemTeorN())
                        ? "amonia/vinhaca.md; default brasileiro 0.38 kg N/m3; amonia-br-v1" : entrada.vinhaca().fonte(), "kg N/m3")); continue;
            }
            if (entrada.tipo() != DocumentoAgricola.TipoEntrada.FERTILIZANTE_MINERAL) continue;
            var mineral = entrada.mineral();
            if (mineral == null || mineral.grupo() == null) throw invalido("Informe o grupo do fertilizante mineral.");
            GrupoFertilizante grupo;
            try { grupo = GrupoFertilizante.valueOf(mineral.grupo()); }
            catch (IllegalArgumentException e) { throw invalido("Selecione um dos grupos de fertilizante disponíveis no formulário."); }
            UnidadeAplicacao unidade = switch (entrada.quantidade().unidade()) {
                case "kg/ha" -> UnidadeAplicacao.KG_HA;
                case "L/ha" -> UnidadeAplicacao.L_HA;
                default -> throw invalido("Informe a quantidade do fertilizante mineral em kg/ha ou L/ha.");
            };
            BigDecimal densidade = opcional(mineral.densidadeKgM3(), "Densidade");
            if (unidade == UnidadeAplicacao.L_HA && (densidade == null || densidade.signum() <= 0)) throw invalido("Informe uma densidade maior que zero, em kg/m³, para converter o volume aplicado.");
            var conhecida = catalogo.buscar(entrada.produto());
            var manual = mineral.composicaoManual();
            if (conhecida.isEmpty() && (manual == null || manual.fonte().isBlank())) throw invalido("Este produto não está no catálogo. Informe sua composição manual e a fonte dos teores.");
            BigDecimal n = conhecida.isPresent() ? null : percentual(manual.percentualN(), "N");
            BigDecimal p = conhecida.isPresent() ? null : percentual(manual.percentualP2o5(), "P2O5");
            BigDecimal k = conhecida.isPresent() ? null : percentual(manual.percentualK2o(), "K2O");
            minerais.add(new FertilizanteMineralEntrada(entrada.produto(), grupo, decimal(entrada.quantidade().valor(), "Quantidade"), unidade, densidade, n, p, k));
            aplicacoes.add(origem(etapa, entrada, "MINERAL", unidade == UnidadeAplicacao.KG_HA ? "kg/ha direto" : "L/ha × densidade kg/m3 / 1000 = kg/ha",
                    conhecida.isPresent() ? "CATALOGO_CONGELADO" : "MANUAL", null, conhecida.isPresent() ? conhecida.get().fonte() : manual.fonte(), "kg N/kg produto"));
        }
        if (aplicacoes.isEmpty()) throw invalido("Preencha uma aplicação de fertilizante mineral, esterco ou vinhaça para calcular Amônia.");
        ContextoAmonia contexto = null;
        String phOrigem = "NAO_UTILIZADO";
        if (!minerais.isEmpty()) {
            String clima = revisao.contexto().path("condicaoClimatica").asText("");
            if (clima.isBlank()) throw invalido("Confirme a condição climática na preparação do Inventário.");
            var soloBloco = blocos.get(0).etapa().solo();
            boolean explicito = soloBloco != null;
            boolean territorial = !explicito && soloTalhao != null && soloTalhao.hasNonNull("ph");
            JsonNode ajuste = explicito ? json.valueToTree(soloBloco) : territorial ? soloTalhao : revisao.contexto().path("solo");
            boolean manual = ajuste.hasNonNull("ph");
            String valorPh = manual ? ajuste.path("ph").asText("") : revisao.contexto().path("fatoresRegionais").path("soilPh").asText("");
            if (valorPh.isBlank()) throw invalido("Informe o pH do solo e sua fonte na preparação da Revisão.");
            BigDecimal ph = manual ? decimal(valorPh, "pH") : new BigDecimal(valorPh);
            if (ph.compareTo(new BigDecimal("14")) > 0) throw invalido("pH deve estar entre 0 e 14.");
            contexto = new ContextoAmonia(CondicaoClimatica.valueOf(clima), ph);
            phOrigem = manual ? (explicito ? "AJUSTE_BLOCO: " : territorial ? "AJUSTE_TALHAO: " : "AJUSTE_REVISAO: ") + ajuste.path("fonte").asText() : "REGIONAL: " + revisao.contexto().path("origemFatores").asText();
        }
        var entrada = new EntradaAmoniaRequest(contexto, minerais, estercos, vinhacas);
        return new Adaptacao(entrada, area, producao, producao == null ? null : producao.divide(area, 18, RoundingMode.HALF_UP), aplicacoes, VERSAO,
                revisao.contexto().path("catalogos").path("fertilizantes").path("versao").asText(), phOrigem, catalogo);
    }

    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    record OrigemAplicacao(UUID entradaId, UUID etapaId, String tipo, DocumentoAgricola.Medida quantidadeOriginal,
                           String conversao, String origemComposicao, String origemTeorN, String fonte, String unidadeTeorN) { }

    private OrigemAplicacao origem(DocumentoAgricola.Etapa etapa, DocumentoAgricola.Entrada entrada, String tipo,
                                   String conversao, String composicao, String teorN, String fonte, String unidadeN) {
        return new OrigemAplicacao(entrada.id(), etapa.id(), tipo, entrada.quantidade(), conversao, composicao, teorN, fonte, unidadeN);
    }
    private ManureEntrada esterco(DocumentoAgricola.Entrada entrada) {
        var esterco = entrada.esterco();
        if (esterco == null || esterco.grupoAnimal() == null || esterco.tipo() == null) throw invalido("Informe o grupo animal e o tipo de esterco.");
        GrupoAnimal grupo; TipoManure tipo;
        try { grupo = GrupoAnimal.valueOf(esterco.grupoAnimal()); tipo = TipoManure.valueOf(esterco.tipo()); }
        catch (IllegalArgumentException e) { throw invalido("Grupo ou tipo de esterco não reconhecido."); }
        UnidadeAplicacao unidade = switch (entrada.quantidade().unidade()) {
            case "kg/ha" -> UnidadeAplicacao.KG_HA; case "t/ha" -> UnidadeAplicacao.TON_HA;
            case "L/ha" -> UnidadeAplicacao.L_HA; case "m3/ha" -> UnidadeAplicacao.M3_HA;
            default -> throw invalido("Esterco admite kg/ha, t/ha, L/ha ou m3/ha.");
        };
        BigDecimal densidade = opcional(esterco.densidadeKgM3(), "Densidade");
        if ((tipo == TipoManure.LIQUID_MANURE || tipo == TipoManure.LOW_EXCREMENT_LIQUID_MANURE || unidade == UnidadeAplicacao.L_HA || unidade == UnidadeAplicacao.M3_HA)
                && (densidade == null || densidade.signum() <= 0)) throw invalido("Informe a densidade positiva do esterco em kg/m3.");
        return new ManureEntrada(grupo, tipo, decimal(entrada.quantidade().valor(), "Quantidade"), unidade, densidade, percentual(esterco.fatorSazonalPercentual(), "Fator sazonal"));
    }
    private VinhacaEntrada vinhaca(DocumentoAgricola.Entrada entrada) {
        var vinhaca = entrada.vinhaca();
        if (vinhaca == null || !Set.of("PADRAO_BR", "MANUAL").contains(vinhaca.origemTeorN() == null ? "" : vinhaca.origemTeorN()))
            throw invalido("Escolha o teor de N informado ou o padrão brasileiro da vinhaça.");
        boolean manual = "MANUAL".equals(vinhaca.origemTeorN());
        if (manual && (vinhaca.fonte() == null || vinhaca.fonte().isBlank())) throw invalido("Informe a fonte do teor de N da vinhaça.");
        if (!manual && vinhaca.nitrogenioTotalKgNM3() != null && !vinhaca.nitrogenioTotalKgNM3().isBlank()) throw invalido("Concilie o teor de N preenchido com a origem selecionada.");
        UnidadeAplicacao unidade = switch (entrada.quantidade().unidade()) {
            case "m3/ha" -> UnidadeAplicacao.M3_HA; case "L/ha" -> UnidadeAplicacao.L_HA; case "mm" -> UnidadeAplicacao.MM_LAMINA;
            default -> throw invalido("Vinhaça admite m3/ha, L/ha ou mm de lâmina.");
        };
        return new VinhacaEntrada(decimal(entrada.quantidade().valor(), "Volume"), unidade, manual ? decimal(vinhaca.nitrogenioTotalKgNM3(), "Teor de N") : null);
    }

    static BigDecimal decimal(String valor, String campo) {
        try {
            if (valor == null || !valor.matches("\\d+(\\.\\d+)?")) throw new NumberFormatException();
            BigDecimal numero = new BigDecimal(valor);
            if (numero.scale() > 6 || numero.precision() - numero.scale() > 18) throw new NumberFormatException();
            return numero;
        } catch (NumberFormatException e) { throw invalido(RotulosCampos.nome(campo) + ": informe um decimal não negativo com até seis casas."); }
    }
    static BigDecimal opcional(String valor, String campo) { return valor == null || valor.isBlank() ? null : decimal(valor, campo); }
    private static BigDecimal percentual(String valor, String campo) {
        BigDecimal numero = decimal(valor, campo);
        if (numero.compareTo(new BigDecimal("100")) > 0) throw invalido(RotulosCampos.nome(campo) + " deve estar entre 0 e 100%.");
        return numero;
    }
    static ApiException invalido(String mensagem) { return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, mensagem); }
    record Adaptacao(EntradaAmoniaRequest entrada, BigDecimal areaHa, BigDecimal producaoTon, BigDecimal produtividadeTonHa,
                     List<OrigemAplicacao> aplicacoes, String versaoAdaptador, String catalogoFertilizantesVersao,
                     String phOrigem, @com.fasterxml.jackson.annotation.JsonIgnore CatalogoComposicaoFertilizantes catalogo) {
    }
}
