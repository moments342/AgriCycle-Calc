package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.comum.MensagemCalculo;
import com.agricycle.p03.comum.RotulosCampos;
import com.agricycle.p03.emissoes.amonia.GrupoAnimal;
import com.agricycle.p03.emissoes.amonia.TipoManure;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Supplier;
import static com.agricycle.p03.trabalho.DadosNitrogenioCiclo.*;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;
import static com.agricycle.p03.trabalho.RequisitosCalculo.*;

/** Diagnóstico de entradas; usa a leitura/validação da preparação, sem executar fórmulas. */
@Component
class RequisitosNitrogenioCiclo {
    private static final List<String> FAMILIA = List.of("NITRATE_LEACHING", "NO2", "N2O_AR");
    private static final List<String> SOLO = List.of("NITRATE_LEACHING", "N2O_AR");
    private final ObjectMapper json;
    private final RequisitosAmoniaCiclo amonia;

    RequisitosNitrogenioCiclo(ObjectMapper json, RequisitosAmoniaCiclo amonia) { this.json = json; this.amonia = amonia; }

    record Avaliacao(String aplicabilidade, String motivo, List<Requisito> requisitos) {
        boolean suficiente() { return requisitos.stream().noneMatch(r -> r.pendente() || "FORNECEDOR_PENDENTE".equals(r.situacao())); }
    }

    Map<MotorCiclo, Avaliacao> avaliar(DocumentoAgricola documento, InventariosService.Revisao revisao,
            Map<String, String> resultados, Map<String, JsonNode> anteriores) {
        var reqAmonia = amonia.avaliar(documento, revisao);
        var comuns = aplicacoes(documento, reqAmonia);
        var nitrato = new ArrayList<>(comuns);
        String erroEscopo = incompatibilidadeEscopos(documento);
        if (erroEscopo != null) for (var etapa : documento.etapas()) {
            if (etapa.declaracao() != Declaracao.INFORMADO || etapa.fonte().modo() != ModoFonte.CONSOLIDADA || !temAplicacao(etapa.entradas())) continue;
            new Coleta(nitrato, null, "ETAPA:" + etapa.id(), etapa.id(), null, SOLO)
                    .item("COMPATIBILIDADE_ESCOPO", "Fonte territorial das aplicações", "fonte.modo", "", "Escopos consolidados e distribuídos não são rateados.", "INVALIDO", erroEscopo, origem("MANUAL", "CONSOLIDADA", "Documento do Ciclo"));
        }
        ambientais(nitrato, documento, revisao, false);
        var avaliacaoNitrato = new Avaliacao("APLICAVEL", "Água, solo, produção e aplicações do mesmo escopo. Base anual, sem rateio pelos dias do Ciclo.", List.copyOf(nitrato));
        var no2 = new ArrayList<>(comuns);
        dependencias(no2, MotorCiclo.NO2, reqAmonia.requisitos(), avaliacaoNitrato, resultados, anteriores);
        var n2o = new ArrayList<>(comuns);
        ambientais(n2o, documento, revisao, true);
        dependencias(n2o, MotorCiclo.N2O_AR, reqAmonia.requisitos(), avaliacaoNitrato, resultados, anteriores);
        escoposSemAmonia(n2o, documento, revisao);
        return Map.of(MotorCiclo.NITRATE_LEACHING, avaliacaoNitrato,
                MotorCiclo.NO2, new Avaliacao(reqAmonia.aplicabilidade(), "Reutiliza N total das aplicações e NH₃ de Amônia no mesmo escopo. Não depende de N₂O.", List.copyOf(no2)),
                MotorCiclo.N2O_AR, new Avaliacao("APLICAVEL", "Reutiliza Amônia e Lixiviação no mesmo escopo. Base anual; não depende de NO₂ e não pede NH₃ ou NO₃ manual.", List.copyOf(n2o)));
    }

