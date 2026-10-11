package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.RotulosCampos;

import com.agricycle.p03.emissoes.metaispesados.EntradaMetaisPesadosRequest;
import com.agricycle.p03.fertilizantes.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.agricycle.p03.emissoes.metaispesados.MetaisPesadosValores;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import static com.agricycle.p03.trabalho.AdaptadorCarbonoComum.bloquear;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;

/** Teores rastreáveis completam as aplicações originais; nunca há catálogo inferido pelo nome. */
@Component
class AdaptadorMetaisCiclo {
    static final String VERSAO = "ciclo-metais-v1";
    private static final Set<TipoEntrada> TIPOS = Set.of(TipoEntrada.FERTILIZANTE_MINERAL, TipoEntrada.FERTILIZANTE_ORGANICO, TipoEntrada.CORRETIVO);
    private final ObjectMapper json;
    private final AdaptadorErosaoCiclo erosao;
    AdaptadorMetaisCiclo(ObjectMapper json, AdaptadorErosaoCiclo erosao) { this.json = json; this.erosao = erosao; }
    record Recorte(UUID talhaoId, BigDecimal areaHa, BigDecimal producaoTon, EntradaMetaisPesadosRequest entrada, ObjectNode adaptacao) { }
    record Plano(BigDecimal areaHa, BigDecimal producaoTon, List<Recorte> recortes, ObjectNode adaptacao) { }

    Plano planejar(DocumentoAgricola documento, InventariosService.Revisao revisao, AdaptadorErosaoCiclo.Plano contextoErosao) {
        if (contextoErosao == null) throw bloquear("Complete os dados de erosão antes de calcular metais pesados.");
        MetaisAgricolas dados = documento.metais();
        if (dados == null) throw bloquear("Informe os teores da colheita e a referência anual das aplicações e produção.");
        if (!Boolean.TRUE.equals(dados.baseAnualConfirmada()) || dados.anoReferencia() == null
                || !dados.anoReferencia().matches("[1-9][0-9]{3}") || !documento.dataInicial().startsWith(dados.anoReferencia())
                || !documento.dataFinal().startsWith(dados.anoReferencia()))
            throw bloquear("Confirme que aplicações e colheita representam os totais do ano de referência do Ciclo; não há rateio por dias.");
        fonte(dados.fontePeriodo(), "referência anual de aplicações e colheita");
        MetaisPesadosValores crop = teores(dados.teoresColheita(), "colheita");
        ArrayNode ambientais = json.createArrayNode();
        BigDecimal fracaoSeca = materiaSecaColheita(documento, revisao, ambientais);
        List<Recorte> recortes = new ArrayList<>();
        ArrayNode origens = json.createArrayNode();
        for (var recorteErosao : contextoErosao.recortes()) {
            UUID id = recorteErosao.talhaoId();
            BigDecimal area = recorteErosao.areaHa();
            BigDecimal producao = producao(documento, id);
            ArrayNode aplicacoes = json.createArrayNode();
            var entradas = entradas(documento, revisao, id, aplicacoes);
            BigDecimal rendimento = producao.multiply(new BigDecimal("1000")).multiply(fracaoSeca).divide(area, 36, RoundingMode.HALF_UP);
            var entradaErosao = recorteErosao.entrada();
            ArrayNode origensErosao = ((ArrayNode) recorteErosao.adaptacao().path("origensAmbientais")).deepCopy();
            var acumulacao = erosao.padrao(recorteErosao.dados().fatorAcumulacaoMetais(), "fatorAcumulacaoMetais", "1.86", "fracao", "D245", recorteErosao.dados(), origensErosao);
            var fracaoAteAgua = erosao.padrao(recorteErosao.dados().fatorErosaoMetais(), "fatorErosaoMetais", "0.2", "fracao", "D246", recorteErosao.dados(), origensErosao);
            if (fracaoAteAgua.compareTo(BigDecimal.ONE) > 0) throw bloquear("A fração de erosão até a água deve estar entre zero e um.");
            var entrada = new EntradaMetaisPesadosRequest(entradaErosao.soloErodidoMedidoKgHaAno(), entradaErosao.kErodibilidade(), entradaErosao.lsDeclividade(),
                    entradaErosao.c1FatorCultura(), entradaErosao.c2FatorPreparoSolo(), entradaErosao.fatorPraticaConservacionista(), entradaErosao.rErosividade(), acumulacao, fracaoAteAgua,
                    dividir(entradas.mineral(), area), dividir(entradas.organica(), area), rendimento, crop, dados.teoresColheita().fonte(), null);
            ObjectNode adaptacao = json.createObjectNode().put("versaoAdaptador", VERSAO).put("areaHa", area).put("producaoTon", producao)
                    .put("anoReferencia", dados.anoReferencia()).put("fontePeriodo", dados.fontePeriodo()).put("baseTemporal", "ANUAL")
                    .put("fonteTeorSolo", "BR - Calc!E1261:E1266; média fixa SP 35% / MG 65%, sem regionalização")
                    .put("fonteTeorColheita", dados.teoresColheita().fonte());
            adaptacao.set("teoresColheita", json.valueToTree(dados.teoresColheita()));
            adaptacao.set("entrada", json.valueToTree(entrada)); adaptacao.set("origensAplicacoes", aplicacoes);
            origensErosao.addAll(ambientais); adaptacao.set("origensAmbientais", origensErosao);
            origens.addAll(aplicacoes);
            recortes.add(new Recorte(id, area, producao, entrada, adaptacao));
        }
        ObjectNode adaptacao = json.createObjectNode().put("versaoAdaptador", VERSAO).put("areaHa", contextoErosao.areaHa())
                .put("producaoTon", contextoErosao.producaoTon()).put("anoReferencia", dados.anoReferencia()).put("fontePeriodo", dados.fontePeriodo())
                .put("fonteTeorColheita", dados.teoresColheita().fonte()).put("baseTemporal", "ANUAL")
                .put("fonteTeorSolo", "BR - Calc!E1261:E1266; média fixa SP 35% / MG 65%, sem regionalização");
        adaptacao.set("teoresColheita", json.valueToTree(dados.teoresColheita())); adaptacao.set("origensAplicacoes", origens);
        ArrayNode ambientaisTodos = adaptacao.putArray("origensAmbientais");
        for (var recorte : recortes) for (var origem : recorte.adaptacao().path("origensAmbientais")) {
            ObjectNode copia = origem.deepCopy();
            if (recorte.talhaoId() != null) copia.put("talhaoId", recorte.talhaoId().toString());
            ambientaisTodos.add(copia);
        }
        adaptacao.set("contextoErosao", contextoErosao.adaptacao());
        adaptacao.set("recortes", json.valueToTree(recortes));
        return new Plano(contextoErosao.areaHa(), contextoErosao.producaoTon(), List.copyOf(recortes), adaptacao);
    }

