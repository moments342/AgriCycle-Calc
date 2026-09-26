package com.agricycle.p03.trabalho;

import com.agricycle.p03.emissoes.amonia.*;
import com.agricycle.p03.fertilizantes.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;
import static com.agricycle.p03.trabalho.RequisitosCalculo.*;

/** Regras de preenchimento compartilhadas pela leitura e pela preparação de Amônia. */
@Component
class RequisitosAmoniaCiclo {
    private final ObjectMapper json;
    RequisitosAmoniaCiclo(ObjectMapper json) { this.json = json; }
    record Avaliacao(String aplicabilidade, String motivo, List<Requisito> requisitos) {
        boolean suficiente() { return requisitos.stream().noneMatch(Requisito::pendente); }
        void exigir() {
            requisitos.stream().filter(Requisito::pendente).findFirst().ifPresent(r -> { throw AdaptadorAmoniaCiclo.invalido(r.rotulo() + ": " + r.motivo()); });
        }
    }
    record Ph(String valor, String tipo, String fonte, boolean manual) { }

    CatalogoComposicaoFertilizantes catalogo(InventariosService.Revisao revisao) {
        return new CatalogoComposicaoFertilizantes(json.convertValue(revisao.contexto().path("catalogos").path("fertilizantes").path("dados"), new TypeReference<List<ComposicaoFertilizante>>() { }));
    }

    Ph ph(Etapa etapa, JsonNode soloTalhao, InventariosService.Revisao revisao) {
        boolean bloco = etapa.solo() != null;
        boolean territorial = !bloco && soloTalhao != null && soloTalhao.hasNonNull("ph");
        JsonNode ajuste = bloco ? json.valueToTree(etapa.solo()) : territorial ? soloTalhao : revisao.contexto().path("solo");
        boolean manual = ajuste.hasNonNull("ph");
        return new Ph(manual ? ajuste.path("ph").asText("") : revisao.contexto().path("fatoresRegionais").path("soilPh").asText(""),
                manual ? bloco ? "AJUSTE_BLOCO" : territorial ? "AJUSTE_TALHAO" : "AJUSTE_REVISAO" : "REGIONAL_CONGELADO",
                manual ? ajuste.path("fonte").asText("") : revisao.contexto().path("origemFatores").asText(""), manual);
    }