    private List<Requisito> aplicacoes(DocumentoAgricola doc, RequisitosAmoniaCiclo.Avaliacao avaliacao) {
        var itens = new ArrayList<Requisito>();
        // N total não consome clima, pH, TAN nem sazonalidade. Esses dados são do fornecedor Amônia.
        Set<String> excluidos = Set.of("CLIMA", "PH", "FONTE_PH", "TAN_ESTERCO", "SAZONAL", "APLICACOES", "P_MANUAL", "K_MANUAL", "DENSIDADE_ESTERCO", "DENSIDADE_MINERAL");
        for (var r : avaliacao.requisitos()) if (!excluidos.contains(r.codigo())) {
            String finalidade = switch (r.codigo()) {
                case "GRUPO_ANIMAL", "TIPO_ESTERCO" -> "Seleciona a categoria de N total; a referência de TAN é exclusiva do fornecedor Amônia.";
                case "GRUPO_MINERAL" -> "Grupo reconhecido pelo adaptador das aplicações minerais.";
                case "N_MANUAL" -> "Teor de N total da composição manual; aplicado à massa do produto.";
                default -> r.finalidade();
            };
            itens.add(new Requisito(r.id(), r.codigo(), r.rotulo(), finalidade, r.unidade(), r.baseTerritorial(), r.baseTemporal(),
                    finalidade, r.situacao(), r.pendente() ? r.motivo() : finalidade, r.origem(), FAMILIA, r.destino()));
        }
        for (var etapa : doc.etapas()) {
            if (etapa.declaracao() != Declaracao.INFORMADO) continue;
            if (etapa.fonte().modo() == ModoFonte.CONSOLIDADA) composicaoEDensidade(itens, etapa.id(), null, etapa.entradas());
            else for (var recorte : etapa.recortes() == null ? List.<RecorteEtapa>of() : etapa.recortes())
                if (recorte.declaracao() == Declaracao.INFORMADO) composicaoEDensidade(itens, etapa.id(), recorte.talhaoId(), recorte.entradas());
        }
        return itens;
    }

    private void composicaoEDensidade(List<Requisito> itens, UUID etapa, UUID talhao, List<Entrada> entradas) {
        for (var e : entradas) {
            if (e.declaracao() != Declaracao.INFORMADO) continue;
            var c = new Coleta(itens, talhao, "ETAPA:" + etapa, etapa, e.id(), FAMILIA);
            if (e.tipo() == TipoEntrada.FERTILIZANTE_MINERAL && "L/ha".equals(e.quantidade().unidade()))
                c.numero("DENSIDADE_MINERAL", "Densidade do fertilizante", "mineral.densidadeKgM3", e.mineral() == null ? null : e.mineral().densidadeKgM3(), "kg/m³", true, null, "Converte o volume aplicado em massa.");
            if (e.tipo() != TipoEntrada.FERTILIZANTE_ORGANICO) continue;
            var dados = e.esterco();
            c.numero("N_TOTAL_ESTERCO", "Nitrogênio total do esterco", "esterco.percentualN", dados == null ? null : dados.percentualN(), "%", false, new BigDecimal("100"),
                    "Composição de N total; TAN de Amônia não substitui este teor.");
            c.texto("FONTE_N_TOTAL", "Fonte do N total do esterco", "esterco.fonte", dados == null ? null : dados.fonte(), "Fonte da composição de N total, informada uma vez.");
            if (Set.of("L/ha", "m3/ha").contains(e.quantidade().unidade()))
                c.numero("DENSIDADE_ESTERCO", "Densidade do esterco", "esterco.densidadeKgM3", dados == null ? null : dados.densidadeKgM3(), "kg/m³", true, null, "Converte a dose em volume para massa antes de aplicar o teor de N total.");
            if (dados != null) try {
                var grupo = GrupoAnimal.valueOf(Objects.toString(dados.grupoAnimal(), ""));
                var tipo = TipoManure.valueOf(Objects.toString(dados.tipo(), ""));
                try { campoManure(grupo, tipo); }
                catch (ApiException ex) { c.item("CATEGORIA_N_TOTAL", "Categoria de N total do esterco", "esterco.tipo", "", "Combinação de grupo e tipo aceita na preparação.", "INVALIDO", MensagemCalculo.de(ex), origem("MANUAL", tipo.name(), "Documento do Ciclo")); }
            } catch (IllegalArgumentException ex) { /* Ausência/enum já diagnosticados nos campos individuais. */ }
        }
    }