    private record Entradas(MetaisPesadosValores mineral, MetaisPesadosValores organica) { }
    private Entradas entradas(DocumentoAgricola documento, InventariosService.Revisao revisao, UUID talhaoId, ArrayNode origens) {
        MetaisPesadosValores mineral = zero(), organica = zero();
        boolean cobertura = false;
        for (var etapa : documento.etapas()) {
            boolean relevante = Set.of(TipoEtapa.CORRECAO_SOLO, TipoEtapa.FERTILIZACAO_BASE, TipoEtapa.FERTILIZACAO_COBERTURA).contains(etapa.tipo())
                    || etapa.entradas().stream().anyMatch(e -> TIPOS.contains(e.tipo()))
                    || etapa.recortes() != null && etapa.recortes().stream().flatMap(r -> r.entradas().stream()).anyMatch(e -> TIPOS.contains(e.tipo()));
            if (!relevante) continue;
            cobertura = true;
            if (etapa.declaracao() == Declaracao.NAO_OCORREU) continue;
            if (talhaoId != null && etapa.fonte().modo() == ModoFonte.CONSOLIDADA)
                throw bloquear("Como a erosão foi informada por Talhão, preencha também as aplicações de cada Talhão. As quantidades do Ciclo inteiro não serão repartidas automaticamente.");
            for (var recorte : RecortesCiclo.daEtapa(documento, etapa, revisao)) {
                if (talhaoId != null && !talhaoId.equals(recorte.talhaoId())) continue;
                if (recorte.declaracao() == Declaracao.NAO_OCORREU) continue;
                if (recorte.declaracao() != Declaracao.INFORMADO) throw bloquear("Informe as aplicações de cada Talhão ou declare onde não houve aplicação antes de calcular metais.");
                for (var item : recorte.entradas()) {
                    if (!TIPOS.contains(item.tipo()) || item.declaracao() == Declaracao.NAO_OCORREU) continue;
                    if (item.metais() == null) throw bloquear("Informe os seis teores e a fonte de metais de " + item.produto() + ".");
                    MetaisPesadosValores teores = teores(item.metais().teores(), item.produto());
                    ObjectNode origem = json.createObjectNode();
                    BigDecimal quantidade = quantidadeNaBase(item, recorte.areaHa(), revisao, origem);
                    MetaisPesadosValores massa = multiplicar(teores, quantidade);
                    if (item.tipo() == TipoEntrada.FERTILIZANTE_ORGANICO) organica = somar(organica, massa); else mineral = somar(mineral, massa);
                    origem.put("entradaId", item.id().toString()).put("etapaId", etapa.id().toString())
                            .put("tipoEntrada", item.tipo().name()).put("produto", item.produto()).put("areaAtividadeHa", recorte.areaHa())
                            .put("quantidadeNaBaseTeor", quantidade).put("unidadeTeor", item.metais().teores().unidade())
                            .put("fonteComposicao", item.metais().teores().fonte()).put("baseTemporal", "ANUAL");
                    if (recorte.talhaoId() != null) origem.put("talhaoId", recorte.talhaoId().toString());
                    origem.set("quantidadeOriginal", json.valueToTree(item.quantidade())); origem.set("composicaoMetais", json.valueToTree(item.metais()));
                    origem.set("massaMetaisMgAno", json.valueToTree(massa));
                    origens.add(origem);
                }
            }
        }
        if (!cobertura) throw bloquear("Declare as aplicações de fertilizantes e corretivos, ou sua não ocorrência, nas etapas agrícolas.");
        return new Entradas(mineral, organica);
    }

