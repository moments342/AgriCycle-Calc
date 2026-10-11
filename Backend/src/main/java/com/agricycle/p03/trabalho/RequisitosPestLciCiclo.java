package com.agricycle.p03.trabalho;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;
import static com.agricycle.p03.trabalho.RequisitosCalculo.*;

/** Orienta a entrada externa do executor manual de Ciclos, sem executar projeções. */
@Component
class RequisitosPestLciCiclo {
    record Avaliacao(String aplicabilidade, String motivo, List<Requisito> requisitos) {
        boolean suficiente() { return requisitos.stream().noneMatch(Requisito::pendente); }
    }
    Avaliacao avaliar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        var itens = new ArrayList<Requisito>();
        var etapas = documento.etapas().stream().filter(e -> e.tipo() == TipoEtapa.DEFENSIVOS || possuiDefensivo(e.entradas())
                || e.recortes() != null && e.recortes().stream().anyMatch(r -> possuiDefensivo(r.entradas()))).toList();
        if (etapas.isEmpty()) adicionar(itens, null, null, null, "PEST_DECLARACAO", "Situação dos defensivos", "etapas", "", "AUSENTE", "",
                "Declare as aplicações ou a não ocorrência. Ausência de registro não significa zero nem não ocorrência.", "MANUAL", "Documento do Ciclo", "ETAPAS", "Para determinar a aplicação de PestLCI");
        boolean informado = false;
        for (var etapa : etapas) {
            if (etapa.declaracao() == Declaracao.AUSENTE || etapa.declaracao() == null) {
                adicionar(itens, etapa.id(), null, null, "PEST_DECLARACAO", "Situação dos defensivos", "declaracao", "", "AUSENTE", "",
                        "Declare a situação desta etapa antes de avaliar as aplicações.", "MANUAL", "Documento do Ciclo", null, "Para determinar as aplicações");
                continue;
            }
            if (etapa.declaracao() == Declaracao.NAO_OCORREU) continue;
            informado = true;
            if (etapa.fonte().modo() == ModoFonte.CONSOLIDADA) avaliarEntradas(itens, documento, etapa, null, etapa.declaracao(), etapa.entradas());
            else for (var recorte : etapa.recortes() == null ? List.<RecorteEtapa>of() : etapa.recortes())
                avaliarEntradas(itens, documento, etapa, recorte.talhaoId(), recorte.declaracao(), recorte.entradas());
            if (etapa.fonte().modo() == ModoFonte.DISTRIBUIDA && (etapa.recortes() == null || etapa.recortes().isEmpty()))
                adicionar(itens, etapa.id(), null, null, "PEST_COBERTURA", "Cobertura dos Talhões", "fonte", "", "AUSENTE", "",
                        "Informe as aplicações ou a não ocorrência em cada Talhão participante.", "MANUAL", "Documento do Ciclo", null, "Etapa distribuída");
        }
        // A validade agrícola já usada na conclusão permanece autoritativa, inclusive cobertura e contradições.
        var pendenciasAgricolas = documento.pendencias(revisao);
        for (var p : pendenciasAgricolas) for (var etapa : etapas) {
            if (p.campo().startsWith("etapa:" + etapa.id()))
                adicionar(itens, etapa.id(), null, null, "PEST_COHERENCIA_" + Integer.toUnsignedString(p.mensagem().hashCode()), "Coerência da etapa", "declaracao", "", "INVALIDO", "",
                        p.mensagem(), "MANUAL", "Documento do Ciclo", null, "Cobertura e situação agrícola da etapa");
            coerenciaEntradas(itens, etapa, null, etapa.entradas(), p);
            if (etapa.recortes() != null) for (var recorte : etapa.recortes())
                coerenciaEntradas(itens, etapa, recorte.talhaoId(), recorte.entradas(), p);
        }
        boolean registros = itens.stream().anyMatch(r -> r.codigo().equals("PEST_SUBSTANCIA"));
        if (registros) for (var p : pendenciasAgricolas) if (List.of("area", "areasTalhoes").contains(p.campo()))
            adicionar(itens, null, null, null, "PEST_COHERENCIA_AREA_" + Integer.toUnsignedString(p.mensagem().hashCode()), "Coerência da área compartilhada", p.campo(), "ha", "INVALIDO", "",
                    p.mensagem(), "MANUAL", "Perfil produtivo", "CULTURA", "Para projetar as aplicações no território informado");
        if (registros) for (var fator : PreparacaoPestLciCiclo.fatores(revisao.contexto()))
            adicionar(itens, null, null, null, "PEST_FATOR_" + fator.chave(), fator.nome(), "fatoresRegionais", "fração", fator.situacao(), fator.valor(), fator.motivo(),
                    "REGIONAL_CONGELADO", "Região preservada na Revisão · O/P/Q (índices 14/15/16) · ADR 0028", "CONTEXTO", "Para repartir o resultado externo fora do campo");
        boolean naoOcorreu = !etapas.isEmpty() && etapas.stream().allMatch(this::naoOcorrenciaDeclarada) && itens.stream().noneMatch(Requisito::pendente);
        return new Avaliacao(naoOcorreu ? "NAO_APLICAVEL" : informado ? "APLICAVEL" : "INDETERMINADA",
                naoOcorreu ? "Não ocorrência declarada; nenhum resultado zero é inventado."
                        : "Resultados externos manuais em kg/ha. Inicial e secundário não são somados; produto e dose são metadados. Fonte, CAS e versão documentam a origem, sem criar nova exigência agrícola.", List.copyOf(itens));
    }
    private boolean naoOcorrenciaDeclarada(Etapa etapa) {
        if (etapa.declaracao() == Declaracao.NAO_OCORREU) return true;
        if (etapa.declaracao() != Declaracao.INFORMADO) return false;
        if (etapa.fonte().modo() == ModoFonte.CONSOLIDADA) return entradasNaoOcorreram(etapa.entradas());
        return etapa.recortes() != null && !etapa.recortes().isEmpty() && etapa.recortes().stream().allMatch(r ->
                r.declaracao() == Declaracao.NAO_OCORREU || r.declaracao() == Declaracao.INFORMADO && entradasNaoOcorreram(r.entradas()));
    }
    private boolean entradasNaoOcorreram(List<Entrada> entradas) {
        var defensivos = entradas.stream().filter(e -> e.tipo() == TipoEntrada.DEFENSIVO).toList();
        return !defensivos.isEmpty() && defensivos.stream().allMatch(e -> e.declaracao() == Declaracao.NAO_OCORREU);
    }
    private void coerenciaEntradas(List<Requisito> itens, Etapa etapa, UUID talhao, List<Entrada> entradas, Pendencia pendencia) {
        for (var entrada : entradas) if (entrada.tipo() == TipoEntrada.DEFENSIVO && pendencia.campo().equals("entrada:" + entrada.id()))
            adicionar(itens, etapa.id(), entrada.id(), talhao, "PEST_COHERENCIA_ENTRADA_" + Integer.toUnsignedString(pendencia.mensagem().hashCode()), "Coerência da aplicação", entrada.declaracao() != Declaracao.INFORMADO ? "declaracao" : pendencia.mensagem().startsWith("Adicione os resultados PestLCI") ? "pestLci" : "quantidade.valor", "", "INVALIDO", "",
                    pendencia.mensagem(), "MANUAL", "Aplicação agrícola", null, "Declaração e metadados da aplicação");
    }
    private static boolean possuiDefensivo(List<Entrada> entradas) { return entradas != null && entradas.stream().anyMatch(e -> e.tipo() == TipoEntrada.DEFENSIVO); }
    private void avaliarEntradas(List<Requisito> itens, DocumentoAgricola doc, Etapa etapa, UUID talhao, Declaracao declaracao, List<Entrada> entradas) {
        if (declaracao == Declaracao.NAO_OCORREU) return;
        if (declaracao != Declaracao.INFORMADO) {
            adicionar(itens, etapa.id(), null, talhao, "PEST_DECLARACAO", "Situação dos defensivos no Talhão", "declaracao", "", "AUSENTE", "", "Declare as aplicações ou a não ocorrência neste Talhão.", "MANUAL", "Documento do Ciclo", null, "Etapa distribuída");
            return;
        }
        for (var entrada : entradas) {
            if (entrada.tipo() != TipoEntrada.DEFENSIVO || entrada.declaracao() == Declaracao.NAO_OCORREU) continue;
            if (entrada.declaracao() != Declaracao.INFORMADO || entrada.pestLci().isEmpty()) {
                adicionar(itens, etapa.id(), entrada.id(), talhao, "PEST_REGISTRO", "Resultados externos da aplicação", "pestLci", "kg/ha", "AUSENTE", "", "Informe a situação e adicione os resultados externos da substância. Não calculamos distribuições a partir da dose.", "MANUAL", "Aplicação de defensivo", null, "Aplicação informada");
                continue;
            }
            for (var r : entrada.pestLci()) {
                var s = PreparacaoPestLciCiclo.selecionar(r);
                String prefixo = "pestLci:" + r.id() + ".";
                campo(itens, etapa.id(), entrada.id(), talhao, "PEST_SUBSTANCIA", "Substância PestLCI", prefixo + "substancia", r.substancia(), false, "Identifique a substância deste resultado externo.", r.fonte());
                campo(itens, etapa.id(), entrada.id(), talhao, "PEST_FONTE", "Fonte dos resultados PestLCI", prefixo + "fonte", r.fonte(), true, "Registre a referência externa quando disponível; fonte vazia não impede a execução já existente.", r.fonte());
                campo(itens, etapa.id(), entrada.id(), talhao, "PEST_CAS", "CAS da substância (opcional)", prefixo + "cas", r.cas(), true, "Identificador opcional da substância.", r.fonte());
                campo(itens, etapa.id(), entrada.id(), talhao, "PEST_VERSAO", "Versão informada do PestLCI", prefixo + "versao", r.versao(), true, "Identifique a versão externa quando conhecida; não modifica a versão do executor.", r.fonte());
                for (var grupo : List.of("inicial", "secundaria")) for (var c : PestLciAgricola.Campo.values()) {
                    if (grupo.equals("inicial") && !List.of(PestLciAgricola.Campo.AIR, PestLciAgricola.Campo.FIELD_SOIL_SURFACE, PestLciAgricola.Campo.OFF_FIELD_SURFACE, PestLciAgricola.Campo.LEAF_SURFACE).contains(c)) continue;
                    var m = (grupo.equals("inicial") ? r.inicial() : r.secundaria()).get(c);
                    boolean principal = c == PestLciAgricola.Campo.AIR || c == PestLciAgricola.Campo.FIELD_SOIL_SURFACE || c == PestLciAgricola.Campo.OFF_FIELD_SURFACE;
                    boolean selecionado = principal && (c == PestLciAgricola.Campo.AIR ? grupo.equals(s.arInicial() || s.ar() == null ? "inicial" : "secundaria") : grupo.equals(s.parInicial() ? "inicial" : "secundaria"));
                    boolean vazio = m == null || vazio(m.valor());
                    String nome = switch (c) { case AIR -> "Ar"; case FIELD_SOIL_SURFACE -> "Solo do campo"; case OFF_FIELD_SURFACE -> "Fora do campo"; case LEAF_SURFACE -> "Superfície foliar"; case LEAF_UPTAKE -> "Absorção foliar"; case GROUNDWATER -> "Água subterrânea"; case DEGRADATION -> "Degradação"; };
                    String condicao = c == PestLciAgricola.Campo.AIR ? "Inicial prevalece inclusive zero; secundário é usado somente se inicial ausente."
                            : principal ? "Qualquer membro inicial seleciona o par inicial inteiro; os membros não se misturam."
                            : "Evidência externa opcional, preservada sem contribuição canônica adicional.";
                    adicionar(itens, etapa.id(), entrada.id(), talhao, "PEST_" + grupo.toUpperCase(Locale.ROOT) + "_" + c, nome + " " + (grupo.equals("inicial") ? "inicial" : "secundário"), prefixo + grupo + "." + c,
                            "kg/ha", vazio ? selecionado ? "AUSENTE" : "DISPENSADO" : "DISPONIVEL", vazio ? "" : m.valor(),
                            selecionado ? "Valor selecionado para os destinos canônicos. Zero é válido; vazio não é zero." : "Valor externo preservado; não é somado ao vetor selecionado.", "MANUAL", r.fonte(), null, condicao);
                }
            }
            Medida area = talhao == null ? doc.area() : doc.areasTalhoes() == null ? null : doc.areasTalhoes().stream().filter(a -> a.talhaoId().equals(talhao)).map(AreaTalhao::area).findFirst().orElse(null);
            adicionar(itens, null, entrada.id(), talhao, "PEST_AREA", "Área ocupada da aplicação", talhao == null ? "area" : "areaTalhao", "ha", positivo(area) ? "DISPONIVEL" : area == null || vazio(area.valor()) ? "AUSENTE" : "INVALIDO", area == null ? "" : area.valor(), "Área do Ciclo ou do Talhão da aplicação, compartilhada com os demais cálculos.", "MANUAL", "Perfil produtivo", "CULTURA", "Para converter kg/ha em massa no recorte");
            // Produção própria só normaliza; não criar rateio da produção consolidada para Talhões.
            var producao = talhao == null ? doc.producaoTotal() : doc.producaoTerritorial() != null && doc.producaoTerritorial().modo() == ModoFonte.DISTRIBUIDA
                    ? doc.producaoTerritorial().parcelas().stream().filter(p -> p.talhaoId().equals(talhao) && p.declaracao() == Declaracao.INFORMADO).map(ParcelaProducao::quantidade).findFirst().orElse(null) : null;
            adicionar(itens, null, null, talhao, "PEST_PRODUCAO", "Produção própria do recorte", "producao", "kg ou t", positivo(producao) ? "DISPONIVEL" : "DISPENSADO", producao == null ? "" : producao.valor(), "A normalização por kg de produto exige produção própria; sem ela o valor por hectare permanece, sem rateio nem zero inventado.", "MANUAL", "Produção colhida", "PRODUCAO", "Somente para normalizar por kg de produto");
        }
    }
    private void campo(List<Requisito> itens, UUID etapa, UUID entrada, UUID talhao, String codigo, String nome, String campo, String valor, boolean opcional, String motivo, String fonte) {
        adicionar(itens, etapa, entrada, talhao, codigo, nome, campo, "", vazio(valor) ? opcional ? "DISPENSADO" : "AUSENTE" : "DISPONIVEL", valor, motivo, "MANUAL", fonte, null, opcional ? "Informação complementar da fonte externa" : "Para cada substância informada");
    }
    private static boolean vazio(String v) { return v == null || v.isBlank(); }
    private static boolean positivo(Medida m) { try { return m != null && new BigDecimal(m.valor()).signum() > 0; } catch (NumberFormatException e) { return false; } }
    private void adicionar(List<Requisito> itens, UUID etapa, UUID entrada, UUID talhao, String codigo, String nome, String campo, String unidade, String situacao, String valor, String motivo, String origem, String fonte, String secao, String condicao) {
        var destino = new Destino(secao == null ? "ETAPA:" + etapa : secao, campo, etapa, ("CULTURA".equals(secao) || "PRODUCAO".equals(secao)) ? null : entrada, talhao);
        String id = codigo + ":" + (entrada != null ? entrada : etapa != null ? etapa : "ciclo") + ":" + talhao + ":" + campo;
        if (itens.stream().anyMatch(r -> r.id().equals(id))) return;
        itens.add(new Requisito(id, codigo, nome, motivo, unidade, talhao == null ? "Ciclo" : "Talhão", "CICLO", condicao, situacao, motivo,
                new Origem(origem, valor == null ? "" : valor, fonte == null ? "" : fonte), List.of("PESTICIDAS_PESTLCI"), destino));
    }
}