    private void escoposSemAmonia(List<Requisito> itens, DocumentoAgricola doc, InventariosService.Revisao revisao) {
        var escopos = escopos(doc, revisao);
        boolean algumaAplicacao = doc.etapas().stream().anyMatch(e -> e.declaracao() == Declaracao.INFORMADO
                && (temAplicacao(e.entradas()) || e.recortes() != null && e.recortes().stream().anyMatch(r -> r.declaracao() == Declaracao.INFORMADO && temAplicacao(r.entradas()))));
        if (!algumaAplicacao) return; // A dependência global já explica ausência declarada ou preenchimento pendente.
        for (var escopo : escopos) {
            boolean correspondente = doc.etapas().stream().anyMatch(e -> e.declaracao() == Declaracao.INFORMADO
                    && (escopo.talhaoId() == null ? e.fonte().modo() == ModoFonte.CONSOLIDADA && temAplicacao(e.entradas())
                    : e.fonte().modo() == ModoFonte.DISTRIBUIDA && e.recortes() != null && e.recortes().stream().anyMatch(r -> escopo.talhaoId().equals(r.talhaoId()) && r.declaracao() == Declaracao.INFORMADO && temAplicacao(r.entradas()))));
            // O executor admite o resultado agregado quando existe apenas um escopo.
            if (correspondente || escopos.size() == 1 && algumaAplicacao) continue;
            new Coleta(itens, escopo.talhaoId(), "CALCULOS:AMONIA", null, null, List.of("N2O_AR"))
                    .item("RESULTADO_DERIVADO", "Amônia no mesmo escopo", "", "kg NH₃/ha", "N₂O exige resultado de Amônia correspondente ao escopo.", "FORNECEDOR_SEM_ESCOPO",
                            "Não há aplicação que produza Amônia neste escopo. O contrato atual não substitui esse fornecedor por zero; N₂O poderá ficar bloqueado na conclusão. Confira a declaração agrícola, sem digitar NH₃ manualmente.", origem("DERIVADA", "", "Amônia"));
        }
    }