    private BigDecimal quantidadeNaBase(Entrada item, BigDecimal area, InventariosService.Revisao revisao, ObjectNode origem) {
        BigDecimal quantidade = AdaptadorErosaoCiclo.decimal(item.quantidade(), "Quantidade aplicada");
        String unidade = item.quantidade().unidade();
        if (unidade.endsWith("/ha")) quantidade = quantidade.multiply(area);
        boolean volume = Set.of("L", "L/ha", "m3", "m3/ha").contains(unidade);
        if (Set.of("t", "t/ha", "m3", "m3/ha").contains(unidade)) quantidade = quantidade.multiply(new BigDecimal("1000"));
        if (!volume && !Set.of("kg", "kg/ha", "t", "t/ha").contains(unidade)) throw bloquear("Confira a unidade da aplicação e a unidade dos teores de metais. Selecione uma combinação de massa ou volume disponível no formulário.");
        String base = item.metais().teores().unidade();
        if ("mg/L".equals(base) != volume) {
            BigDecimal densidade = densidade(item).movePointLeft(3); // kg/L
            quantidade = volume ? quantidade.multiply(densidade) : quantidade.divide(densidade, 36, RoundingMode.HALF_UP);
        }
        if ("mg/kg MS".equals(base)) {
            fonte(item.metais().fonteMateriaSeca(), "matéria seca de " + item.produto());
            quantidade = quantidade.multiply(fracao(item.metais().fracaoMateriaSeca(), "Matéria seca da aplicação"));
        }
        if (Set.of("mg/kg N", "mg/kg P2O5", "mg/kg K2O").contains(base))
            quantidade = quantidadeNutriente(item, quantidade, area, revisao, origem);
        return quantidade;
    }

