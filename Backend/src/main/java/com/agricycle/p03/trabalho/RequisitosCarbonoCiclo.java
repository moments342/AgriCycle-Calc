package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.fertilizantes.CatalogoComposicaoFertilizantes;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;
import static com.agricycle.p03.trabalho.RequisitosCalculo.*;

/** Requisitos de entrada compartilhados com os adaptadores; não executa motores nem prepara emissões. */
@Component
class RequisitosCarbonoCiclo {
    private final RequisitosAmoniaCiclo comuns;
    private final DadosCo2FossilCiclo dadosCo2;
    RequisitosCarbonoCiclo(RequisitosAmoniaCiclo comuns, DadosCo2FossilCiclo dadosCo2) {
        this.comuns = comuns; this.dadosCo2 = dadosCo2;
    }
    record Avaliacao(String aplicabilidade, String motivo, List<Requisito> requisitos) {
        boolean suficiente() { return requisitos.stream().noneMatch(Requisito::pendente); }
        void exigir() { requisitos.stream().filter(Requisito::pendente).findFirst()
                .ifPresent(r -> { throw AdaptadorCarbonoComum.bloquear(r.rotulo() + ": " + r.motivo()); }); }
    }
    Map<MotorCiclo, Avaliacao> avaliar(DocumentoAgricola doc, InventariosService.Revisao revisao) {
        return Map.of(MotorCiclo.CARBON_UPTAKE, captura(doc, revisao), MotorCiclo.CO2_FOSSIL, fossil(doc, revisao),
                MotorCiclo.LUC_BRLUC, luc(doc, revisao));
    }
    private List<Requisito> perfil(DocumentoAgricola doc, InventariosService.Revisao revisao) {
        return new ArrayList<>(comuns.avaliar(doc, revisao).requisitos().stream()
                .filter(r -> Set.of("AREA", "LIMITE_AREA", "PRODUCAO", "PRODUCAO_TALHAO", "DECLARACAO_PRODUCAO").contains(r.codigo())
                    || ("VALIDADE_AGRICOLA".equals(r.codigo()) && Set.of("area", "producao", "culturaCodigo", "periodo", "talhaoIds", "areasTalhoes").contains(r.destino().campo())))
                .toList());
    }
    Avaliacao captura(DocumentoAgricola doc, InventariosService.Revisao revisao) {
        var itens = perfil(doc, revisao);
        var c = new Coleta(itens, "CARBON_UPTAKE", "PARAMETROS", null, null, null);
        var a = doc.contextoAmbiental();
        String base = a == null ? null : a.baseProducao();
        c.item("BASE_PRODUCAO", "Base da produção em massa fresca", "baseProducao", "", "Produção fresca colhida",
                vazio(base) ? "AUSENTE" : "MASSA_FRESCA".equals(base) ? "DISPONIVEL" : "INVALIDO",
                "Confirme a base da produção informada; não é inferida pela cultura.", "MANUAL", base, "Documento do Ciclo");
        c.texto("FONTE_BASE_PRODUCAO", "Fonte da base de produção", "origens.baseProducao",
                AdaptadorCarbonoComum.origemContexto(a, "baseProducao", ""), "Fonte da confirmação de massa fresca");
        var seca = a == null ? null : a.fracaoMateriaSecaManual();
        BigDecimal ms = c.fracao("MATERIA_SECA_MANUAL", "Fração manual de matéria seca", "fracaoMateriaSecaManual", seca);
        if (positivo(ms)) c.texto("FONTE_MATERIA_SECA", "Fonte da matéria seca", "origens.fracaoMateriaSecaManual",
                AdaptadorCarbonoComum.origemContexto(a, "fracaoMateriaSecaManual", ""), "Obrigatória para fração manual positiva");
        if (!positivo(ms) && (seca == null || vazio(seca.valor()) || ms != null)) {
            try {
                var perfil = AdaptadorCarbonoComum.perfilCongelado(doc.culturaCodigo(), revisao);
                c.item("MATERIA_SECA_EFETIVA", "Matéria seca da cultura", "fracaoMateriaSecaManual", "fração",
                        "Referência usada quando a fração manual está ausente ou é zero", perfil == null ? "AUSENTE" : "DISPONIVEL",
                        perfil == null ? "A cultura não tem perfil de matéria seca. Informe fração manual e fonte." : "Referência congelada da cultura; o zero manual permanece salvo.",
                        "CATALOGO_CONGELADO", perfil == null ? "" : perfil.getFracaoMateriaSeca().toPlainString(),
                        revisao.contexto().path("catalogos").path("culturas").path("fonte").asText("Catálogo de culturas"));
            } catch (ApiException erro) {
                c.item("MATERIA_SECA_EFETIVA", "Matéria seca da cultura", "fracaoMateriaSecaManual", "fração", "Referência ou valor manual com fonte",
                        "INVALIDO", erro.getMessage(), "CATALOGO_CONGELADO", "", "Catálogo da Revisão");
            }
        }
        var carbono = doc.contextoCarbono();
        var medida = carbono == null ? null : carbono.fracaoCarbonoMateriaSeca();
        BigDecimal fracao = c.fracao("CARBONO_MANUAL", "Fração manual de carbono", "fracaoCarbonoMateriaSeca", medida);
        if (positivo(fracao)) c.texto("FONTE_CARBONO", "Fonte da fração manual de carbono", "fonteFracaoCarbono", carbono.fonteFracaoCarbono(), "Obrigatória para fração manual positiva");
        else if (medida == null || vazio(medida.valor()) || fracao != null)
            c.item("CARBONO_EFETIVO", "Fração de carbono do método", "fracaoCarbonoMateriaSeca", "fração",
                    "Padrão já previsto quando a fração manual está ausente ou é zero", "DISPONIVEL", "Padrão WFLDB 2019; não substitui o valor manual salvo.",
                    "PADRAO_MODELO", "0.475", "WFLDB 2019; Carbon Uptake");
        return new Avaliacao("APLICAVEL", "Remoção positiva pela produção fresca; não representa crédito ou saldo de carbono.", List.copyOf(itens));
    }
    Avaliacao luc(DocumentoAgricola doc, InventariosService.Revisao revisao) {
        var itens = perfil(doc, revisao);
        var c = new Coleta(itens, "LUC_BRLUC", "PARAMETROS", null, null, null);
        var luc = doc.contextoCarbono() == null ? null : doc.contextoCarbono().lucBrluc();
        var taxa = luc == null ? null : luc.taxa();
        var numero = c.numero("TAXA_LUC", "Taxa anual de LUC", "lucBrluc.taxa", taxa == null ? "" : taxa.valor(), "tCO₂/ha/ano", false, null,
                "Taxa externa anual; ausência não é zero e não se estima pela região ou duração do Ciclo");
        if (taxa != null) {
            c.unidade("UNIDADE_LUC", "Unidade da taxa anual de LUC", "lucBrluc.taxa.unidade", taxa.unidade(), Set.of("tCO2/ha/ano", "t CO2/ha/ano"));
            if (numero != null && numero.scale() > taxa.escala()) c.item("PRECISAO_LUC", "Precisão da taxa anual de LUC", "lucBrluc.taxa", taxa.unidade(),
                    "Escala declarada na medida", "INVALIDO", "Confira as casas decimais da taxa.", "MANUAL", taxa.valor(), "Documento do Ciclo");
        }
        if (positivo(numero)) {
            c.texto("FONTE_LUC", "Fonte da taxa anual de LUC", "lucBrluc.fonteLuc", luc.fonteLuc(), "Taxa positiva exige fonte externa");
            c.texto("PERIODO_LUC", "Período de referência BRLUC", "lucBrluc.periodoBrluc", luc.periodoBrluc(), "Período da referência externa, não duração do Ciclo");
            c.texto("PRODUTO_LUC", "Produto agrícola da referência LUC", "lucBrluc.produtoAgricola", luc.produtoAgricola(), "Taxa positiva exige produto da referência");
            c.texto("GEOGRAFIA_LUC", "Geografia da referência BRLUC", "lucBrluc.geografiaBrluc", luc.geografiaBrluc(), "Taxa positiva exige geografia da referência");
        } else c.item("METADADOS_LUC", "Referência da taxa LUC", "lucBrluc.fonteLuc", "", "Metadados obrigatórios somente para taxa positiva",
                numero != null ? "DISPENSADO" : "CONDICIONAL", "A taxa zero explícita é válida; os metadados preenchidos permanecem preservados.", "MANUAL", "", "Documento do Ciclo");
        return new Avaliacao(numero == null ? "INDETERMINADA" : "APLICAVEL", "Taxa BRLUC obtida externamente. Base anual integral, sem rateio pelos dias do Ciclo.", List.copyOf(itens));
    }
    Avaliacao fossil(DocumentoAgricola doc, InventariosService.Revisao revisao) {
        var itens = perfil(doc, revisao);
        var c = new Coleta(itens, "CO2_FOSSIL", "ETAPAS", null, null, null);
        CatalogoComposicaoFertilizantes catalogo;
        try { catalogo = dadosCo2.catalogoDaRevisao(revisao); }
        catch (ApiException | IllegalArgumentException erro) {
            new Coleta(itens, "CO2_FOSSIL", "CONTEXTO", null, null, null).item("CATALOGO_CO2", "Catálogo de fertilizantes", "catalogos", "", "Referência congelada da Revisão",
                    "INVALIDO", erro.getMessage(), "CATALOGO_CONGELADO", "", "Contexto da Revisão");
            return new Avaliacao("INDETERMINADA", "Confira o catálogo congelado antes de classificar as aplicações.", List.copyOf(itens));
        }
        boolean aplicavel = false, indefinido = doc.etapas().isEmpty();
        for (var etapa : doc.etapas()) {
            var e = new Coleta(itens, "CO2_FOSSIL", "ETAPA:" + etapa.id(), etapa.id(), null, null);
            if (etapa.declaracao() != Declaracao.INFORMADO) {
                indefinido |= etapa.declaracao() == Declaracao.AUSENTE;
                e.declaracao("ETAPA_CO2", "Situação da etapa", "declaracao", etapa.declaracao()); continue;
            }
            if (etapa.fonte().modo() == ModoFonte.DISTRIBUIDA) {
                for (var id : doc.talhaoIds()) {
                    var parcela = (etapa.recortes() == null ? List.<RecorteEtapa>of() : etapa.recortes()).stream().filter(r -> id.equals(r.talhaoId())).findFirst().orElse(null);
                    var p = new Coleta(itens, "CO2_FOSSIL", "ETAPA:" + etapa.id(), etapa.id(), null, id);
                    if (parcela == null || parcela.declaracao() != Declaracao.INFORMADO) {
                        var d = parcela == null ? Declaracao.AUSENTE : parcela.declaracao();
                        indefinido |= d == Declaracao.AUSENTE; p.declaracao("RECORTE_CO2", "Situação das aplicações no Talhão", "declaracao", d);
                    } else { int n = entradas(itens, etapa.id(), id, parcela.entradas(), catalogo); aplicavel |= n > 0; indefinido |= n < 0; }
                }
            } else { int n = entradas(itens, etapa.id(), null, etapa.entradas(), catalogo); aplicavel |= n > 0; indefinido |= n < 0; }
        }
        if (doc.etapas().isEmpty()) c.item("APLICACOES_CO2", "Aplicações agrícolas", "etapas", "", "Declarar aplicações ou não ocorrência", "AUSENTE",
                "A ausência de etapas não comprova ausência de aplicações.", "MANUAL", "", "Documento do Ciclo");
        return new Avaliacao(aplicavel ? "APLICAVEL" : indefinido ? "INDETERMINADA" : "NAO_APLICAVEL",
                aplicavel ? "Usa as mesmas aplicações de insumos, sem duplicar quantidades." : indefinido ? "Falta declarar as aplicações; ausência não equivale a não ocorrência."
                        : "Os registros declarados não contêm aplicação de fonte fóssil aplicável; isso não é uma emissão zero calculada.", List.copyOf(itens));
    }
    private int entradas(List<Requisito> itens, UUID etapa, UUID talhao, List<Entrada> entradas, CatalogoComposicaoFertilizantes catalogo) {
        boolean aplicavel = false, indefinido = entradas.isEmpty();
        if (entradas.isEmpty()) new Coleta(itens, "CO2_FOSSIL", "ETAPA:" + etapa, etapa, null, talhao)
                .item("ENTRADAS_CO2", "Aplicações da etapa", "declaracao", "", "Etapa declarada informada", "AUSENTE", "Informe as aplicações ou ajuste a declaração da etapa.", "MANUAL", "", "Documento do Ciclo");
        for (var entrada : entradas) {
            if (!dadosCo2.exigeMapeamentoCo2(entrada, catalogo)) continue;
            var c = new Coleta(itens, "CO2_FOSSIL", "ETAPA:" + etapa, etapa, entrada.id(), talhao);
            if (entrada.declaracao() != Declaracao.INFORMADO) {
                indefinido |= entrada.declaracao() == Declaracao.AUSENTE;
                c.declaracao("APLICACAO_CO2", "Situação da aplicação", "declaracao", entrada.declaracao()); continue;
            }
            aplicavel = true;
            c.texto("PRODUTO_CO2", "Produto da aplicação", "produto", entrada.produto(), "Identidade da aplicação compartilhada");
            c.numero("QUANTIDADE_CO2", "Quantidade da aplicação", "quantidade.valor", entrada.quantidade().valor(), entrada.quantidade().unidade(), false, null, "Quantidade única, usada por todos os cálculos consumidores", entrada.quantidade().escala());
            c.unidade("UNIDADE_CO2", "Unidade da aplicação", "quantidade.unidade", entrada.quantidade().unidade(), Set.of("kg/ha", "t/ha", "kg", "t", "L/ha", "L", "m3/ha", "m3"));
            if (Set.of("L/ha", "L", "m3/ha", "m3").contains(entrada.quantidade().unidade()))
                c.numero("DENSIDADE_CO2", "Densidade da aplicação", "mineral.densidadeKgM3", entrada.mineral() == null ? "" : entrada.mineral().densidadeKgM3(), "kg/m³", true, null, "Obrigatória para converter volume em massa");
            var manual = entrada.co2Fossil();
            if (manual != null) c.texto("FONTE_CLASSIFICACAO_CO2", "Fonte da classificação de CO₂ fóssil", "co2Fossil.fonte", manual.fonte(), "Classificação manual mantém fonte própria");
            DadosCo2FossilCiclo.Classificacao classificacao = null;
            try {
                classificacao = dadosCo2.classificar(entrada, catalogo);
                boolean corretivoSemTipo = entrada.tipo() == TipoEntrada.CORRETIVO && manual == null;
                c.item("CLASSIFICACAO_CO2", "Fonte de CO₂ fóssil da aplicação", "co2Fossil.tipo", "", "Classificação congelada ou manual explícita",
                        corretivoSemTipo ? "AUSENTE" : "DISPONIVEL", corretivoSemTipo ? "Classifique a fonte fóssil do corretivo." : "Classificação da mesma aplicação; não registre outra quantidade.",
                        classificacao == null ? "MANUAL" : classificacao.origem(), classificacao == null ? "" : classificacao.tipo(), classificacao == null ? "" : classificacao.fonte());
            } catch (ApiException erro) {
                c.item("CLASSIFICACAO_CO2", "Fonte de CO₂ fóssil da aplicação", "co2Fossil.tipo", "", "Classificação congelada ou manual explícita",
                        manual == null || vazio(manual.tipo()) ? "AUSENTE" : "INVALIDO", erro.getMessage(), "MANUAL", manual == null ? "" : manual.tipo(), manual == null ? "" : manual.fonte());
            }
            String tipo = classificacao == null ? manual == null ? "" : manual.tipo() : classificacao.tipo();
            if (Set.of("UREIA", "UAN", "UAS").contains(Objects.toString(tipo, ""))) {
                var composicao = entrada.tipo() == TipoEntrada.FERTILIZANTE_MINERAL ? catalogo.buscar(entrada.produto()).orElse(null) : null;
                if (composicao != null) c.item("COMPOSICAO_CO2", "Composição do fertilizante", "produto", "kg nutriente/kg produto", "Catálogo congelado prevalece sobre composição manual",
                        "DISPONIVEL", "Composição original compartilhada com a normalização do fertilizante.", "CATALOGO_CONGELADO",
                        "N=" + composicao.fracaoNitrogenio() + "; P₂O₅=" + composicao.fracaoP2o5() + "; K₂O=" + composicao.fracaoK2o(), composicao.fonte());
                else {
                    var m = entrada.mineral() == null ? null : entrada.mineral().composicaoManual();
                    c.numero("N_CO2", "N da composição manual", "mineral.composicaoManual.percentualN", m == null ? "" : m.percentualN(), "%", false, new BigDecimal("100"), "Composição original para normalizar o fertilizante classificado manualmente");
                    c.numero("P_CO2", "P₂O₅ da composição manual", "mineral.composicaoManual.percentualP2o5", m == null ? "" : m.percentualP2o5(), "%", false, new BigDecimal("100"), "Composição original, inclusive zero explícito");
                    c.numero("K_CO2", "K₂O da composição manual", "mineral.composicaoManual.percentualK2o", m == null ? "" : m.percentualK2o(), "%", false, new BigDecimal("100"), "Composição original, inclusive zero explícito");
                    c.texto("FONTE_COMPOSICAO_CO2", "Fonte da composição", "mineral.composicaoManual.fonte", m == null ? "" : m.fonte(), "Fonte da composição separada da fonte de classificação");
                }
                if (composicao != null && entrada.mineral() != null && entrada.mineral().composicaoManual() != null) {
                    var m = entrada.mineral().composicaoManual();
                    if (!vazio(m.percentualN())) c.numero("N_MANUAL_PRESERVADO_CO2", "N manual preservado", "mineral.composicaoManual.percentualN", m.percentualN(), "%", false, null, "O adaptador lê o valor salvo antes de aplicar a precedência do catálogo");
                    if (!vazio(m.percentualP2o5())) c.numero("P_MANUAL_PRESERVADO_CO2", "P₂O₅ manual preservado", "mineral.composicaoManual.percentualP2o5", m.percentualP2o5(), "%", false, null, "O catálogo continua sendo a composição efetiva");
                    if (!vazio(m.percentualK2o())) c.numero("K_MANUAL_PRESERVADO_CO2", "K₂O manual preservado", "mineral.composicaoManual.percentualK2o", m.percentualK2o(), "%", false, null, "O catálogo continua sendo a composição efetiva");
                }
            }
        }
        return aplicavel ? 1 : indefinido ? -1 : 0;
    }
    private static boolean vazio(String s) { return s == null || s.isBlank(); }
    private static boolean positivo(BigDecimal n) { return n != null && n.signum() > 0; }
    private static class Coleta {
        final List<Requisito> itens; final String motor, secao; final UUID etapa, entrada, talhao;
        Coleta(List<Requisito> itens, String motor, String secao, UUID etapa, UUID entrada, UUID talhao) {
            this.itens = itens; this.motor = motor; this.secao = secao; this.etapa = etapa; this.entrada = entrada; this.talhao = talhao;
        }
        void item(String codigo, String rotulo, String campo, String unidade, String condicao, String situacao, String motivo, String tipo, String valor, String fonte) {
            List<String> consumidores = Set.of("BASE_PRODUCAO", "FONTE_BASE_PRODUCAO", "MATERIA_SECA_MANUAL", "MATERIA_SECA_EFETIVA", "FONTE_MATERIA_SECA").contains(codigo)
                    ? List.of("CARBON_UPTAKE", "NITRATE_LEACHING", "N2O_AR") : List.of(motor);
            itens.add(new Requisito(motor + ":" + codigo + ":" + Objects.toString(etapa, "ciclo") + ":" + Objects.toString(entrada, "bloco") + ":" + Objects.toString(talhao, "consolidado"),
                    codigo, rotulo, "LUC_BRLUC".equals(motor) ? "Aplicar a taxa externa anual à área e produção do mesmo Ciclo." : "CO2_FOSSIL".equals(motor) ? "Preparar a mesma aplicação para CO₂ fóssil." : "Preparar a remoção de carbono pela produção fresca.",
                    unidade, talhao == null ? "Ciclo" : "Talhão", "LUC_BRLUC".equals(motor) ? "Anual; sem rateio pelos dias" : "Ciclo", condicao, situacao, motivo,
                    new Origem(tipo, Objects.toString(valor, ""), Objects.toString(fonte, "")), consumidores, new Destino(secao, campo, etapa, entrada, talhao)));
        }
        void texto(String codigo, String rotulo, String campo, String valor, String condicao) {
            item(codigo, rotulo, campo, "", condicao, vazio(valor) ? "AUSENTE" : "DISPONIVEL", vazio(valor) ? "Informe este dado e preserve sua origem." : "Informado no Documento.", "MANUAL", valor, "Documento do Ciclo");
        }
        void declaracao(String codigo, String rotulo, String campo, Declaracao valor) {
            item(codigo, rotulo, campo, "", "Não ocorrência exige declaração explícita", valor == Declaracao.NAO_OCORREU ? "NAO_OCORREU" : "AUSENTE", "Declare o que ocorreu neste registro; ausência não equivale a zero.", "MANUAL", valor == null ? "" : valor.name(), "Documento do Ciclo");
        }
        BigDecimal numero(String codigo, String rotulo, String campo, String valor, String unidade, boolean positivo, BigDecimal maximo, String condicao) {
            return numero(codigo, rotulo, campo, valor, unidade, positivo, maximo, condicao, null);
        }
        BigDecimal numero(String codigo, String rotulo, String campo, String valor, String unidade, boolean positivo, BigDecimal maximo, String condicao, Integer escala) {
            BigDecimal numero = null; String erro = "Informe um decimal válido" + (positivo ? " maior que zero." : " não negativo.");
            if (!vazio(valor)) try {
                numero = AdaptadorCarbonoComum.decimal(valor, campo);
                if (positivo && numero.signum() <= 0 || maximo != null && numero.compareTo(maximo) > 0) numero = null;
                if (numero != null && escala != null && numero.scale() > escala) { numero = null; erro = "Confira as casas decimais da quantidade; a escala declarada permite até " + escala + "."; }
            } catch (ApiException | IllegalArgumentException e) { erro = e.getMessage(); }
            item(codigo, rotulo, campo, unidade, condicao, vazio(valor) ? "AUSENTE" : numero == null ? "INVALIDO" : "DISPONIVEL", numero == null ? erro : "Valor explícito; zero preservado quando permitido.", "MANUAL", valor, "Documento do Ciclo");
            return numero;
        }
        BigDecimal fracao(String codigo, String rotulo, String campo, Medida medida) {
            if (medida == null || vazio(medida.valor())) {
                item(codigo, rotulo, campo, medida == null ? "fração" : medida.unidade(), "Manual opcional; referência ou padrão permitido permanece aplicável", "DISPENSADO", "Nenhum valor manual efetivo; conferir a referência abaixo.", "MANUAL", medida == null ? "" : medida.valor(), "Documento do Ciclo"); return null;
            }
            try {
                var valor = AdaptadorCarbonoComum.fracao(medida, campo);
                item(codigo, rotulo, campo, medida.unidade(), "Valor positivo exige fonte; zero usa a referência existente", "DISPONIVEL", "Valor original preservado, inclusive zero.", "MANUAL", medida.valor(), "Documento do Ciclo"); return valor;
            } catch (ApiException | IllegalArgumentException erro) {
                item(codigo, rotulo, campo, medida.unidade(), "Fração entre zero e um ou percentual entre zero e cem", "INVALIDO", erro.getMessage(), "MANUAL", medida.valor(), "Documento do Ciclo"); return null;
            }
        }
        void unidade(String codigo, String rotulo, String campo, String valor, Set<String> permitidas) {
            item(codigo, rotulo, campo, Objects.toString(valor, ""), "Unidade admitida pelo adaptador", valor != null && permitidas.contains(valor) ? "DISPONIVEL" : "INVALIDO", "Unidades permitidas: " + String.join(", ", new TreeSet<>(permitidas)) + ".", "MANUAL", valor, "Documento do Ciclo");
        }
    }
}