    private void ambientais(List<Requisito> itens, DocumentoAgricola doc, InventariosService.Revisao revisao, boolean n2o) {
        JsonNode ambiente = doc.contextoAmbiental() == null ? json.createObjectNode() : json.valueToTree(doc.contextoAmbiental());
        JsonNode contexto = revisao.contexto();
        Map<String, String> fontes = origensAmbientais(ambiente, contexto);
        var escopos = escopos(doc, revisao);
        for (var escopo : escopos) {
            var c = new Coleta(itens, escopo.talhaoId(), "PARAMETROS", null, null, n2o ? List.of("N2O_AR") : SOLO);
            if (!n2o) {
                String base = texto(ambiente, "baseProducao", texto(contexto, "baseProducao", null));
                c.item("BASE_PRODUCAO", "Produção em massa fresca", "baseProducao", "massa fresca", "Confirmação explícita da base da produção colhida.",
                        base == null ? "AUSENTE" : "MASSA_FRESCA".equals(base) ? "DISPONIVEL" : "INVALIDO", "Confirme a massa fresca; não é inferida da cultura.", origem(ambiente.hasNonNull("baseProducao") ? "MANUAL" : "CONTEXTO_REVISAO", base, fontes.get("baseProducao")));
                c.texto("FONTE_BASE_PRODUCAO", "Fonte da base de produção", "origens.baseProducao", fontes.get("baseProducao"), "Comprova a base fresca utilizada.");
                var perfil = c.leitura("PERFIL_RESIDUOS", "Referência de resíduos da cultura", "culturaCodigo", "", "CULTURA", () -> {
                    var referencia = perfilCongelado(doc.culturaCodigo(), revisao);
                    return new Campo(referencia.getFracaoMateriaSeca(), "fração de matéria seca", "CATALOGO_CONGELADO:" + referencia.getNomePlanilha());
                }, "Perfil congelado de resíduos; matéria seca, resíduos acima/abaixo do solo e seus teores de N.");
                c.numero("PRODUCAO_ESCOPO", "Produção no escopo de nitrogênio", "producao", escopo.producaoTon() == null ? null : escopo.producaoTon().toPlainString(), "t", true, null,
                        "Lixiviação exige produção positiva no mesmo escopo para obter resíduos da cultura.", "CULTURA");
                c.medida(ambiente, fontes, "irrigacaoMmAno", Set.of("mm/ano"), true, false, escopo);
                c.medida(ambiente, fontes, "profundidadeRaizM", Set.of("m", "cm"), true, false, escopo);
                c.medida(ambiente, fontes, "nitrogenioAbsorvidoCulturaKgNHa", Set.of("kg N/ha"), true, false, escopo);
                c.leitura("precipitacaoMmAno", "Precipitação anual", "precipitacao", "mm/ano", "CONTEXTO",
                        () -> campoComRegional(contexto, "precipitacao", "precipitacaoMmAno", "precipitationFactor", "mm/ano", fontes), "Revisão > referência regional congelada; anual.");
                c.leitura("teorArgilaPercentual", "Teor de argila", "teorArgilaPercentual", "%", "CONTEXTO",
                        () -> campoSoloComRegional(escopo, contexto, ambiente, "teorArgilaPercentual", "clayContent", "%", fontes), "Solo do Talhão > solo da Revisão > Revisão > Ciclo > regional.");
                c.leitura("carbonoOrganicoSolo", "Carbono orgânico do solo", "carbonoOrganicoSolo", "t C/ha", "CONTEXTO",
                        () -> campoSoloComRegional(escopo, contexto, ambiente, "carbonoOrganicoSolo", "corg", "t C/ha", fontes), "Solo do Talhão > solo da Revisão > Revisão > Ciclo > regional.");
                c.medida(ambiente, fontes, "fracaoMateriaSecaManual", Set.of("fracao", "%"), false, true, escopo);
                if (perfil != null && !positivo(ambiente.path("fracaoMateriaSecaManual").path("valor").asText()))
                    c.item("MATERIA_SECA_EFETIVA", "Matéria seca de referência", "culturaCodigo", "fração", "Manual ausente ou zero usa o perfil da cultura, conforme o modelo existente.",
                            "REFERENCIA", "O valor manual original permanece salvo; zero neste campo aciona a referência do modelo.", origem("CATALOGO_CONGELADO", perfil.valor().toPlainString(), perfil.fonte()), "CULTURA");
                c.medida(ambiente, fontes, "fracaoResiduosRemovida", Set.of("fracao", "%"), true, true, escopo);
                c.medida(ambiente, fontes, "fracaoAreaRenovadaAnualmente", Set.of("fracao", "%"), false, true, escopo);
                c.medida(ambiente, fontes, "perdaCarbonoSoloTC", Set.of("t C", "t C/ha", "kg C", "kg C/ha"), true, false, escopo);
                queima(c, doc, ambiente, fontes, escopo);
            }
            c.medida(ambiente, fontes, "nitrogenioPastejoCppKgN", Set.of("kg N/ha", "kg N"), true, false, escopo);
            c.medida(ambiente, fontes, "nitrogenioPastejoSoKgN", Set.of("kg N/ha", "kg N"), true, false, escopo);
            boolean perda = positivo(ambiente.path("perdaCarbonoSoloTC").path("valor").asText());
            var cn = c.medida(ambiente, fontes, "relacaoCnMateriaOrganicaSolo", Set.of("C/N", "razao"), perda, false, escopo);
            if (perda && cn != null && cn.valor().signum() <= 0)
                c.item("CN_POSITIVA", "Relação C/N positiva", "relacaoCnMateriaOrganicaSolo", "C/N", "Perda de carbono positiva.", "INVALIDO", "Informe C/N maior que zero quando há perda de carbono.", origem("MANUAL", cn.valor().toPlainString(), cn.fonte()));
            if (n2o) {
                var area = c.medida(ambiente, fontes, "areaSoloOrganicoHa", Set.of("ha"), true, false, escopo);
                String tipo = texto(ambiente, "tipoSoloOrganico", null);
                boolean obrigatorio = area != null && area.valor().signum() > 0;
                String estado = tipo == null ? obrigatorio ? "AUSENTE" : "DISPENSADO" : "DISPONIVEL";
                try { tipoSolo(tipo); } catch (ApiException e) { estado = "INVALIDO"; }
                c.item("TIPO_SOLO_ORGANICO", "Tipo de solo orgânico", "tipoSoloOrganico", "", "Exigido quando a área de solo orgânico é positiva.", estado,
                        "Seleciona o fator de solo orgânico; não exige fonte textual adicional no motor.", origem("MANUAL", tipo, fontes.get("tipoSoloOrganico")));
                if (obrigatorio && escopo.talhaoId() != null)
                    c.item("SOLO_ORGANICO_TERRITORIAL", "Área de solo orgânico por Talhão", "areaSoloOrganicoHa", "ha", "Solo orgânico positivo em escopos distribuídos.", "INVALIDO", "A área global não pode ser replicada entre Talhões; o contrato atual não admite essa distribuição.", origem("MANUAL", area.valor().toPlainString(), area.fonte()));
            }
        }
    }