    private BigDecimal quantidadeNutriente(Entrada item, BigDecimal massaKg, BigDecimal area,
                                           InventariosService.Revisao revisao, ObjectNode origem) {
        if (item.tipo() != TipoEntrada.FERTILIZANTE_MINERAL || item.mineral() == null)
            throw bloquear("Teor por nutriente exige a composição NPK original de um fertilizante mineral.");
        var catalogo = catalogo(revisao);
        var manual = item.mineral().composicaoManual();
        boolean catalogado = catalogo.buscar(item.produto()).isPresent();
        BigDecimal n = null, p = null, k = null;
        if (!catalogado) {
            if (manual == null) throw bloquear("Informe a composição NPK original e sua fonte para converter o teor por nutriente.");
            fonte(manual.fonte(), "composição NPK original");
            n = AdaptadorAmoniaCiclo.decimal(manual.percentualN(), "N original").movePointLeft(2);
            p = AdaptadorAmoniaCiclo.decimal(manual.percentualP2o5(), "P2O5 original").movePointLeft(2);
            k = AdaptadorAmoniaCiclo.decimal(manual.percentualK2o(), "K2O original").movePointLeft(2);
        }
        var nutrientes = new NormalizadorNutrientesFertilizante(catalogo).normalizar(new AplicacaoFertilizante(
                item.produto(), massaKg.divide(area, 36, RoundingMode.HALF_UP), n, p, k));
        origem.set("nutrientesOriginais", json.valueToTree(nutrientes));
        origem.put("fonteComposicaoNpk", catalogado ? nutrientes.fonte() : manual.fonte());
        return switch (item.metais().teores().unidade()) {
            case "mg/kg N" -> nutrientes.nitrogenioKgHa().multiply(area);
            case "mg/kg P2O5" -> nutrientes.p2o5KgHa().multiply(area);
            case "mg/kg K2O" -> nutrientes.k2oKgHa().multiply(area);
            default -> throw bloquear("Escolha uma das bases de nutriente disponíveis: nitrogênio, P₂O₅ ou K₂O.");
        };
    }