    Avaliacao avaliar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        List<Requisito> itens = new ArrayList<>();
        var perfil = new Coleta(itens, null, null, null);
        perfil.numero("AREA", "Área do Ciclo", "area", documento.area().valor(), "ha", true, null, "Integra a emissão por hectare uma única vez.");
        var producao = documento.producaoTotal();
        boolean distribuida = documento.producaoTerritorial() != null && documento.producaoTerritorial().modo() == ModoFonte.DISTRIBUIDA;
        if (distribuida) {
            perfil.adicionar("PRODUCAO", "Produção colhida", "producao", producao.unidade(), "Soma das parcelas; cada parcela mantém seus limites de entrada",
                    vazio(producao.valor()) ? "AUSENTE" : "DISPONIVEL", "Produção derivada dos Talhões; a soma não recebe o limite de uma única entrada.", origem("DERIVADA", producao.valor(), "Parcelas de produção do Ciclo"));
            for (var talhao : documento.talhaoIds()) {
                var c = new Coleta(itens, null, null, talhao);
                var parcela = documento.producaoTerritorial().parcelas().stream().filter(p -> talhao.equals(p.talhaoId())).findFirst().orElse(null);
                if (parcela == null || parcela.declaracao() == Declaracao.AUSENTE)
                    c.adicionar("DECLARACAO_PRODUCAO", "Situação da produção no Talhão", "declaracaoProducao", "", "Cada Talhão participante precisa de uma declaração",
                            "AUSENTE", "Informe a produção ou declare que não ocorreu colheita neste Talhão.", origem("MANUAL", "", "Documento do Ciclo"));
                else if (parcela.declaracao() == Declaracao.INFORMADO)
                    c.numero("PRODUCAO_TALHAO", "Produção colhida no Talhão", "producao", parcela.quantidade().valor(), parcela.quantidade().unidade(), true, null, "Parcela informada; normaliza o resultado deste Talhão.");
                else c.adicionar("DECLARACAO_PRODUCAO", "Situação da produção no Talhão", "declaracaoProducao", "", "Não houve colheita declarada",
                            "NAO_OCORREU", "O recorte mantém indicadores por área, sem inventar produção.", origem("MANUAL", "Não ocorreu", "Documento do Ciclo"));
            }
        }
        else perfil.numero("PRODUCAO", "Produção colhida", "producao", producao.valor(), producao.unidade(), true, null, "Normaliza o resultado pela produção do mesmo Ciclo.");
        var area = numero(documento.area().valor(), true, null, 6);
        var limite = numero(revisao.contexto().path("fazenda").path("areaProdutiva").asText(), true, null, 18);
        if (area != null && limite != null && area.compareTo(limite) > 0)
            perfil.adicionar("LIMITE_AREA", "Área do Ciclo", "area", "ha", "Área produtiva da Revisão", "INVALIDO", "A área do Ciclo supera a área produtiva da Revisão.", origem("MANUAL", documento.area().valor(), "Documento do Ciclo"));
        boolean aplicavel = false, indefinido = documento.etapas().isEmpty();
        var catalogo = catalogo(revisao);
        for (var etapa : documento.etapas()) {
            if (etapa.declaracao() == Declaracao.AUSENTE) indefinido = true;
            if (etapa.declaracao() != Declaracao.INFORMADO) continue;
            if (etapa.fonte().modo() == ModoFonte.DISTRIBUIDA) {
                if (etapa.recortes() == null || etapa.recortes().isEmpty()) indefinido = true;
                for (var recorte : etapa.recortes() == null ? List.<RecorteEtapa>of() : etapa.recortes()) {
                    if (recorte.declaracao() == Declaracao.AUSENTE) indefinido = true;
                    if (recorte.declaracao() != Declaracao.INFORMADO) continue;
                    var solo = java.util.stream.StreamSupport.stream(revisao.contexto().path("talhoes").spliterator(), false)
                            .filter(t -> t.path("id").asText().equals(recorte.talhaoId().toString())).map(t -> t.path("solo")).findFirst().orElse(null);
                    aplicavel |= aplicacoes(itens, etapa, recorte.talhaoId(), recorte.entradas(), solo, revisao, catalogo);
                    indefinido |= recorte.entradas().isEmpty() || recorte.entradas().stream().anyMatch(e -> e.declaracao() == Declaracao.AUSENTE);
                }
            } else {
                aplicavel |= aplicacoes(itens, etapa, null, etapa.entradas(), null, revisao, catalogo);
                indefinido |= etapa.entradas().isEmpty() || etapa.entradas().stream().anyMatch(e -> e.declaracao() == Declaracao.AUSENTE);
            }
        }
        if (!aplicavel) perfil.adicionar("APLICACOES", "Aplicações agrícolas", "etapas", "", "Minerais, esterco ou vinhaça", indefinido ? "AUSENTE" : "NAO_OCORREU",
                indefinido ? "Informe as aplicações ou declare o que não ocorreu." : "As etapas declaradas não contêm aplicação informada de mineral, esterco ou vinhaça.", origem("MANUAL", "", "Documento do Ciclo"));
        // A mesma validade agrícola já exigida pela preparação continua autoritativa.
        for (var pendencia : documento.pendencias(revisao)) {
            var destino = destinoAgricola(documento, pendencia);
            String id = "AGRICOLA:" + pendencia.campo() + ":" + Integer.toUnsignedString(pendencia.mensagem().hashCode());
            itens.add(new Requisito(id, "VALIDADE_AGRICOLA", "Preenchimento agrícola", "Conferir a validade já exigida na conclusão.", "", "Ciclo", "Ciclo",
                    "Preparação do Ciclo", "INVALIDO", pendencia.mensagem(), origem("MANUAL", "", "Documento do Ciclo"), MotorCiclo.codigos(), destino));
        }
        String aplicabilidade = aplicavel ? "APLICAVEL" : indefinido ? "INDETERMINADA" : "NAO_APLICAVEL";
        return new Avaliacao(aplicabilidade, aplicavel ? "Há aplicação informada de mineral, esterco ou vinhaça."
                : indefinido ? "A ausência de dados não declara ausência de aplicação." : "Nenhuma aplicação de Amônia nas etapas declaradas; isso não representa emissão zero.", List.copyOf(itens));
    }

    private boolean aplicacoes(List<Requisito> itens, Etapa etapa, UUID talhao, List<Entrada> entradas, JsonNode solo,
            InventariosService.Revisao revisao, CatalogoComposicaoFertilizantes catalogo) {
        boolean aplicavel = false, minerais = false;
        for (var entrada : entradas) {
            if (entrada.declaracao() != Declaracao.INFORMADO || !Set.of(TipoEntrada.FERTILIZANTE_MINERAL, TipoEntrada.FERTILIZANTE_ORGANICO, TipoEntrada.VINHACA).contains(entrada.tipo())) continue;
            aplicavel = true;
            var c = new Coleta(itens, etapa.id(), entrada.id(), talhao, entrada.tipo());
            c.texto("PRODUTO", "Produto aplicado", "produto", entrada.produto(), "Identifica a aplicação e sua composição.");
            c.numero("DOSE", "Quantidade aplicada", "quantidade.valor", entrada.quantidade().valor(), entrada.quantidade().unidade(), false, null, "Quantidade por hectare do mesmo recorte; zero informado é permitido.");
            if (entrada.tipo() == TipoEntrada.FERTILIZANTE_MINERAL) {
                minerais = true;
                mineral(c, entrada, catalogo);
            } else if (entrada.tipo() == TipoEntrada.FERTILIZANTE_ORGANICO) esterco(c, entrada);
            else vinhaca(c, entrada);
        }
        if (minerais) {
            var c = new Coleta(itens, etapa.id(), null, talhao);
            c.escolha("CLIMA", "Condição climática", "condicaoClimatica", revisao.contexto().path("condicaoClimatica").asText(""), CondicaoClimatica.class,
                    "Confirmação explícita na Revisão; não é inferida da ecozona.", "CONTEXTO_REVISAO");
            var ph = ph(etapa, solo, revisao);
            c.adicionar("PH", "pH do solo", "ph", "pH", "Mineral: etapa > Talhão distribuído > Revisão > regional",
                    vazio(ph.valor()) ? "AUSENTE" : numero(ph.valor(), false, new BigDecimal("14"), ph.manual() ? 6 : 18) == null ? "INVALIDO" : "DISPONIVEL",
                    vazio(ph.valor()) ? "Informe pH e fonte no contexto." : "Usa a referência de maior precedência, sem redigitação.", origem(ph.tipo(), ph.valor(), ph.fonte()));
            if (ph.manual()) c.adicionar("FONTE_PH", "Fonte do pH", "solo.fonte", "", "Ajuste de pH informado explicitamente", vazio(ph.fonte()) ? "AUSENTE" : "DISPONIVEL",
                    vazio(ph.fonte()) ? "Informe de onde veio o pH." : "Fonte do ajuste preservada.", origem(ph.tipo(), ph.fonte(), ph.fonte()));
        }
        return aplicavel;
    }

    private void mineral(Coleta c, Entrada entrada, CatalogoComposicaoFertilizantes catalogo) {
        var mineral = entrada.mineral();
        c.unidade(entrada.quantidade().unidade(), Set.of("kg/ha", "L/ha"));
        c.escolha("GRUPO_MINERAL", "Grupo do fertilizante", "mineral.grupo", mineral == null ? null : mineral.grupo(), GrupoFertilizante.class,
                "Seleciona o fator de volatilização, separado da composição.", "MANUAL");
        c.densidade("DENSIDADE_MINERAL", "Densidade do fertilizante", "mineral.densidadeKgM3", mineral == null ? null : mineral.densidadeKgM3(),
                "L/ha".equals(entrada.quantidade().unidade()), "Obrigatória em L/ha; converte volume em massa.");
        var conhecida = catalogo.buscar(entrada.produto());
        if (conhecida.isPresent()) {
            var f = conhecida.get();
            c.adicionar("COMPOSICAO", "Composição do fertilizante", "produto", "kg nutriente/kg produto", "Produto reconhecido no catálogo congelado", "DISPONIVEL",
                    "O N do catálogo prevalece sobre a composição manual. P₂O₅ e K₂O acompanham a normalização compartilhada.", origem("CATALOGO_CONGELADO", "N " + f.fracaoNitrogenio() + "; P₂O₅ " + f.fracaoP2o5() + "; K₂O " + f.fracaoK2o(), f.fonte()));
        } else {
            var m = mineral == null ? null : mineral.composicaoManual();
            c.numero("N_MANUAL", "N (%)", "mineral.composicaoManual.percentualN", m == null ? null : m.percentualN(), "%", false, new BigDecimal("100"), "Produto fora do catálogo; N alimenta Amônia.");
            c.numero("P_MANUAL", "P₂O₅ (%)", "mineral.composicaoManual.percentualP2o5", m == null ? null : m.percentualP2o5(), "%", false, new BigDecimal("100"), "Produto fora do catálogo; composição NPK completa do normalizador compartilhado.");
            c.numero("K_MANUAL", "K₂O (%)", "mineral.composicaoManual.percentualK2o", m == null ? null : m.percentualK2o(), "%", false, new BigDecimal("100"), "Produto fora do catálogo; composição NPK completa do normalizador compartilhado.");
            c.texto("FONTE_COMPOSICAO", "Fonte da composição", "mineral.composicaoManual.fonte", m == null ? null : m.fonte(), "Rastreia os teores manuais.");
        }
    }

    private void esterco(Coleta c, Entrada entrada) {
        var e = entrada.esterco();
        c.unidade(entrada.quantidade().unidade(), Set.of("kg/ha", "t/ha", "L/ha", "m3/ha"));
        c.escolha("GRUPO_ANIMAL", "Grupo animal", "esterco.grupoAnimal", e == null ? null : e.grupoAnimal(), GrupoAnimal.class, "Seleciona a referência de TAN por grupo animal.", "MANUAL");
        c.escolha("TIPO_ESTERCO", "Tipo de esterco", "esterco.tipo", e == null ? null : e.tipo(), TipoManure.class, "Seleciona a referência de TAN e a base massa/volume; combinações são verificadas pelo motor.", "MANUAL");
        boolean liquido = e != null && Set.of("LIQUID_MANURE", "LOW_EXCREMENT_LIQUID_MANURE").contains(Objects.toString(e.tipo(), ""));
        c.densidade("DENSIDADE_ESTERCO", "Densidade do esterco", "esterco.densidadeKgM3", e == null ? null : e.densidadeKgM3(),
                liquido || Set.of("L/ha", "m3/ha").contains(entrada.quantidade().unidade()), "Obrigatória em volume ou para esterco líquido, mesmo informado em massa.");
        c.numero("SAZONAL", "Fator sazonal", "esterco.fatorSazonalPercentual", e == null ? null : e.fatorSazonalPercentual(), "%", false, new BigDecimal("100"), "Informado explicitamente; datas não substituem este fator.");
        c.adicionar("TAN_ESTERCO", "Referência de TAN", "esterco.tipo", liquido ? "kg TAN-N/m³" : "kg TAN-N/t", "Grupo e tipo de esterco válidos; não utiliza o teor de N total do esterco",
                "REFERENCIA", "O motor utiliza a tabela AGRAMMON; mantém a verificação de combinações admitidas.", origem("REFERENCIA_MODELO", "", "AGRAMMON; Amônia " + MotorCiclo.AMONIA.versaoMotor()));
    }

    private void vinhaca(Coleta c, Entrada entrada) {
        var v = entrada.vinhaca();
        c.unidade(entrada.quantidade().unidade(), Set.of("m3/ha", "L/ha", "mm"));
        String origem = v == null ? null : v.origemTeorN();
        boolean padrao = "PADRAO_BR".equals(origem), manual = "MANUAL".equals(origem);
        c.adicionar("ORIGEM_N_VINHACA", "Origem do teor de N", "vinhaca.origemTeorN", "", "Escolha explícita entre padrão brasileiro e teor manual", vazio(origem) ? "AUSENTE" : padrao || manual ? "DISPONIVEL" : "INVALIDO",
                "Selecione a origem do teor de nitrogênio da vinhaça.", origem("MANUAL", origem, "Documento do Ciclo"));
        if (padrao) {
            c.adicionar("N_VINHACA", "Teor de N da vinhaça", "vinhaca.origemTeorN", "kg N/m³", "Padrão brasileiro explicitamente selecionado",
                    vazio(v.nitrogenioTotalKgNM3()) ? "DISPONIVEL" : "INVALIDO", vazio(v.nitrogenioTotalKgNM3()) ? "Referência prevista pelo modelo; não exige redigitação." : "Há um teor manual junto ao padrão. Confira a origem e preserve o valor na opção correta.",
                    origem("PADRAO_MODELO", "0.38", "Referência brasileira de vinhaça; Amônia " + MotorCiclo.AMONIA.versaoMotor()));
        } else if (manual) {
            c.numero("N_VINHACA", "Teor de N da vinhaça", "vinhaca.nitrogenioTotalKgNM3", v.nitrogenioTotalKgNM3(), "kg N/m³", false, null, "Teor manual; zero é válido e não aciona o padrão.");
            c.texto("FONTE_N_VINHACA", "Fonte do teor de N", "vinhaca.fonte", v.fonte(), "Rastreia o teor manual da vinhaça.");
        }
    }

    private static boolean vazio(String valor) { return valor == null || valor.isBlank(); }
    private static Origem origem(String tipo, String valor, String fonte) { return new Origem(tipo, Objects.toString(valor, ""), Objects.toString(fonte, "")); }
    private static BigDecimal numero(String valor, boolean positivo, BigDecimal maximo, int escala) {
        if (valor == null || !valor.matches("\\d+(\\.\\d+)?")) return null;
        var n = new BigDecimal(valor);
        return n.scale() > escala || n.precision() - n.scale() > 18 || (positivo && n.signum() <= 0) || (maximo != null && n.compareTo(maximo) > 0) ? null : n;
    }
    private static Destino destinoAgricola(DocumentoAgricola doc, Pendencia pendencia) {
        String campo = pendencia.campo();
        String campoEntrada = pendencia.mensagem().startsWith("Confira o número:") ? "quantidade.valor"
                : pendencia.mensagem().equals("Declare o que ocorreu nesta entrada.") || pendencia.mensagem().equals("Confira o valor preenchido junto à declaração da entrada.") ? "declaracao" : "produto";
        for (var etapa : doc.etapas()) {
            if (campo.startsWith("etapa:" + etapa.id())) {
                UUID talhao = null;
                if (campo.contains("/talhao:")) talhao = UUID.fromString(campo.substring(campo.indexOf("/talhao:") + 8));
                String alvo = pendencia.mensagem().contains("pH") ? pendencia.mensagem().contains("de onde") ? "solo.fonte" : "ph" : "declaracao";
                return new Destino("ETAPA:" + etapa.id(), alvo, etapa.id(), null, talhao);
            }
            for (var e : etapa.entradas()) if (campo.startsWith("entrada:" + e.id())) return new Destino("ETAPA:" + etapa.id(), campoEntrada, etapa.id(), e.id(), null);
            for (var r : etapa.recortes() == null ? List.<RecorteEtapa>of() : etapa.recortes())
                for (var e : r.entradas()) if (campo.startsWith("entrada:" + e.id())) return new Destino("ETAPA:" + etapa.id(), campoEntrada, etapa.id(), e.id(), r.talhaoId());
        }
        String secao = campo.startsWith("queima") ? "QUEIMA" : campo.startsWith("operacoes") ? "OPERACOES" : campo.startsWith("residuosSolidos") ? "RESIDUOS" : "etapas".equals(campo) ? "ETAPAS" : "CULTURA";
        return new Destino(secao, campo, null, null, null);
    }

    private static class Coleta {
        private final List<Requisito> itens;
        private final UUID etapa, entrada, talhao;
        private final TipoEntrada tipo;
        Coleta(List<Requisito> itens, UUID etapa, UUID entrada, UUID talhao) { this(itens, etapa, entrada, talhao, null); }
        Coleta(List<Requisito> itens, UUID etapa, UUID entrada, UUID talhao, TipoEntrada tipo) {
            this.itens = itens; this.etapa = etapa; this.entrada = entrada; this.talhao = talhao; this.tipo = tipo;
        }
        void texto(String codigo, String rotulo, String campo, String valor, String finalidade) {
            adicionar(codigo, rotulo, campo, "", finalidade, vazio(valor) ? "AUSENTE" : "DISPONIVEL", vazio(valor) ? "Informe este dado." : "Informado no Documento.", origem("MANUAL", valor, "Documento do Ciclo"));
        }
        void numero(String codigo, String rotulo, String campo, String valor, String unidade, boolean positivo, BigDecimal maximo, String condicao) {
            String situacao = vazio(valor) ? "AUSENTE" : RequisitosAmoniaCiclo.numero(valor, positivo, maximo, "producao".equals(campo) ? 9 : 6) == null ? "INVALIDO" : "DISPONIVEL";
            adicionar(codigo, rotulo, campo, unidade, condicao, situacao, "DISPONIVEL".equals(situacao) ? "Valor informado, inclusive zero quando permitido."
                    : "Informe um decimal " + (positivo ? "maior que zero" : "não negativo") + " com até seis casas" + (maximo == null ? "." : " e até " + maximo + "."), origem("MANUAL", valor, "Documento do Ciclo"));
        }
        void densidade(String codigo, String rotulo, String campo, String valor, boolean obrigatoria, String condicao) {
            if (obrigatoria || !vazio(valor)) numero(codigo, rotulo, campo, valor, "kg/m³", obrigatoria, null, condicao);
            else adicionar(codigo, rotulo, campo, "kg/m³", condicao, "DISPENSADO", "Não necessária para a unidade e o tipo informados.", origem("MANUAL", "", ""));
        }
        <E extends Enum<E>> void escolha(String codigo, String rotulo, String campo, String valor, Class<E> tipo, String condicao, String origem) {
            boolean valida = Arrays.stream(tipo.getEnumConstants()).anyMatch(v -> v.name().equals(valor));
            adicionar(codigo, rotulo, campo, "", condicao, vazio(valor) ? "AUSENTE" : valida ? "DISPONIVEL" : "INVALIDO",
                    valida ? "Opção confirmada." : "Selecione uma das opções disponíveis.", origem(origem, valor, "CONTEXTO_REVISAO".equals(origem) ? "Confirmação do Assistente na Revisão" : "Documento do Ciclo"));
        }
        void unidade(String unidade, Set<String> permitidas) {
            adicionar("UNIDADE", "Unidade da aplicação", "quantidade.unidade", unidade, "Unidade admitida para o tipo de aplicação", permitidas.contains(unidade) ? "DISPONIVEL" : "INVALIDO",
                    "Unidades: " + String.join(", ", new TreeSet<>(permitidas)) + ".", origem("MANUAL", unidade, "Documento do Ciclo"));
        }
        private List<String> consumidoresDoRequisito(String codigo) {
            if (Set.of("AREA", "LIMITE_AREA", "PRODUCAO", "PRODUCAO_TALHAO", "DECLARACAO_PRODUCAO").contains(codigo)) return MotorCiclo.codigos();
            var consumidores = new LinkedHashSet<MotorCiclo>(List.of(MotorCiclo.AMONIA, MotorCiclo.NO2, MotorCiclo.N2O_AR));
            if (Set.of("PRODUTO", "DOSE", "UNIDADE", "COMPOSICAO", "N_MANUAL", "P_MANUAL", "K_MANUAL", "FONTE_COMPOSICAO", "DENSIDADE_MINERAL", "DENSIDADE_ESTERCO", "ORIGEM_N_VINHACA", "N_VINHACA", "FONTE_N_VINHACA").contains(codigo)) consumidores.add(MotorCiclo.NITRATE_LEACHING);
            if (Set.of("PRODUTO", "DOSE", "UNIDADE", "COMPOSICAO", "N_MANUAL", "P_MANUAL", "K_MANUAL", "FONTE_COMPOSICAO", "DENSIDADE_MINERAL", "DENSIDADE_ESTERCO").contains(codigo)) {
                consumidores.add(MotorCiclo.METAIS_PESADOS);
                if (tipo == TipoEntrada.FERTILIZANTE_MINERAL) consumidores.add(MotorCiclo.CO2_FOSSIL);
            }
            return consumidores.stream().map(Enum::name).toList();
        }
        void adicionar(String codigo, String rotulo, String campo, String unidade, String condicao, String situacao, String motivo, Origem origem) {
            String secao = "condicaoClimatica".equals(campo) || (("ph".equals(campo) || "solo.fonte".equals(campo)) && "DISPONIVEL".equals(situacao) && !"AJUSTE_BLOCO".equals(origem.tipo())) ? "CONTEXTO"
                    : etapa != null ? "ETAPA:" + etapa : "etapas".equals(campo) ? "ETAPAS" : "CULTURA";
            String id = codigo + ":" + Objects.toString(etapa, "ciclo") + ":" + Objects.toString(talhao, "consolidado") + ":" + Objects.toString(entrada, "bloco");
            itens.add(new Requisito(id, codigo, rotulo, condicao, unidade, talhao == null ? "Ciclo consolidado" : "Talhão", "Ciclo", condicao, situacao, motivo, origem,
                    consumidoresDoRequisito(codigo), new Destino(secao, "CONTEXTO".equals(secao) && "solo.fonte".equals(campo) ? "ph" : campo, etapa, entrada, talhao)));
        }
    }
}