    private void queima(Coleta c, DocumentoAgricola doc, JsonNode ambiente, Map<String, String> fontes, AdaptadorNitrogenioCiclo.Escopo escopo) {
        var ocorrencia = doc.queima() == null ? null : doc.queima().paraTalhao(escopo.talhaoId()).orElse(null);
        String campo = ocorrencia == null && !ambiente.hasNonNull("areaQueimadaHa") || ocorrencia != null && ocorrencia.declaracao() == Declaracao.AUSENTE ? "declaracao" : "areaQueimadaHa";
        c.leitura("AREA_QUEIMADA", "Área efetivamente queimada", campo, "ha", "QUEIMA",
                () -> campoAreaQueimada(ambiente, ocorrencia, fontes), "Ocorrência compartilhada de queima; não ocorrência explícita é preservada.");
        String tipo = ocorrencia == null ? texto(ambiente, "tipoResiduoQueimado", null) : ocorrencia.tipoResiduo() == null ? null : ocorrencia.tipoResiduo().name();
        String area = ocorrencia == null ? ambiente.path("areaQueimadaHa").path("valor").asText() : ocorrencia.areaQueimadaHa() == null ? "" : ocorrencia.areaQueimadaHa().valor();
        boolean ocorreu = ocorrencia == null || ocorrencia.declaracao() != Declaracao.NAO_OCORREU;
        boolean obrigatorio = ocorreu && positivo(area);
        String estado = tipo == null ? obrigatorio ? "AUSENTE" : "DISPENSADO" : "DISPONIVEL";
        try { tipoQueimadoNitrate(tipo); } catch (ApiException e) { estado = "INVALIDO"; }
        c.item("TIPO_RESIDUO_QUEIMADO", "Tipo de resíduo queimado", "tipoResiduo", "", "Área efetivamente queimada positiva.", estado,
                "Reutiliza o tipo informado na ocorrência de queima.", origem("MANUAL", tipo, ocorrencia == null ? fontes.get("tipoResiduoQueimado") : ocorrencia.fonte()), "QUEIMA");
        if (positivo(area)) try { validarQueimaNoEscopo(doc, ocorrencia, escopo, new BigDecimal(area)); }
        catch (ApiException ex) {
            c.item("QUEIMA_NO_ESCOPO", "Área queimada no escopo", "areaQueimadaHa", "ha", "Mesma área do Ciclo ou Talhão.", "INVALIDO", MensagemCalculo.de(ex), origem("MANUAL", area, "Documento"), "QUEIMA");
        }
    }

