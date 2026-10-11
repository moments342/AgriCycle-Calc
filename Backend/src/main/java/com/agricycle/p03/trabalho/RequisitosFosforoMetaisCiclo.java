package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.comum.MensagemCalculo;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;
import static com.agricycle.p03.trabalho.RequisitosCalculo.*;

/** Leitura pura das mesmas entradas preparadas pelos adaptadores; não chama os motores. */
@Component
class RequisitosFosforoMetaisCiclo {
    private static final List<String> COMPARTILHADOS = List.of("FOSFORO_AGUA", "METAIS_PESADOS");
    private static final List<String> ELEMENTOS = List.of("cd", "cu", "pb", "cr", "hg", "as");
    private final ObjectMapper json;
    private final AdaptadorErosaoCiclo erosao;
    private final AdaptadorMetaisCiclo metais;
    RequisitosFosforoMetaisCiclo(ObjectMapper json, AdaptadorErosaoCiclo erosao, AdaptadorMetaisCiclo metais) {
        this.json = json; this.erosao = erosao; this.metais = metais;
    }
    record Avaliacao(String aplicabilidade, String motivo, List<Requisito> requisitos) {
        boolean suficiente() { return requisitos.stream().noneMatch(Requisito::pendente); }
    }
    Map<MotorCiclo, Avaliacao> avaliar(DocumentoAgricola doc, InventariosService.Revisao revisao) {
        List<Requisito> comuns = new ArrayList<>();
        var c = new Coleta(comuns, "PARAMETROS", "erosao.", null, null, null, COMPARTILHADOS);
        if (doc.erosao() == null) c.dado("EROSAO_CONTEXTO", "Contexto compartilhado de erosão", "soloErodidoMedidoKgHaAno", "kg solo/ha/ano", "Medição ou fatores de erosão", "AUSENTE",
                "Informe a medição, inclusive zero, ou confirme os fatores regionais. Este contexto alimenta fósforo e metais uma única vez.", "MANUAL", "", "");
        perfil(comuns, doc);
        List<Requisito> requisitosFosforo = new ArrayList<>();
        List<Requisito> requisitosMetais = new ArrayList<>(comuns);
        requisitosFosforo.addAll(comuns);
        if (doc.erosao() != null) {
            if (doc.erosao().modo() == ModoFonte.CONSOLIDADA) blocoErosao(requisitosFosforo, requisitosMetais, doc.erosao().consolidada(), null, revisao);
            else {
                var ids = doc.erosao().recortes().stream().map(ErosaoAgricola.Recorte::talhaoId).toList();
                if (!"COM_TALHOES".equals(revisao.modoTerritorial()) || ids.isEmpty() || !new HashSet<>(ids).equals(new HashSet<>(doc.talhaoIds()))) {
                    var cobertura = new ArrayList<Requisito>();
                    new Coleta(cobertura, "PARAMETROS", "erosao.", null, null, null, COMPARTILHADOS).dado("COBERTURA_EROSAO", "Cobertura de erosão por Talhão", "modo", "", "Todos os Talhões participantes", "INVALIDO", "Informe cada Talhão participante, sem registros de outros Talhões; não será publicado subtotal.", "MANUAL", "DISTRIBUIDA", "Documento do Ciclo");
                    requisitosFosforo.addAll(cobertura); requisitosMetais.addAll(cobertura);
                }
                for (var id : doc.talhaoIds()) {
                    var recorte = doc.erosao().recortes().stream().filter(r -> id.equals(r.talhaoId())).findFirst().orElse(null);
                    blocoErosao(requisitosFosforo, requisitosMetais, recorte == null ? null : recorte.dados(), id, revisao);
                }
            }
        }
        teores(new Coleta(requisitosMetais, "PARAMETROS", "metais.", null, null, null, List.of("METAIS_PESADOS")),
                doc.metais() == null ? null : doc.metais().teoresColheita(), "teoresColheita", "colheita", "mg/kg MS");
        colheita(requisitosMetais, doc, revisao);
        aplicacoes(requisitosMetais, doc, revisao);
        conferirPreparacao(requisitosFosforo, "EROSAO_PREPARACAO", "Preparação do fósforo", "erosao.soloErodidoMedidoKgHaAno", () -> erosao.paraFosforo(erosao.planejar(doc, revisao)), COMPARTILHADOS);
        conferirPreparacao(requisitosMetais, "METAIS_PREPARACAO", "Preparação de metais", "metais.anoReferencia", () -> metais.planejar(doc, revisao, erosao.planejar(doc, revisao)), List.of("METAIS_PESADOS"));
        return Map.of(MotorCiclo.FOSFORO_AGUA, new Avaliacao(doc.erosao() == null ? "INDETERMINADA" : "APLICAVEL", "Erosão compartilhada; resultado anual, sem rateio por dias.", List.copyOf(requisitosFosforo)),
                MotorCiclo.METAIS_PESADOS, new Avaliacao(doc.metais() == null ? "INDETERMINADA" : "APLICAVEL", "Seis elementos e compartimentos próprios. Dados suficientes não certificam equivalência analítica das fontes.", List.copyOf(requisitosMetais)));
    }
    private void colheita(List<Requisito> itens, DocumentoAgricola doc, InventariosService.Revisao revisao) {
        var c = new Coleta(itens, "PARAMETROS", "metais.", null, null, null, List.of("METAIS_PESADOS"));
        var dados = doc.metais();
        String ano = dados == null ? null : dados.anoReferencia();
        boolean anoValido = ano != null && ano.matches("[1-9][0-9]{3}") && doc.dataInicial().startsWith(ano) && doc.dataFinal().startsWith(ano);
        c.dado("ANO_METAIS", "Ano de referência dos metais", "anoReferencia", "ano", "Aplicações e colheita do mesmo ano do Ciclo", vazio(ano) ? "AUSENTE" : anoValido ? "DISPONIVEL" : "INVALIDO", "O ano deve corresponder às datas do Ciclo; a confirmação anual não faz rateio por dias.", "MANUAL", ano, dados == null ? "" : dados.fontePeriodo());
        c.dado("BASE_ANUAL_METAIS", "Confirmação da base anual de metais", "baseAnualConfirmada", "", "Totais anuais das aplicações e da colheita", dados != null && Boolean.TRUE.equals(dados.baseAnualConfirmada()) ? "DISPONIVEL" : "AUSENTE", "Confirme que os totais informados representam o ano de referência.", "MANUAL", dados == null ? "" : Objects.toString(dados.baseAnualConfirmada(), ""), "Documento do Ciclo");
        c.texto("FONTE_PERIODO_METAIS", "Fonte do período anual", "fontePeriodo", dados == null ? null : dados.fontePeriodo(), "Rastreia os totais anuais sem extrapolação.");
        c.dado("SOLO_METAIS", "Referência dos teores do solo", "anoReferencia", "mg/kg solo", "Parâmetros herdados do motor", "REFERENCIA", "Média fixa SP 35% / MG 65%, sem regionalização. Não representa uma análise do solo da fazenda nem certifica equivalência entre bases analíticas.", "REFERENCIA_MODELO", "Cd 0.435; Cu 44.1; Pb 18.625; Cr 62.75; Hg 0.05; As 6.425", "BR - Calc!E1261:E1266; limites e proveniência documentados na issue 30");
        var ambiente = doc.contextoAmbiental();
        var a = new Coleta(itens, "PARAMETROS", "contextoAmbiental.", null, null, null, List.of("METAIS_PESADOS", "CARBON_UPTAKE", "NITRATE_LEACHING"));
        String base = ambiente == null ? null : ambiente.baseProducao();
        a.dado("BASE_PRODUCAO_METAIS", "Base da produção colhida", "baseProducao", "massa fresca", "Retirada pela colheita calculada em matéria seca", vazio(base) ? "AUSENTE" : "MASSA_FRESCA".equals(base) ? "DISPONIVEL" : "INVALIDO", "Confirme a massa fresca colhida; o modelo reutiliza a produção original e sua matéria seca.", "MANUAL", base, "Documento do Ciclo");
        a.texto("FONTE_BASE_METAIS", "Fonte da base de produção", "origens.baseProducao", ambiente == null ? null : AdaptadorCarbonoComum.origemContexto(ambiente, "baseProducao", ""), "Fonte da confirmação de massa fresca.");
        var manual = ambiente == null ? null : ambiente.fracaoMateriaSecaManual();
        boolean usaManual = false, manualInvalida = false;
        if (manual != null && !vazio(manual.valor())) try { usaManual = AdaptadorErosaoCiclo.decimal(manual, "Matéria seca").signum() > 0; }
        catch (ApiException | IllegalArgumentException e) { manualInvalida = true; }
        if (usaManual || manualInvalida) {
            a.medida("MS_COLHEITA", "Matéria seca colhida", "fracaoMateriaSecaManual", manual, "fracao", true, true, "Fração manual positiva prevalece sobre a cultura congelada.");
            a.texto("FONTE_MS_COLHEITA", "Fonte da matéria seca colhida", "origens.fracaoMateriaSecaManual", AdaptadorCarbonoComum.origemContexto(ambiente, "fracaoMateriaSecaManual", ""), "Obrigatória quando a fração manual positiva é usada.");
        } else {
            try {
                var perfil = AdaptadorCarbonoComum.perfilCongelado(doc.culturaCodigo(), revisao);
                a.dado("MS_COLHEITA", "Matéria seca da cultura", "fracaoMateriaSecaManual", "fracao", "Sem fração manual positiva", perfil == null ? "AUSENTE" : "DISPONIVEL", perfil == null ? "Cultura sem referência: informe matéria seca manual e fonte." : "Usa a referência congelada. O contrato existente só substitui esta referência por fração manual positiva.", "CATALOGO_CONGELADO", perfil == null ? "" : perfil.getFracaoMateriaSeca().toPlainString(), "FCR; catálogo de culturas " + revisao.contexto().path("catalogos").path("culturas").path("versao").asText());
                if (perfil == null) a.texto("FONTE_MS_COLHEITA", "Fonte da matéria seca colhida", "origens.fracaoMateriaSecaManual", ambiente == null ? null : AdaptadorCarbonoComum.origemContexto(ambiente, "fracaoMateriaSecaManual", ""), "Necessária com a fração manual sem referência de cultura.");
            } catch (ApiException | IllegalArgumentException e) { a.dado("MS_COLHEITA", "Matéria seca da cultura", "fracaoMateriaSecaManual", "fracao", "Referência congelada compatível", "AUSENTE", MensagemCalculo.de(e), "CATALOGO_CONGELADO", "", "Revisão"); }
        }
        if (doc.erosao() != null && doc.erosao().modo() == ModoFonte.DISTRIBUIDA) {
            for (var id : doc.talhaoIds()) {
                var p = new Coleta(itens, "CULTURA", "", null, null, id, List.of("METAIS_PESADOS"));
                var parcela = doc.producaoTerritorial() == null || doc.producaoTerritorial().modo() != ModoFonte.DISTRIBUIDA ? null : doc.producaoTerritorial().parcelas().stream().filter(r -> id.equals(r.talhaoId())).findFirst().orElse(null);
                if (parcela == null || parcela.declaracao() == Declaracao.AUSENTE) p.dado("PRODUCAO_TALHAO_METAIS", "Produção do Talhão para metais", "declaracaoProducao", "t", "Erosão distribuída exige retirada por Talhão", "AUSENTE", "Informe a produção ou declare a não ocorrência por Talhão; o total do Ciclo não será repartido.", "MANUAL", "", "Documento do Ciclo");
                else if (parcela.declaracao() == Declaracao.INFORMADO) p.numero("PRODUCAO_TALHAO_METAIS", "Produção do Talhão para metais", "producao", parcela.quantidade().valor(), parcela.quantidade().unidade(), true, null, "Retirada da colheita no mesmo recorte.");
                else p.dado("PRODUCAO_TALHAO_METAIS", "Produção do Talhão para metais", "declaracaoProducao", "t", "Não ocorreu colheita declarada", "NAO_OCORREU", "A declaração explícita preserva retirada zero neste recorte.", "MANUAL", "Não ocorreu", "Documento do Ciclo");
            }
        }
    }
    private static final Set<TipoEntrada> TIPOS = Set.of(TipoEntrada.FERTILIZANTE_MINERAL, TipoEntrada.FERTILIZANTE_ORGANICO, TipoEntrada.CORRETIVO);
    private void aplicacoes(List<Requisito> itens, DocumentoAgricola doc, InventariosService.Revisao revisao) {
        boolean cobertura = false;
        for (var etapa : doc.etapas()) {
            boolean relevante = Set.of(TipoEtapa.CORRECAO_SOLO, TipoEtapa.FERTILIZACAO_BASE, TipoEtapa.FERTILIZACAO_COBERTURA).contains(etapa.tipo()) || etapa.entradas().stream().anyMatch(e -> TIPOS.contains(e.tipo())) || etapa.recortes() != null && etapa.recortes().stream().flatMap(r -> r.entradas().stream()).anyMatch(e -> TIPOS.contains(e.tipo()));
            if (!relevante) continue;
            cobertura = true;
            var c = new Coleta(itens, "ETAPA:" + etapa.id(), "", etapa.id(), null, null, List.of("METAIS_PESADOS"));
            if (etapa.declaracao() == Declaracao.NAO_OCORREU) { c.dado("APLICACOES_METAIS", "Aplicações para metais", "declaracao", "", "Etapa explicitamente sem ocorrência", "NAO_OCORREU", "Nenhuma entrada de metais nesta etapa; não exige teores.", "MANUAL", "Não ocorreu", "Documento do Ciclo"); continue; }
            if (etapa.fonte().modo() == ModoFonte.CONSOLIDADA) {
                if (doc.erosao() != null && doc.erosao().modo() == ModoFonte.DISTRIBUIDA) c.dado("TERRITORIO_APLICACOES_METAIS", "Aplicações de cada Talhão", "fonte.modo", "", "Erosão distribuída", "INVALIDO", "Informe aplicações por Talhão; o total não será repartido automaticamente.", "MANUAL", "CONSOLIDADA", "Documento do Ciclo");
                if (etapa.declaracao() != Declaracao.INFORMADO) c.dado("APLICACOES_METAIS", "Situação das aplicações", "declaracao", "", "Aplicações ou declaração de não ocorrência", "AUSENTE", "Declare o que ocorreu nesta etapa.", "MANUAL", "", "Documento do Ciclo");
                for (var entrada : etapa.entradas()) aplicacao(itens, etapa, entrada, null, revisao);
            } else {
                for (var id : doc.talhaoIds()) {
                    var recorte = etapa.recortes() == null ? null : etapa.recortes().stream().filter(r -> id.equals(r.talhaoId())).findFirst().orElse(null);
                    var t = new Coleta(itens, "ETAPA:" + etapa.id(), "", etapa.id(), null, id, List.of("METAIS_PESADOS"));
                    if (recorte == null || recorte.declaracao() == Declaracao.AUSENTE) t.dado("APLICACOES_METAIS", "Aplicações do Talhão", "declaracao", "", "Cobertura completa dos Talhões", "AUSENTE", "Informe as aplicações ou declare onde não houve aplicação; não será publicado subtotal.", "MANUAL", "", "Documento do Ciclo");
                    if (recorte != null && recorte.declaracao() == Declaracao.INFORMADO) for (var entrada : recorte.entradas()) aplicacao(itens, etapa, entrada, id, revisao);
                }
            }
        }
        if (!cobertura) new Coleta(itens, "ETAPAS", "", null, null, null, List.of("METAIS_PESADOS")).dado("APLICACOES_METAIS", "Aplicações de fertilizantes e corretivos", "etapas", "", "Entradas anuais dos metais", "AUSENTE", "Declare as aplicações ou sua não ocorrência nas etapas agrícolas.", "MANUAL", "", "Documento do Ciclo");
    }
    private void aplicacao(List<Requisito> itens, Etapa etapa, Entrada entrada, UUID talhao, InventariosService.Revisao revisao) {
        if (!TIPOS.contains(entrada.tipo()) || entrada.declaracao() == Declaracao.NAO_OCORREU) return;
        var c = new Coleta(itens, "ETAPA:" + etapa.id(), "", etapa.id(), entrada.id(), talhao, List.of("METAIS_PESADOS"));
        c.medida("QUANTIDADE_METAIS", "Quantidade aplicada", "quantidade.valor", entrada.quantidade(), entrada.quantidade().unidade(), false, false, "Reutiliza a quantidade original; /ha usa a área do mesmo recorte.");
        String unidadeQuantidade = entrada.quantidade().unidade();
        boolean volume = Set.of("L", "L/ha", "m3", "m3/ha").contains(unidadeQuantidade);
        boolean unidadeValida = volume || Set.of("kg", "kg/ha", "t", "t/ha").contains(unidadeQuantidade);
        c.dado("UNIDADE_QUANTIDADE_METAIS", "Unidade da aplicação", "quantidade.unidade", unidadeQuantidade, "Massa ou volume original da aplicação", unidadeValida ? "DISPONIVEL" : "INVALIDO", "Use kg, t, L ou m³, como total ou por hectare.", "MANUAL", unidadeQuantidade, "Documento do Ciclo");
        var m = entrada.metais();
        var teores = m == null ? null : m.teores();
        var analise = new Coleta(itens, "ETAPA:" + etapa.id(), "metais.", etapa.id(), entrada.id(), talhao, List.of("METAIS_PESADOS"));
        teores(analise, teores, "teores", "aplicação", "base a informar");
        String base = teores == null ? null : teores.unidade();
        analise.dado("BASE_TEOR_METAIS", "Base dos teores da aplicação", m == null ? "teores" : "teores.unidade", "mg/kg produto; mg/kg MS; mg/L; mg/kg N, P₂O₅ ou K₂O", "Base analítica explicitamente informada", vazio(base) ? "AUSENTE" : "DISPONIVEL", "A unidade determina massa, volume, matéria seca ou nutriente. Não deduza a base pelo nome do produto.", "MANUAL", base, teores == null ? "" : teores.fonte());
        if (vazio(base)) return;
        if ("mg/kg MS".equals(base)) {
            analise.medida("MS_APLICACAO_METAIS", "Matéria seca da aplicação", "fracaoMateriaSeca", m.fracaoMateriaSeca(), "fracao", true, true, "Obrigatória em mg/kg MS; massa fresca é convertida uma única vez.");
            analise.texto("FONTE_MS_APLICACAO_METAIS", "Fonte da matéria seca da aplicação", "fonteMateriaSeca", m.fonteMateriaSeca(), "Obrigatória com base em matéria seca.");
        }
        if ("mg/L".equals(base) != volume) {
            String existente = entrada.mineral() != null ? entrada.mineral().densidadeKgM3() : entrada.esterco() != null ? entrada.esterco().densidadeKgM3() : null;
            if (!vazio(existente)) {
                String campo = entrada.mineral() != null ? "mineral.densidadeKgM3" : "esterco.densidadeKgM3";
                c.numero("DENSIDADE_METAIS", "Densidade reutilizada da aplicação", campo, existente, "kg/m3", true, null, "A densidade da aplicação prevalece e não deve ser duplicada nos metais.");
                if (m.densidadeKgM3() != null && !vazio(m.densidadeKgM3().valor())) analise.dado("DENSIDADE_DUPLICADA_METAIS", "Densidade duplicada", "densidadeKgM3", "kg/m3", "Densidade já preenchida na aplicação", "INVALIDO", "Retire a densidade duplicada da análise de metais; preserve a densidade original.", "MANUAL", m.densidadeKgM3().valor(), m.fonteDensidade());
            } else {
                analise.medida("DENSIDADE_METAIS", "Densidade usada pelos metais", "densidadeKgM3", m.densidadeKgM3(), "kg/m3", true, false, "Necessária somente para converter massa em volume ou volume em massa.");
                analise.texto("FONTE_DENSIDADE_METAIS", "Fonte da densidade", "fonteDensidade", m.fonteDensidade(), "Obrigatória para densidade informada na análise.");
            }
        }
        if (Set.of("mg/kg N", "mg/kg P2O5", "mg/kg K2O").contains(base)) npk(c, entrada, revisao);
    }
    private void npk(Coleta c, Entrada entrada, InventariosService.Revisao revisao) {
        if (entrada.tipo() != TipoEntrada.FERTILIZANTE_MINERAL || entrada.mineral() == null) {
            c.dado("NPK_METAIS", "Composição NPK original", "metais.teores.unidade", "%", "Teor por nutriente exige fertilizante mineral", "INVALIDO", "Selecione a base compatível com a composição original de um fertilizante mineral.", "MANUAL", "", "Documento do Ciclo"); return;
        }
        var catalogo = metais.catalogo(revisao);
        var conhecido = catalogo.buscar(entrada.produto());
        if (conhecido.isPresent()) {
            var f = conhecido.get(); c.dado("NPK_METAIS", "Composição NPK original", "produto", "kg nutriente/kg produto", "Base por N, P₂O₅ ou K₂O", "DISPONIVEL", "O catálogo congelado prevalece sobre composição manual; isto não fornece os teores de metais.", "CATALOGO_CONGELADO", "N " + f.fracaoNitrogenio() + "; P₂O₅ " + f.fracaoP2o5() + "; K₂O " + f.fracaoK2o(), f.fonte());
        } else {
            var manual = entrada.mineral().composicaoManual();
            c.numero("N_METAIS", "N original", "mineral.composicaoManual.percentualN", manual == null ? null : manual.percentualN(), "%", false, new BigDecimal("100"), "Composição completa para converter teor por nutriente.");
            c.numero("P_METAIS", "P₂O₅ original", "mineral.composicaoManual.percentualP2o5", manual == null ? null : manual.percentualP2o5(), "%", false, new BigDecimal("100"), "Composição completa para converter teor por nutriente.");
            c.numero("K_METAIS", "K₂O original", "mineral.composicaoManual.percentualK2o", manual == null ? null : manual.percentualK2o(), "%", false, new BigDecimal("100"), "Composição completa para converter teor por nutriente.");
            c.texto("FONTE_NPK_METAIS", "Fonte da composição NPK", "mineral.composicaoManual.fonte", manual == null ? null : manual.fonte(), "Produto fora do catálogo congelado.");
        }
    }
    private void perfil(List<Requisito> itens, DocumentoAgricola doc) {
        var perfil = new Coleta(itens, "CULTURA", "", null, null, null, COMPARTILHADOS);
        perfil.numero("AREA", "Área do Ciclo", "area", doc.area().valor(), "ha", true, null, "Área usada uma única vez para integrar a taxa anual.");
        try {
            AdaptadorCarbonoComum.positivoToneladas(doc.producaoTotal());
            perfil.dado("PRODUCAO", "Produção colhida", "producao", doc.producaoTotal().unidade(), "Normalização pela produção do Ciclo", "DISPONIVEL", "Produção original reutilizada, sem nova entrada de dados.", doc.producaoTerritorial() != null && doc.producaoTerritorial().modo() == ModoFonte.DISTRIBUIDA ? "DERIVADA" : "MANUAL", doc.producaoTotal().valor(), "Documento do Ciclo");
        }
        catch (ApiException | IllegalArgumentException e) { perfil.dado("PRODUCAO", "Produção colhida", "producao", "t", "Normalização pela produção do Ciclo", vazio(doc.producaoTotal().valor()) ? "AUSENTE" : "INVALIDO", MensagemCalculo.de(e), "MANUAL", doc.producaoTotal().valor(), "Documento do Ciclo"); }
        if (doc.erosao() != null && doc.erosao().modo() == ModoFonte.DISTRIBUIDA) for (var id : doc.talhaoIds()) {
            var area = (doc.areasTalhoes() == null ? List.<AreaTalhao>of() : doc.areasTalhoes()).stream().filter(a -> id.equals(a.talhaoId())).findFirst().orElse(null);
            new Coleta(itens, "CULTURA", "", null, null, id, COMPARTILHADOS).medida("AREA_TALHAO_EROSAO", "Área do Talhão", "areaTalhao", area == null ? null : area.area(), "ha", true, false, "Área ocupada no recorte de erosão; não será rateada.");
        }
    }
    private void blocoErosao(List<Requisito> fosforo, List<Requisito> metais, ErosaoAgricola.Dados dados, UUID talhao, InventariosService.Revisao revisao) {
        List<Requisito> comuns = new ArrayList<>();
        var c = new Coleta(comuns, "PARAMETROS", "erosao.", null, null, talhao, COMPARTILHADOS);
        if (dados == null) c.dado("EROSAO_CONTEXTO", "Contexto compartilhado de erosão", "soloErodidoMedidoKgHaAno", "kg solo/ha/ano", "Medição ou fatores de erosão", "AUSENTE", "Informe a medição ou confirme os fatores de erosão deste recorte.", "MANUAL", "", "");
        else if (dados.soloErodidoMedidoKgHaAno() != null) campoErosao(c, dados.soloErodidoMedidoKgHaAno(), "soloErodidoMedidoKgHaAno", "Solo erodido medido", "kg solo/ha/ano", null, null, null, dados, revisao);
        else {
            boolean precisaRegional = dados.kErodibilidade() == null || dados.lsDeclividade() == null || dados.c1FatorCultura() == null || dados.c2FatorPreparoSolo() == null || dados.rErosividade() == null;
            if (precisaRegional) c.dado("CONFIRMACAO_REGIONAL", "Uso dos fatores regionais de erosão", "fatoresRegionaisConfirmados", "", "Quando faltar qualquer fator manual de erosão", Boolean.TRUE.equals(dados.fatoresRegionaisConfirmados()) ? "DISPONIVEL" : "AUSENTE", "Confira e confirme explicitamente as referências da Revisão; consultar os valores não confirma seu uso.", "MANUAL", Objects.toString(dados.fatoresRegionaisConfirmados(), ""), revisao.contexto().path("origemFatores").asText());
            campoErosao(c, dados.kErodibilidade(), "kErodibilidade", "K de erodibilidade", "t h/MJ/mm", "erodibilityFactor", null, null, dados, revisao);
            campoErosao(c, dados.lsDeclividade(), "lsDeclividade", "LS da declividade", "fracao", "slopeFactor", null, null, dados, revisao);
            campoErosao(c, dados.c1FatorCultura(), "c1FatorCultura", "Fator de cultura C1", "fracao", "cropFactor", null, null, dados, revisao);
            campoErosao(c, dados.c2FatorPreparoSolo(), "c2FatorPreparoSolo", "Fator de preparo do solo C2", "fracao", "tillageFactor", null, null, dados, revisao);
            campoErosao(c, dados.rErosividade(), "rErosividade", "R de erosividade", "MJ mm/ha/h/ano", "erosivityFactor", null, null, dados, revisao);
            campoErosao(c, dados.fatorPraticaConservacionista(), "fatorPraticaConservacionista", "Prática conservacionista", "fracao", null, "0.5", "E184", dados, revisao);
        }
        fosforo.addAll(comuns); metais.addAll(comuns);
        if (dados == null) return;
        var p = new Coleta(fosforo, "PARAMETROS", "erosao.", null, null, talhao, List.of("FOSFORO_AGUA"));
        campoErosao(p, dados.teorFosforoTopsoilKgPKgSolo(), "teorFosforoTopsoilKgPKgSolo", "Teor de fósforo no solo", "kg P/kg solo", null, "0.00055", "E174", dados, revisao);
        campoErosao(p, dados.fatorEnriquecimentoFosforo(), "fatorEnriquecimentoFosforo", "Enriquecimento de fósforo", "fracao", null, "1.86", "E175", dados, revisao);
        campoErosao(p, dados.fracaoSoloErodidoChegaRio(), "fracaoSoloErodidoChegaRio", "Fração do solo erodido que chega ao rio", "fracao", null, "0.2", "E176", dados, revisao);
        var m = new Coleta(metais, "PARAMETROS", "erosao.", null, null, talhao, List.of("METAIS_PESADOS"));
        campoErosao(m, dados.fatorAcumulacaoMetais(), "fatorAcumulacaoMetais", "Acumulação de metais", "fracao", null, "1.86", "D245", dados, revisao);
        campoErosao(m, dados.fatorErosaoMetais(), "fatorErosaoMetais", "Fração de erosão até a água", "fracao", null, "0.2", "D246", dados, revisao);
    }
    private void campoErosao(Coleta c, Medida medida, String campo, String rotulo, String unidade, String regional, String padrao, String celula, ErosaoAgricola.Dados dados, InventariosService.Revisao revisao) {
        var origens = json.createArrayNode();
        String tipo = medida != null ? "MANUAL" : regional != null ? "REGIONAL_CONGELADO" : "PADRAO_MODELO";
        String valor = medida == null ? regional != null ? revisao.contexto().path("fatoresRegionais").path(regional).asText("") : padrao : medida.valor();
        String fonte = medida != null ? dados.origens() == null ? "" : dados.origens().get(campo) : regional != null ? revisao.contexto().path("origemFatores").asText() : "WFLDB BR - Calc!" + celula;
        String situacao = "DISPONIVEL", motivo = medida != null ? "Valor manual prevalece, inclusive zero; não exige redigitação de referência." : regional != null ? "Fator congelado na Revisão, utilizado somente após confirmação explícita." : "Padrão já previsto no modelo; pode ser substituído por valor manual com fonte.";
        try {
            BigDecimal numero = regional != null ? erosao.fator(medida, campo, regional, dados, revisao, origens)
                    : padrao != null ? erosao.padrao(medida, campo, padrao, unidade, celula, dados, origens) : erosao.manual(medida, campo, dados, origens);
            if (Set.of("teorFosforoTopsoilKgPKgSolo", "fracaoSoloErodidoChegaRio", "fatorErosaoMetais").contains(campo) && numero.compareTo(BigDecimal.ONE) > 0)
                throw new IllegalArgumentException(rotulo + " deve estar entre zero e um.");
        } catch (ApiException | IllegalArgumentException e) { situacao = vazio(valor) || medida == null && regional != null && !Boolean.TRUE.equals(dados.fatoresRegionaisConfirmados()) ? "AUSENTE" : "INVALIDO"; motivo = MensagemCalculo.de(e); }
        c.dado("EROSAO_" + campo, rotulo, campo, unidade, "soloErodidoMedidoKgHaAno".equals(campo) ? "Medição com prioridade sobre todos os fatores" : regional != null ? "Sem medição de solo erodido" : "Parâmetro do modelo anual", situacao, motivo, tipo, valor, fonte);
        if (medida != null) c.texto("FONTE_EROSAO_" + campo, "Fonte de " + rotulo.toLowerCase(Locale.ROOT), "origens." + campo, fonte, "Obrigatória para o valor manual utilizado.");
    }
    private void conferirPreparacao(List<Requisito> itens, String codigo, String rotulo, String campo, Runnable preparar, List<String> consumidores) {
        if (itens.stream().anyMatch(Requisito::pendente)) return;
        try { preparar.run(); }
        catch (ApiException | IllegalArgumentException | ArithmeticException e) {
            new Coleta(itens, "PARAMETROS", "", null, null, null, consumidores).dado(codigo, rotulo, campo, "", "Mesma preparação autoritativa da conclusão", "INVALIDO", MensagemCalculo.de(e), "DERIVADA", "", "Documento e contexto congelado");
        }
    }
    private void teores(Coleta c, MetaisAgricolas.Teores teores, String campo, String material, String unidadePadrao) {
        JsonNode valores = json.valueToTree(teores == null ? null : teores.valores());
        String unidade = teores == null ? unidadePadrao : teores.unidade();
        for (String metal : ELEMENTOS) c.numero("TEOR_" + metal.toUpperCase(Locale.ROOT), "Teor de " + (metal.equals("as") ? "As" : metal.substring(0, 1).toUpperCase(Locale.ROOT) + metal.substring(1)) + " da " + material,
                teores == null && c.entrada != null ? campo : campo + ".valores." + metal, valores.path(metal).asText(""), unidade, false, null,
                "Concentração explícita de cada elemento; vazio e na não equivalem a zero.", teores == null ? "" : teores.fonte());
        c.texto("FONTE_TEORES", "Fonte dos teores da " + material, teores == null && c.entrada != null ? campo : campo + ".fonte", teores == null ? null : teores.fonte(), "Rastreia base analítica, material e concentração; não é catálogo universal.");
    }
    private static boolean vazio(String valor) { return valor == null || valor.isBlank(); }
    private class Coleta {
        final List<Requisito> itens;
        final String secao, prefixo;
        final UUID etapa, entrada, talhao;
        final List<String> consumidores;
        Coleta(List<Requisito> itens, String secao, String prefixo, UUID etapa, UUID entrada, UUID talhao, List<String> consumidores) {
            this.itens = itens; this.secao = secao; this.prefixo = prefixo; this.etapa = etapa; this.entrada = entrada; this.talhao = talhao; this.consumidores = consumidores;
        }
        void dado(String codigo, String rotulo, String campo, String unidade, String condicao, String situacao, String motivo, String tipo, String valor, String fonte) {
            String destino = prefixo + campo;
            itens.add(new Requisito(codigo + ":" + etapa + ":" + entrada + ":" + talhao + ":" + destino, codigo, rotulo,
                    condicao, unidade, talhao == null ? "Ciclo" : "Talhão", "ANUAL", condicao, situacao, motivo,
                    new Origem(tipo, Objects.toString(valor, ""), Objects.toString(fonte, "")), consumidores, new Destino(secao, destino, etapa, entrada, talhao)));
        }
        void texto(String codigo, String rotulo, String campo, String valor, String condicao) {
            dado(codigo, rotulo, campo, "", condicao, vazio(valor) ? "AUSENTE" : "DISPONIVEL", vazio(valor) ? "Informe " + rotulo.toLowerCase(Locale.ROOT) + "." : "Fonte preservada no Documento salvo.", "MANUAL", valor, valor);
        }
        void numero(String codigo, String rotulo, String campo, String valor, String unidade, boolean positivo, BigDecimal maximo, String condicao) {
            numero(codigo, rotulo, campo, valor, unidade, positivo, maximo, condicao, "Documento do Ciclo");
        }
        void numero(String codigo, String rotulo, String campo, String valor, String unidade, boolean positivo, BigDecimal maximo, String condicao, String fonte) {
            String situacao = vazio(valor) ? "AUSENTE" : "DISPONIVEL", motivo = condicao;
            if (!vazio(valor)) try {
                var numero = AdaptadorAmoniaCiclo.decimal(valor, rotulo);
                if (positivo && numero.signum() <= 0 || maximo != null && numero.compareTo(maximo) > 0) throw new IllegalArgumentException("Confira o intervalo permitido para " + rotulo + ".");
            } catch (ApiException | IllegalArgumentException e) { situacao = "INVALIDO"; motivo = MensagemCalculo.de(e); }
            dado(codigo, rotulo, campo, unidade, condicao, situacao, motivo, "MANUAL", valor, fonte);
        }
        void medida(String codigo, String rotulo, String campo, Medida medida, String unidadePadrao, boolean positivo, boolean fracao, String condicao) {
            String valor = medida == null ? "" : medida.valor(), unidade = medida == null ? unidadePadrao : medida.unidade();
            String situacao = vazio(valor) ? "AUSENTE" : "DISPONIVEL", motivo = condicao;
            if (!vazio(valor)) try {
                var numero = fracao ? metais.fracao(medida, rotulo) : AdaptadorErosaoCiclo.decimal(medida, rotulo);
                if (positivo && numero.signum() <= 0) throw new IllegalArgumentException(rotulo + ": confira o intervalo permitido.");
            } catch (ApiException | IllegalArgumentException e) { situacao = "INVALIDO"; motivo = MensagemCalculo.de(e); }
            dado(codigo, rotulo, campo, unidade, condicao, situacao, motivo, "MANUAL", valor, "Documento do Ciclo");
        }
    }
}