    CatalogoComposicaoFertilizantes catalogo(InventariosService.Revisao revisao) {
        List<ComposicaoFertilizante> congelado = json.convertValue(revisao.contexto().path("catalogos").path("fertilizantes").path("dados"),
                new TypeReference<List<ComposicaoFertilizante>>() { });
        return new CatalogoComposicaoFertilizantes(congelado);
    }
    private BigDecimal densidade(Entrada item) {
        String existente = item.mineral() != null ? item.mineral().densidadeKgM3() : item.esterco() != null ? item.esterco().densidadeKgM3() : null;
        if (existente != null && !existente.isBlank()) {
            if (item.metais().densidadeKgM3() != null && !item.metais().densidadeKgM3().valor().isBlank())
                throw bloquear("A densidade da aplicação já existe; retire a fonte editável duplicada nos teores de metais.");
            BigDecimal valor = AdaptadorAmoniaCiclo.decimal(existente, "Densidade da aplicação");
            if (valor.signum() <= 0) throw bloquear("A densidade deve ser positiva.");
            return valor;
        }
        fonte(item.metais().fonteDensidade(), "densidade de " + item.produto());
        BigDecimal valor = AdaptadorErosaoCiclo.decimal(item.metais().densidadeKgM3(), "Densidade");
        if (valor.signum() <= 0) throw bloquear("A densidade deve ser positiva.");
        return valor;
    }
    private BigDecimal materiaSecaColheita(DocumentoAgricola documento, InventariosService.Revisao revisao, ArrayNode origens) {
        var ambiente = documento.contextoAmbiental();
        if (ambiente == null || !"MASSA_FRESCA".equals(ambiente.baseProducao())) throw bloquear("Confirme a massa fresca da produção para obter sua matéria seca.");
        fonte(AdaptadorCarbonoComum.origemContexto(ambiente, "baseProducao", ""), "massa fresca colhida");
        BigDecimal fracao;
        String origem;
        if (ambiente.fracaoMateriaSecaManual() != null && !ambiente.fracaoMateriaSecaManual().valor().isBlank()
                && AdaptadorErosaoCiclo.decimal(ambiente.fracaoMateriaSecaManual(), "Matéria seca").signum() > 0) {
            fracao = fracao(ambiente.fracaoMateriaSecaManual(), "Matéria seca colhida");
            origem = AdaptadorCarbonoComum.origemContexto(ambiente, "fracaoMateriaSecaManual", "");
            fonte(origem, "matéria seca colhida");
        } else {
            var perfil = AdaptadorCarbonoComum.perfilCongelado(documento.culturaCodigo(), revisao);
            if (perfil == null) throw bloquear("Esta cultura não possui referência de matéria seca disponível. Informe a fração manual e sua fonte.");
            fracao = perfil.getFracaoMateriaSeca(); origem = "FCR:" + perfil.name() + "; catálogo congelado " + revisao.contexto().path("catalogos").path("culturas").path("versao").asText();
        }
        origens.addObject().put("tipo", "AMBIENTAL").put("campo", "fracaoMateriaSecaColheita").put("valor", fracao).put("unidade", "fracao").put("fonte", origem);
        return fracao;
    }
    private BigDecimal producao(DocumentoAgricola documento, UUID id) {
        if (id == null) return AdaptadorCarbonoComum.positivoToneladas(documento.producaoTotal());
        if (documento.producaoTerritorial() == null || documento.producaoTerritorial().modo() != ModoFonte.DISTRIBUIDA)
            throw bloquear("Como a erosão foi informada por Talhão, informe também a produção de cada Talhão para calcular os metais retirados pela colheita. O total não será repartido automaticamente.");
        var parcela = documento.producaoTerritorial().parcelas().stream().filter(p -> id.equals(p.talhaoId())).findFirst()
                .orElseThrow(() -> bloquear("Informe a produção de cada Talhão para a retirada de metais."));
        return parcela.declaracao() == Declaracao.NAO_OCORREU ? BigDecimal.ZERO : AdaptadorCarbonoComum.positivoToneladas(parcela.quantidade());
    }
    BigDecimal fracao(Medida medida, String campo) {
        BigDecimal valor = AdaptadorErosaoCiclo.decimal(medida, campo);
        if ("%".equals(medida.unidade())) valor = valor.movePointLeft(2);
        if (valor.signum() <= 0 || valor.compareTo(BigDecimal.ONE) > 0) throw bloquear(RotulosCampos.nome(campo) + " deve ser maior que zero e até um (ou 100%).");
        return valor;
    }
    private static void fonte(String fonte, String campo) {
        if (fonte == null || fonte.isBlank()) throw bloquear("Informe uma fonte verificável para " + RotulosCampos.nome(campo) + ".");
    }
    private MetaisPesadosValores teores(MetaisAgricolas.Teores teores, String campo) {
        if (teores == null || teores.valores() == null) throw bloquear("Informe os seis teores de " + RotulosCampos.nome(campo) + "; ausência não equivale a zero.");
        fonte(teores.fonte(), "teores de " + campo);
        var v = teores.valores();
        return new MetaisPesadosValores(teor(v.cd(), campo, "Cd"), teor(v.cu(), campo, "Cu"), teor(v.pb(), campo, "Pb"),
                teor(v.cr(), campo, "Cr"), teor(v.hg(), campo, "Hg"), teor(v.as(), campo, "As"));
    }
    private BigDecimal teor(String valor, String campo, String metal) { return AdaptadorAmoniaCiclo.decimal(valor, "Teor de " + metal + " em " + campo); }
    static MetaisPesadosValores zero() { return new MetaisPesadosValores(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO); }
    static MetaisPesadosValores multiplicar(MetaisPesadosValores v, BigDecimal n) { return mapear(v, x -> x.multiply(n)); }
    static MetaisPesadosValores dividir(MetaisPesadosValores v, BigDecimal n) { return mapear(v, x -> x.divide(n, 36, RoundingMode.HALF_UP)); }
    static MetaisPesadosValores mapear(MetaisPesadosValores v, java.util.function.UnaryOperator<BigDecimal> op) {
        return new MetaisPesadosValores(op.apply(v.cd()), op.apply(v.cu()), op.apply(v.pb()), op.apply(v.cr()), op.apply(v.hg()), op.apply(v.as()));
    }
    static MetaisPesadosValores somar(MetaisPesadosValores a, MetaisPesadosValores b) {
        return new MetaisPesadosValores(a.cd().add(b.cd()), a.cu().add(b.cu()), a.pb().add(b.pb()), a.cr().add(b.cr()), a.hg().add(b.hg()), a.as().add(b.as()));
    }
}