    private List<AdaptadorNitrogenioCiclo.Escopo> escopos(DocumentoAgricola doc, InventariosService.Revisao revisao) {
        boolean distribuida = escoposDistribuidos(doc);
        if (!distribuida) return List.of(new AdaptadorNitrogenioCiclo.Escopo(null, decimalOuNulo(doc.area()), toneladas(doc.producaoTotal()), List.of(), null, null));
        var result = new ArrayList<AdaptadorNitrogenioCiclo.Escopo>();
        for (UUID id : doc.talhaoIds()) {
            var area = doc.areasTalhoes() == null ? null : doc.areasTalhoes().stream().filter(a -> id.equals(a.talhaoId())).findFirst().map(a -> decimalOuNulo(a.area())).orElse(null);
            BigDecimal producao = doc.producaoTerritorial() == null ? null : doc.producaoTerritorial().parcelas().stream()
                    .filter(p -> id.equals(p.talhaoId()) && p.declaracao() == Declaracao.INFORMADO).findFirst().map(p -> toneladas(p.quantidade())).orElse(null);
            JsonNode solo = null;
            for (var t : revisao.contexto().path("talhoes")) if (id.toString().equals(t.path("id").asText())) solo = t.path("solo");
            result.add(new AdaptadorNitrogenioCiclo.Escopo(id, area, producao, List.of(), solo, null));
        }
        return result;
    }

    private void dependencias(List<Requisito> itens, MotorCiclo motor, List<Requisito> reqAmonia, Avaliacao nitrato,
            Map<String, String> resultados, Map<String, JsonNode> anteriores) {
        for (String codigo : motor.dependencias()) {
            var fornecedor = MotorCiclo.valueOf(codigo);
            var requisitos = fornecedor == MotorCiclo.AMONIA ? reqAmonia : nitrato.requisitos();
            var pendencia = requisitos.stream().filter(Requisito::pendente).findFirst();
            boolean semAplicacao = fornecedor == MotorCiclo.AMONIA && requisitos.stream()
                    .anyMatch(r -> "APLICACOES".equals(r.codigo()) && "NAO_OCORREU".equals(r.situacao()));
            String resultado = resultados.getOrDefault(codigo, "NAO_CALCULADO");
            var anterior = anteriores.get(codigo);
            boolean erroAnterior = anterior != null && Set.of("COM_ERRO", "BLOQUEADO", "PENDENTE").contains(anterior.path("situacao").asText());
            String situacao = pendencia.isPresent() ? "FORNECEDOR_PENDENTE" : semAplicacao ? "FORNECEDOR_SEM_ESCOPO" : erroAnterior ? "RESULTADO_INVALIDO" : switch (resultado) {
                case "ATUAL" -> "DISPONIVEL"; case "COM_ERRO", "BLOQUEADO", "PENDENTE" -> "RESULTADO_INVALIDO";
                case "DESATUALIZADO" -> "DESATUALIZADO"; default -> "A_EXECUTAR";
            };
            String motivo = pendencia.isPresent() ? "Há dados pendentes em " + fornecedor.nome() + ": " + pendencia.get().rotulo() + "."
                    : semAplicacao ? "As declarações salvas não contêm aplicação para Amônia. Não há execução desse fornecedor prevista; N₂O exige um resultado correspondente e não substitui sua ausência por zero. Não digite NH₃ manualmente."
                    : "A_EXECUTAR".equals(situacao) ? "Os dados do fornecedor estão completos. Será executado automaticamente na conclusão."
                    : "DISPONIVEL".equals(situacao) ? "Resultado atual será reaproveitado automaticamente."
                    : "DESATUALIZADO".equals(situacao) ? "O resultado anterior está desatualizado; será reavaliado na conclusão."
                    : "A última tentativa do fornecedor não produziu resultado válido. A conclusão tentará novamente; confira seus dados.";
            if (erroAnterior) motivo += " Última tentativa: " + anterior.path("motivo").asText("");
            var destino = pendencia.map(Requisito::destino).orElse(new Destino("CALCULOS:" + codigo, "", null, null, null));
            itens.add(new Requisito("DEPENDENCIA:" + codigo, "RESULTADO_DERIVADO", "Resultado de " + fornecedor.nome(),
                    fornecedor == MotorCiclo.AMONIA ? "NH₃ mineral e orgânico das mesmas aplicações. Origem no Ciclo; uso anual em N₂O, sem rateio por dias." : "Nitrato técnico anual, N dos resíduos e N mineralizado do solo; não usa somente a parcela projetada no ICV.",
                    fornecedor == MotorCiclo.AMONIA ? "kg NH₃/ha" : "kg NO₃/ano; kg N/ha", "Mesmo escopo: Ciclo consolidado ou Talhão, sem somar subtotal inválido", fornecedor == MotorCiclo.AMONIA ? "Ciclo" : "Anual",
                    "Dependência calculada automaticamente; sem redigitação.", situacao, motivo, origem("DERIVADA", resultado, fornecedor.nome()), List.of(motor.name()), destino));
        }
    }

    private static Origem origem(String tipo, String valor, String fonte) { return new Origem(tipo, Objects.toString(valor, ""), Objects.toString(fonte, "")); }
    private static boolean positivo(String valor) { try { return new BigDecimal(valor).signum() > 0; } catch (RuntimeException e) { return false; } }
    private static BigDecimal decimalOuNulo(Medida m) { try { return m == null ? null : new BigDecimal(m.valor()); } catch (RuntimeException e) { return null; } }
    private static BigDecimal toneladas(Medida m) { var n = decimalOuNulo(m); return n == null ? null : "kg".equals(m.unidade()) ? n.movePointLeft(3) : n; }

    private static class Coleta {
        private final List<Requisito> itens;
        private final UUID talhao, etapa, entrada;
        private final String secao;
        private final List<String> consumidores;
        Coleta(List<Requisito> itens, UUID talhao, String secao, UUID etapa, UUID entrada, List<String> consumidores) {
            this.itens = itens; this.talhao = talhao; this.secao = secao; this.etapa = etapa; this.entrada = entrada; this.consumidores = consumidores;
        }
        void texto(String codigo, String rotulo, String campo, String valor, String condicao) {
            item(codigo, rotulo, campo, "", condicao, valor == null || valor.isBlank() ? "AUSENTE" : "DISPONIVEL", "Informe a fonte ou confirmação exigida.", origem("MANUAL", valor, valor));
        }
        void numero(String codigo, String rotulo, String campo, String valor, String unidade, boolean positivo, BigDecimal max, String condicao) { numero(codigo, rotulo, campo, valor, unidade, positivo, max, condicao, secao); }
        void numero(String codigo, String rotulo, String campo, String valor, String unidade, boolean positivo, BigDecimal max, String condicao, String destino) {
            String estado = valor == null || valor.isBlank() ? "AUSENTE" : "DISPONIVEL";
            if ("DISPONIVEL".equals(estado)) try {
                var n = "PRODUCAO_ESCOPO".equals(codigo) ? new BigDecimal(valor) : AdaptadorAmoniaCiclo.decimal(valor, rotulo);
                if (positivo && n.signum() <= 0 || max != null && n.compareTo(max) > 0) estado = "INVALIDO";
            } catch (ApiException | NumberFormatException e) { estado = "INVALIDO"; }
            item(codigo, rotulo, campo, unidade, condicao, estado, condicao, origem("MANUAL", valor, "Documento do Ciclo"), destino);
        }
        Campo medida(JsonNode ambiente, Map<String, String> fontes, String nome, Set<String> unidades, boolean obrigatoria, boolean fracao, AdaptadorNitrogenioCiclo.Escopo escopo) {
            String raw = ambiente.path(nome).path("valor").asText("");
            String fonte = DadosNitrogenioCiclo.texto(ambiente.path(nome), "fonte", fontes.getOrDefault(nome, ""));
            if (obrigatoria && raw.isBlank()) {
                item(nome, RotulosCampos.nome(nome), nome, String.join(" ou ", new TreeSet<>(unidades)), "Valor explícito exigido; ausência não é zero.", "AUSENTE", "Informe valor, unidade e fonte.", origem("MANUAL", "", fonte));
                return null;
            }
            if (!raw.isBlank()) texto("FONTE_" + nome, "Fonte de " + RotulosCampos.nome(nome), "origens." + nome, fonte, "Fonte exigida para a medida informada, inclusive zero.");
            String destino = !raw.isBlank() && !unidades.contains(ambiente.path(nome).path("unidade").asText()) ? nome + ".unidade" : nome;
            return leitura(nome, RotulosCampos.nome(nome), destino, String.join(" ou ", new TreeSet<>(unidades)), secao, () -> {
                var valor = valorMedida(ambiente.path(nome), nome, unidades, fontes);
                if (fracao) fracao(valor);
                exigirExtensivoDistribuido(valor, escopo, nome);
                if (valor == null && "fracaoAreaRenovadaAnualmente".equals(nome)) return new Campo(BigDecimal.ONE, "fracao", "PADRAO_MODELO:renovação anual");
                return valor;
            }, obrigatoria ? "Valor, unidade e fonte explícitos; zero informado é preservado. Base anual do modelo." : "Opcional; referência/default existente quando ausente. Valor informado exige unidade e fonte.");
        }
        Campo leitura(String codigo, String rotulo, String campo, String unidade, String destino, Supplier<Campo> resolver, String condicao) {
            Campo valor = null; String estado = "DISPONIVEL", motivo = condicao;
            try { valor = resolver.get(); if (valor == null) estado = "DISPENSADO"; }
            catch (ApiException | IllegalArgumentException e) { estado = "INVALIDO"; motivo = MensagemCalculo.de(e); }
            String tipo = valor == null ? "MANUAL" : valor.origem() != null ? valor.origem() : valor.fonte().startsWith("REGIONAL_FATOR_CONGELADO:") ? "REGIONAL_CONGELADO"
                    : valor.fonte().startsWith("CATALOGO_CONGELADO:") ? "CATALOGO_CONGELADO" : valor.fonte().startsWith("PADRAO_MODELO:") ? "PADRAO_MODELO" : "CONTEXTO".equals(destino) ? "CONTEXTO_REVISAO" : "MANUAL";
            item(codigo, rotulo, campo, valor == null ? unidade : valor.unidade(), condicao, estado, motivo,
                    origem(tipo, valor == null ? "" : valor.valor().toPlainString(), valor == null ? "" : valor.fonte()), destino);
            return valor;
        }
        void item(String codigo, String rotulo, String campo, String unidade, String condicao, String estado, String motivo, Origem origem) { item(codigo, rotulo, campo, unidade, condicao, estado, motivo, origem, secao); }
        void item(String codigo, String rotulo, String campo, String unidade, String condicao, String estado, String motivo, Origem origem, String destino) {
            itens.add(new Requisito(codigo + ":" + Objects.toString(talhao, "ciclo") + ":" + Objects.toString(entrada, "ambiente"), codigo, rotulo, condicao, unidade,
                    talhao == null ? "Ciclo consolidado" : "Talhão", etapa == null ? "Anual" : "Ciclo", condicao, estado, motivo, origem, consumidores,
                    new Destino(destino, campo, etapa, entrada, "CONTEXTO".equals(destino) && !"AJUSTE_TALHAO".equals(origem.tipo()) ? null : talhao)));
        }
    }
}
