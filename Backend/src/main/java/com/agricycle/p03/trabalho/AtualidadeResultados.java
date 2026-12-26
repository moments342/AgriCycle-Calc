package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;

/** Entradas e arestas consumidas por motor. A assinatura é persistida com a avaliação, nunca no formulário. */
@Component
class AtualidadeResultados {
    private static final String VERSAO_GRAFO = MotorCiclo.VERSAO_GRAFO;
    private static final Map<String, List<String>> DEPENDENCIAS = MotorCiclo.grafo();
    private final ObjectMapper json;
    private final DadosCo2FossilCiclo dadosCo2;
    AtualidadeResultados(ObjectMapper json, DadosCo2FossilCiclo dadosCo2) { this.json = json; this.dadosCo2 = dadosCo2; }

    ObjectNode assinatura(String motor, JsonNode documento, JsonNode contexto) {
        var assinatura = json.createObjectNode().put("versaoGrafo", VERSAO_GRAFO).put("versaoMotor", MotorCiclo.valueOf(motor).versaoMotor())
                .put("versaoAdaptador", MotorCiclo.valueOf(motor).versaoAdaptador());
        var entrada = assinatura.putObject("entrada");
        copiar(documento, entrada, "culturaCodigo", "area", "producao", "dataInicial", "dataFinal", "talhaoIds", "areasTalhoes", "producaoTerritorial");
        assinatura.set("regiao", contexto.path("fazenda").path("regiao").path("id"));
        switch (motor) {
            case "AMONIA", "NO2" -> {
                entrada.set("etapas", etapasConsumidas(documento, contexto, motor, Set.of("FERTILIZANTE_MINERAL", "FERTILIZANTE_ORGANICO", "VINHACA", "TORTA_FILTRO")));
                assinatura.set("fertilizantes", contexto.path("catalogos").path("fertilizantes"));
                if ("AMONIA".equals(motor)) {
                    assinatura.put("condicaoClimatica", "WARM");
                    assinatura.set("phEfetivo", phConsumido(documento, contexto));
                }
            }
            case "NITRATE_LEACHING", "N2O_AR" -> {
                entrada.set("etapas", etapasConsumidas(documento, contexto, motor, Set.of("FERTILIZANTE_MINERAL", "FERTILIZANTE_ORGANICO", "VINHACA", "TORTA_FILTRO")));
                if (documento.hasNonNull("queima")) {
                    entrada.set("queima", queimaConsumida(documento.path("queima"), false));
                }
                ambiente(documento, entrada, "baseProducao", "irrigacaoMmAno", "profundidadeRaizM", "nitrogenioAbsorvidoCulturaKgNHa",
                        "fracaoMateriaSecaManual", "fracaoResiduosRemovida",
                        "areaQueimadaHa", "fracaoAreaRenovadaAnualmente", "perdaCarbonoSoloTC", "relacaoCnMateriaOrganicaSolo", "tipoResiduoQueimado");
                var ambientalEfetivo = (ObjectNode) entrada.path("contextoAmbiental");
                ambientalEfetivo.remove("fracaoAreaRenovadaAnualmente");
                ((ObjectNode) ambientalEfetivo.path("origens")).remove(List.of("irrigacaoMmAno", "profundidadeRaizM", "nitrogenioAbsorvidoCulturaKgNHa", "nitrogenioPastejoCppKgN", "nitrogenioPastejoSoKgN", "fracaoResiduosRemovida", "fracaoAreaRenovadaAnualmente", "perdaCarbonoSoloTC", "relacaoCnMateriaOrganicaSolo", "areaSoloOrganicoHa", "tipoSoloOrganico", "areaQueimadaHa", "tipoResiduoQueimado"));
                var doc = DocumentoAgricola.ler(json, documento).paraCalculo();
                var irrigacao = IrrigacaoInsumos.resolver(doc);
                if (irrigacao.ciclo() != null) ambientalEfetivo.remove("irrigacaoMmAno");
                assinatura.set("soloNitrogenioEfetivo", soloNitrogenioConsumido(doc, contexto, irrigacao));
                decisaoSolo(assinatura.putObject("renovacaoEfetiva"), FatoresSoloNitrogenio.renovacao(documento.path("contextoAmbiental")), contexto);
                assinatura.set("catalogos", contexto.path("catalogos"));
            }
            case "FOSFORO_AGUA", "METAIS_PESADOS" -> {
                entrada.set("erosaoEfetiva", erosaoConsumida(documento, contexto, motor));
                if ("METAIS_PESADOS".equals(motor)) {
                    var metais = entrada.putObject("metais");
                    copiar(documento.path("metais"), metais, "anoReferencia", "baseAnualConfirmada");
                    metais.set("teoresColheita", teoresMetais(documento.path("metais").path("teoresColheita")));
                    ambiente(documento, entrada, "baseProducao", "fracaoMateriaSecaManual");
                    entrada.set("etapas", etapasConsumidas(documento, contexto, motor, Set.of("FERTILIZANTE_MINERAL", "FERTILIZANTE_ORGANICO", "VINHACA", "CORRETIVO")));
                }
            }
            case "CO2_FOSSIL" -> { entrada.set("etapas", etapasConsumidas(documento, contexto, motor, Set.of("FERTILIZANTE_MINERAL", "CORRETIVO"))); assinatura.set("fertilizantes", contexto.path("catalogos").path("fertilizantes")); }
            case "CARBON_UPTAKE" -> {
                var ambiente = entrada.putObject("contextoAmbiental");
                copiar(documento.path("contextoAmbiental"), ambiente, "baseProducao", "fracaoMateriaSecaManual");
                copiar(documento.path("contextoAmbiental").path("origens"), ambiente.putObject("origens"), "baseProducao", "fracaoMateriaSecaManual");
                copiar(documento.path("contextoCarbono"), entrada.putObject("contextoCarbono"), "fracaoCarbonoMateriaSeca", "fonteFracaoCarbono");
                assinatura.set("culturas", contexto.path("catalogos").path("culturas"));
            }
            case "LUC_BRLUC" -> {
                entrada.set("lucBrluc", DadosLucBrlucCiclo.assinatura(documento.path("contextoCarbono").path("lucBrluc"), json));
                var canonica = entrada.deepCopy();
                DadosLucBrlucCiclo.normalizarMedidas(canonica);
                assinatura.set("entrada", canonica);
            }
            case "BIOMASSA_QUEIMADA" -> { if (documento.hasNonNull("queima")) entrada.set("queima", queimaConsumida(documento.path("queima"), true)); }
            case "OPERACOES_AGRICOLAS" -> entrada.set("operacoes", FatoresOperacoes.assinatura(documento.path("operacoes")));
            case "PESTICIDAS_PESTLCI" -> {
                entrada.set("etapas", etapasConsumidas(documento, contexto, motor, Set.of("DEFENSIVO")));
                fatores(contexto, assinatura, "agriculturalSoilFactor", "naturalVegetationFactor", "waterFactor", "soilPh", "corg");
            }
            default -> throw new IllegalArgumentException("Consumidor não registrado: " + motor);
        }
        if (Set.of("CARBON_UPTAKE", "NITRATE_LEACHING", "N2O_AR", "METAIS_PESADOS").contains(motor)) {
            var ambienteEfetivo = entrada.path("contextoAmbiental");
            if (ambienteEfetivo.isObject()) {
                ((ObjectNode) ambienteEfetivo).put("baseProducao", FatoresProducao.BASE_PRODUCAO);
                ((ObjectNode) ambienteEfetivo).remove(List.of("fracaoMateriaSecaManual", "fracaoMateriaSecaNecessaria"));
                if (ambienteEfetivo.path("origens").isObject()) ((ObjectNode) ambienteEfetivo.path("origens")).remove(List.of("baseProducao", "fracaoMateriaSecaManual", "fracaoMateriaSecaNecessaria"));
            }
            if ("CARBON_UPTAKE".equals(motor)) entrada.remove("contextoCarbono");
            if (assinatura.path("origens").isObject()) ((ObjectNode) assinatura.path("origens")).remove("baseProducao");
            var producao = assinatura.putObject("producaoEfetiva").put("versao", "producao-fatores-v1");
            fracaoAssinatura(producao.putObject("materiaSeca"), FatoresProducao.seca(documento, contexto), contexto);
            if ("CARBON_UPTAKE".equals(motor)) fracaoAssinatura(producao.putObject("carbono"), FatoresProducao.carbono(documento), contexto);
        }
        // Alterações exclusivamente descritivas de etapas não mudam as entradas consumidas.
        var dependencias = assinatura.putObject("dependencias");
        for (String dependencia : DEPENDENCIAS.getOrDefault(motor, List.of())) dependencias.set(dependencia, assinatura(dependencia, documento, contexto));
        return normalizar(assinatura);
    }

    boolean corresponde(JsonNode avaliacao, String motor, JsonNode documento, JsonNode contexto) {
        if (avaliacao == null) return false;
        JsonNode anterior = avaliacao.path("assinatura");
        // Desconsidera os campos descritivos de assinaturas antigas sem alterar a avaliação salva.
        if ("LUC_BRLUC".equals(motor) && anterior.at("/entrada/lucBrluc").isObject()) {
            anterior = anterior.deepCopy();
            ((ObjectNode) anterior.at("/entrada/lucBrluc")).remove(List.of("periodoBrluc", "produtoAgricola", "geografiaBrluc"));
        }
        if ("PESTICIDAS_PESTLCI".equals(motor) && anterior.isObject()) {
            ObjectNode compativel = anterior.deepCopy();
            for (var etapa : compativel.at("/entrada/etapas")) {
                normalizarPestLci(etapa.path("entradas"), contexto);
                for (var recorte : etapa.path("recortes")) normalizarPestLci(recorte.path("entradas"), contexto);
            }
            anterior = normalizar(compativel);
        }
        var atual = assinatura(motor, documento, contexto);
        if (anterior.equals(atual)) return true;
        if (!anterior.isObject()) return false;
        // Compara também as assinaturas já gravadas, sem reescrever o documento ou o histórico.
        var comparavel = anterior.deepCopy();
        normalizarMedidasComuns(comparavel);
        normalizarMedidasComuns(atual);
        return comparavel.equals(atual);
    }

    private void normalizarMedidasComuns(JsonNode assinatura) {
        for (var campo : List.of("area", "producao")) {
            if (assinatura.path("entrada").path(campo) instanceof ObjectNode medida) {
                var valor = medida.path("valor").asText();
                if (valor.matches("[0-9]+(?:[.][0-9]{1,6})?"))
                    medida.put("valor", new BigDecimal(valor).stripTrailingZeros().toPlainString());
            }
        }
        assinatura.path("dependencias").forEach(this::normalizarMedidasComuns);
    }

    private void normalizarPestLci(JsonNode entradas, JsonNode contexto) {
        for (var entrada : entradas) {
            if (entrada.path("pestLci").findValue("valoresEfetivos") == null)
                ((ObjectNode) entrada).setAll(entradaConsumida(entrada, "PESTICIDAS_PESTLCI", contexto));
            ((ObjectNode) entrada).remove(List.of("produto", "quantidade"));
        }
    }

    ObjectNode assinaturaDeclaracoes(JsonNode documento, JsonNode contexto) {
        return json.createObjectNode(); // Família congelada; nenhum dado afeta os cálculos ativos.
    }

    private ObjectNode normalizar(ObjectNode valor) {
        // A forma canônica é a mesma lida do banco (inclusive campos ausentes/null e decimais).
        try { return (ObjectNode) json.readTree(valor.toString()); }
        catch (com.fasterxml.jackson.core.JsonProcessingException erro) { throw new IllegalStateException(erro); }
    }

    private JsonNode queimaConsumida(JsonNode original, boolean biomassa) {
        ObjectNode queima = original.deepCopy();
        var ocorrencias = new ArrayList<JsonNode>();
        if (queima.path("consolidada").isObject()) ocorrencias.add(queima.path("consolidada"));
        queima.path("recortes").forEach(ocorrencias::add);
        for (var ocorrencia : ocorrencias) {
            var dado = (ObjectNode) ocorrencia;
            dado.remove("fonte");
            if (!biomassa) dado.remove(List.of("massaCombustivelKgHa", "categoriaFatorEmissao"));
        }
        return queima;
    }

    private JsonNode erosaoConsumida(JsonNode documento, JsonNode contexto, String motor) {
        var erosao = documento.path("erosao");
        var resultado = json.createObjectNode().put("modo", erosao.path("modo").asText("CONSOLIDADA"));
        var recortes = resultado.putArray("recortes");
        if ("DISTRIBUIDA".equals(resultado.path("modo").asText())) {
            for (var recorte : erosao.path("recortes")) {
                var item = recortes.addObject(); item.set("talhaoId", recorte.path("talhaoId"));
                item.set("fatores", erosaoDoRecorte(recorte.path("dados"), contexto, motor));
            }
        } else recortes.addObject().set("fatores", erosaoDoRecorte(erosao.path("consolidada"), contexto, motor));
        return resultado;
    }
    private JsonNode erosaoDoRecorte(JsonNode valor, JsonNode contexto, String motor) {
        ErosaoAgricola.Dados dados;
        try { dados = valor.isObject() ? json.treeToValue(valor, ErosaoAgricola.Dados.class) : null; }
        catch (com.fasterxml.jackson.core.JsonProcessingException e) { throw new IllegalStateException(e); }
        boolean medicao = FatoresErosao.ativo(dados, FatoresErosao.MEDICAO);
        var fatores = json.createArrayNode();
        for (var campo : FatoresErosao.CAMPOS) {
            boolean exclusivoMetais = Set.of("fatorAcumulacaoMetais", "fatorErosaoMetais").contains(campo.nome());
            boolean exclusivoFosforo = Set.of("teorFosforoTopsoilKgPKgSolo", "fatorEnriquecimentoFosforo", "fracaoSoloErodidoChegaRio").contains(campo.nome());
            if (exclusivoMetais && !"METAIS_PESADOS".equals(motor) || exclusivoFosforo && !"FOSFORO_AGUA".equals(motor)
                    || medicao && !FatoresErosao.MEDICAO.equals(campo.nome()) && !exclusivoMetais && !exclusivoFosforo) continue;
            var efetivo = FatoresErosao.resolver(dados, campo.nome(), contexto);
            fatores.addObject().put("campo", efetivo.campo()).put("valor", efetivo.valor()).put("unidade", efetivo.unidade())
                    .put("origem", efetivo.tipo()).put("versao", efetivo.versao()).put("situacao", efetivo.situacao());
        }
        return fatores;
    }

    private void ambiente(JsonNode documento, ObjectNode destino, String... campos) {
        var ambiente = destino.putObject("contextoAmbiental");
        copiar(documento.path("contextoAmbiental"), ambiente, campos);
        copiar(documento.path("contextoAmbiental").path("origens"), ambiente.putObject("origens"), campos);
    }

    private void fatores(JsonNode contexto, ObjectNode destino, String... campos) {
        copiar(contexto.path("fatoresRegionais"), destino.putObject("fatoresRegionais"), campos);
        copiar(contexto, destino, "origemFatores");
    }

    private void solos(JsonNode documento, JsonNode contexto, ObjectNode destino, String... campos) {
        copiar(contexto.path("solo"), destino.putObject("solo"), campos);
        Set<String> selecionados = new HashSet<>();
        documento.path("talhaoIds").forEach(id -> selecionados.add(id.asText()));
        var talhoes = destino.putArray("talhoes");
        contexto.path("talhoes").forEach(t -> {
            if (selecionados.contains(t.path("id").asText())) {
                var talhao = talhoes.addObject(); copiar(t, talhao, "id");
                copiar(t.path("solo"), talhao.putObject("solo"), campos);
            }
        });
    }

    Set<String> fecharDependentes(Set<String> afetados) {
        var fechamento = new LinkedHashSet<>(afetados);
        boolean mudou;
        do {
            mudou = false;
            for (var aresta : DEPENDENCIAS.entrySet())
                if (aresta.getValue().stream().anyMatch(fechamento::contains)) mudou |= fechamento.add(aresta.getKey());
        } while (mudou);
        return fechamento;
    }

    private void copiar(JsonNode origem, ObjectNode destino, String... campos) {
        for (String campo : campos) if (origem.has(campo)) destino.set(campo, origem.path(campo).deepCopy());
    }
    private JsonNode etapasConsumidas(JsonNode documento, JsonNode contexto, String motor, Set<String> tipos) {
        var etapas = json.createArrayNode();
        for (var etapa : documento.path("etapas")) {
            if (etapaOperacional(etapa)) continue;
            var filtrada = json.createObjectNode(); copiar(etapa, filtrada, "id", "tipo", "declaracao", "fonte");
            var entradas = filtrada.putArray("entradas");
            etapa.path("entradas").forEach(e -> { if (consome(e, motor, tipos, contexto)) entradas.add(entradaConsumida(e, motor, contexto)); });
            var recortes = filtrada.putArray("recortes");
            for (var recorte : etapa.path("recortes")) {
                var copia = json.createObjectNode(); copiar(recorte, copia, "talhaoId", "declaracao");
                var itens = copia.putArray("entradas");
                recorte.path("entradas").forEach(e -> { if (consome(e, motor, tipos, contexto)) itens.add(entradaConsumida(e, motor, contexto)); });
                if (!itens.isEmpty() || "NAO_OCORREU".equals(recorte.path("declaracao").asText())) recortes.add(copia);
            }
            if (!entradas.isEmpty() || !recortes.isEmpty() || "NAO_OCORREU".equals(etapa.path("declaracao").asText())) etapas.add(filtrada);
        }
        return etapas;
    }
    private JsonNode phConsumido(JsonNode documento, JsonNode contexto) {
        var fatores = json.createArrayNode();
        for (var etapa : documento.path("etapas")) {
            if (etapaOperacional(etapa)) continue;
            if (!"INFORMADO".equals(etapa.path("declaracao").asText())) continue;
            if ("DISTRIBUIDA".equals(etapa.path("fonte").path("modo").asText())) {
                for (var recorte : etapa.path("recortes")) {
                    if (!"INFORMADO".equals(recorte.path("declaracao").asText()) || !temMineral(recorte.path("entradas"))) continue;
                    JsonNode solo = null;
                    for (var talhao : contexto.path("talhoes")) if (talhao.path("id").equals(recorte.path("talhaoId"))) solo = talhao.path("solo");
                    var item = fatores.addObject().put("etapaId", etapa.path("id").asText()).put("talhaoId", recorte.path("talhaoId").asText());
                    phAssinatura(item, FatoresEfetivos.ph(solo, contexto), contexto);
                }
            } else if (temMineral(etapa.path("entradas"))) {
                var item = fatores.addObject().put("etapaId", etapa.path("id").asText());
                phAssinatura(item, FatoresEfetivos.ph(null, contexto), contexto);
            }
        }
        return fatores;
    }
    private boolean etapaOperacional(JsonNode etapa) {
        var tipo = etapa.path("tipo").asText();
        return "COLHEITA".equals(tipo) || "TRANSPORTE_INTERNO".equals(tipo);
    }

    private boolean temMineral(JsonNode entradas) {
        for (var e : entradas) if ("FERTILIZANTE_MINERAL".equals(e.path("tipo").asText())
                && !DocumentoAgricola.unidadeOperacional(e.at("/quantidade/unidade").asText())
                && "INFORMADO".equals(e.path("declaracao").asText())) return true;
        return false;
    }
    private void phAssinatura(ObjectNode item, FatoresEfetivos.Efetivo ph, JsonNode contexto) {
        item.put("valor", ph.valorCanonico()).put("unidade", ph.unidade()).put("origem", ph.tipo()).put("escopo", ph.escopo()).put("disponibilidade", ph.disponibilidade());
        if (!ph.manual()) item.set("versaoRegional", contexto.path("versaoRegional"));
    }
    private JsonNode soloNitrogenioConsumido(DocumentoAgricola documento, JsonNode contexto, IrrigacaoInsumos irrigacao) {
        var valores = json.createArrayNode();
        if (DadosNitrogenioCiclo.escoposDistribuidos(documento)) for (var id : documento.talhaoIds()) {
            JsonNode solo = null;
            for (var t : contexto.path("talhoes")) if (id.toString().equals(t.path("id").asText())) solo = t.path("solo");
            soloAssinatura(valores.addObject().put("talhaoId", id.toString()), solo, contexto, irrigacao.noEscopo(id));
        }
        else soloAssinatura(valores.addObject().put("escopo", "CICLO_CONSOLIDADO"), null, contexto, irrigacao.ciclo());
        return valores;
    }
    private void soloAssinatura(ObjectNode alvo, JsonNode solo, JsonNode contexto, FatoresSoloNitrogenio.Decisao irrigacao) {
        if (irrigacao != null) decisaoSolo(alvo.putObject("irrigacao"), irrigacao, contexto);
        decisaoSolo(alvo.putObject("precipitacao"), FatoresSoloNitrogenio.chuva(contexto), contexto);
        decisaoSolo(alvo.putObject("argila"), FatoresSoloNitrogenio.solo(solo, contexto, "teorArgilaPercentual", "clayContent", "%"), contexto);
        decisaoSolo(alvo.putObject("carbono"), FatoresSoloNitrogenio.solo(solo, contexto, "carbonoOrganicoSolo", "corg", "t C/ha"), contexto);
    }
    private void decisaoSolo(ObjectNode alvo, FatoresSoloNitrogenio.Decisao d, JsonNode contexto) {
        alvo.put("valor", d.canonico()).put("unidade", d.unidade()).put("origem", d.origem()).put("disponibilidade", d.disponibilidade());
        if ("REGIONAL_CONGELADO".equals(d.origem())) alvo.set("versaoRegional", contexto.path("versaoRegional"));
    }
    private void fracaoAssinatura(ObjectNode item, FatoresProducao.Decisao fracao, JsonNode contexto) {
        item.put("valor", fracao.canonico()).put("unidade", fracao.unidade()).put("origem", fracao.origem()).put("escopo", "CICLO").put("disponibilidade", fracao.disponibilidade());
        if ("CATALOGO_CONGELADO".equals(fracao.origem())) item.set("versaoCatalogo", contexto.at("/catalogos/culturas/versao"));
    }
    private com.agricycle.p03.fertilizantes.CatalogoComposicaoFertilizantes catalogoFertilizantes(JsonNode contexto) {
        var dados = contexto.at("/catalogos/fertilizantes/dados");
        var composicoes = dados.isArray() ? Arrays.asList(json.convertValue(dados, com.agricycle.p03.fertilizantes.ComposicaoFertilizante[].class)) : List.<com.agricycle.p03.fertilizantes.ComposicaoFertilizante>of();
        return new com.agricycle.p03.fertilizantes.CatalogoComposicaoFertilizantes(composicoes);
    }

    private boolean consome(JsonNode entrada, String motor, Set<String> tipos, JsonNode contexto) {
        if (DocumentoAgricola.unidadeOperacional(entrada.at("/quantidade/unidade").asText())) return false;
        if ("CO2_FOSSIL".equals(motor)) {
            var e = json.convertValue(entrada, DocumentoAgricola.Entrada.class);
            var catalogo = catalogoFertilizantes(contexto);
            if (!dadosCo2.exigeMapeamentoCo2(e, catalogo)) return false;
            if (e.declaracao() != DocumentoAgricola.Declaracao.INFORMADO || e.tipo() == DocumentoAgricola.TipoEntrada.CORRETIVO && e.co2Fossil() == null) return true;
            try { return dadosCo2.classificar(e, catalogo) != null; }
            catch (com.agricycle.p03.comum.ApiException pendente) { return true; }
        }
        return tipos.contains(entrada.path("tipo").asText());
    }
    private ObjectNode entradaConsumida(JsonNode entrada, String motor, JsonNode contexto) {
        var copia = json.createObjectNode(); copiar(entrada, copia, "id", "produto", "tipo", "declaracao", "quantidade");
        switch (motor) {
            case "AMONIA" -> {
                mineralConsumido(entrada, copia, contexto, motor);
                vinhacaConsumida(entrada, copia);
                if (entrada.hasNonNull("esterco")) copiar(entrada.path("esterco"), copia.putObject("esterco"), "grupoAnimal", "tipo", "densidadeKgM3", "fatorSazonalPercentual");
            }
            case "NO2", "NITRATE_LEACHING", "N2O_AR" -> {
                mineralConsumido(entrada, copia, contexto, motor);
                vinhacaConsumida(entrada, copia);
                if (entrada.hasNonNull("esterco")) copiar(entrada.path("esterco"), copia.putObject("esterco"), "grupoAnimal", "tipo", "densidadeKgM3", "percentualN");
                if ("TORTA_FILTRO".equals(entrada.path("tipo").asText()) && entrada.hasNonNull("composicaoResiduo")) {
                    var composicao = copia.putObject("composicaoResiduo");
                    copiar(entrada.path("composicaoResiduo"), composicao, "percentualN");
                    canonizarNumeros(composicao, "percentualN");
                }
            }
            case "CO2_FOSSIL" -> {
                mineralConsumido(entrada, copia, contexto, motor);
                if (entrada.hasNonNull("co2Fossil")) copiar(entrada.path("co2Fossil"), copia.putObject("co2Fossil"), "tipo");
            }
            case "METAIS_PESADOS" -> analiseMetais(entrada, copia, contexto);
            case "PESTICIDAS_PESTLCI" -> {
                copia.remove(List.of("produto", "quantidade"));
                var registros = copia.putArray("pestLci");
                for (var registro : entrada.path("pestLci")) {
                    var r = json.convertValue(registro, PestLciAgricola.class);
                    var s = PreparacaoPestLciCiclo.selecionar(r);
                    var efetivo = registros.addObject(); copiar(registro, efetivo, "id", "substancia", "cas", "versao");
                    efetivo.putObject("valoresEfetivos").put("ar", s.ar()).put("arInicial", s.arInicial())
                            .put("campo", s.campo()).put("foraCampo", s.foraCampo()).put("parInicial", s.parInicial())
                            .put("fora", s.fora()).put("foraInicial", s.foraInicial());
                }
            }
        }
        // Somente medidas desta aplicação: identidade, classificação e unidades não são normalizadas.
        if (Set.of("AMONIA", "NO2", "NITRATE_LEACHING", "N2O_AR", "CO2_FOSSIL", "METAIS_PESADOS").contains(motor)) {
            canonizarNumeros(copia.path("quantidade"), "valor");
            canonizarNumeros(copia.path("mineral"), "densidadeKgM3");
            canonizarNumeros(copia.path("mineral").path("composicaoManual"), "percentualN", "percentualP2o5", "percentualK2o");
            canonizarNumeros(copia.path("esterco"), "densidadeKgM3", "percentualN", "fatorSazonalPercentual");
        }
        return copia;
    }

    private void canonizarNumeros(JsonNode bloco, String... campos) {
        if (!bloco.isObject()) return;
        for (String campo : campos) {
            var raw = bloco.path(campo);
            if (!raw.isTextual() || !raw.asText().matches("\\d+(\\.\\d+)?")) continue;
            var numero = new java.math.BigDecimal(raw.asText());
            if (numero.scale() <= 6 && numero.precision() - numero.scale() <= 18)
                ((ObjectNode) bloco).put(campo, numero.stripTrailingZeros().toPlainString());
        }
    }

    private void vinhacaConsumida(JsonNode entrada, ObjectNode copia) {
        if (!"VINHACA".equals(entrada.path("tipo").asText())) return;
        var n = FatoresAplicacoes.vinhaca(entrada.path("vinhaca"));
        copia.putObject("vinhacaEfetiva").put("valor", n.canonico()).put("unidade", "kg N/m3")
                .put("origem", n.origem()).put("disponibilidade", n.disponibilidade());
    }

    private void mineralConsumido(JsonNode entrada, ObjectNode copia, JsonNode contexto, String motor) {
        boolean co2 = "CO2_FOSSIL".equals(motor);
        if (!co2 && !"FERTILIZANTE_MINERAL".equals(entrada.path("tipo").asText())) return;
        var m = copia.putObject("mineral");
        String unidade = entrada.path("quantidade").path("unidade").asText();
        if (Set.of("L/ha", "L", "m3/ha", "m3").contains(unidade)) copiar(entrada.path("mineral"), m, "densidadeKgM3");
        if (!co2) copiar(entrada.path("mineral"), m, "grupo");
        var conhecida = "FERTILIZANTE_MINERAL".equals(entrada.path("tipo").asText()) ? catalogoFertilizantes(contexto).buscar(entrada.path("produto").asText()) : Optional.<com.agricycle.p03.fertilizantes.ComposicaoFertilizante>empty();
        if (conhecida.isPresent()) {
            var npk = conhecida.get();
            m.putObject("composicaoEfetiva").put("origem", "CATALOGO_CONGELADO").put("fracaoN", npk.fracaoNitrogenio())
                    .put("fracaoP2o5", npk.fracaoP2o5()).put("fracaoK2o", npk.fracaoK2o());
        } else if (!co2 || Set.of("UREIA", "UAN", "UAS").contains(entrada.at("/co2Fossil/tipo").asText())) {
            copiar(entrada.path("mineral").path("composicaoManual"), m.putObject("composicaoManual"), "percentualN", "percentualP2o5", "percentualK2o");
        }
    }

    private JsonNode teoresMetais(JsonNode teores) {
        var resultado = json.createObjectNode();
        copiar(teores, resultado, "unidade", "valores");
        return resultado;
    }
    private void analiseMetais(JsonNode entrada, ObjectNode copia, JsonNode contexto) {
        if (!"INFORMADO".equals(entrada.path("declaracao").asText())) {
            copia.remove(List.of("produto", "quantidade"));
            return;
        }
        var original = json.convertValue(entrada, DocumentoAgricola.Entrada.class);
        var composicao = ReferenciaMetaisProdutos.efetiva(original);
        JsonNode analise = json.valueToTree(composicao);
        var efetiva = copia.putObject("metais");
        if (!ReferenciaMetaisProdutos.manual(original)) efetiva.put("versaoReferencia", ReferenciaMetaisProdutos.CATALOGO.versao());
        efetiva.set("teores", teoresMetais(analise.path("teores")));
        String base = analise.path("teores").path("unidade").asText();
        if ("mg/kg MS".equals(base)) copiar(analise, efetiva, "fracaoMateriaSeca");
        boolean volume = Set.of("L", "L/ha", "m3", "m3/ha").contains(entrada.path("quantidade").path("unidade").asText());
        if ("mg/L".equals(base) != volume) {
            String bloco = entrada.hasNonNull("mineral") ? "mineral" : "esterco";
            String densidade = entrada.path(bloco).path("densidadeKgM3").asText("");
            if (!densidade.isBlank()) {
                copia.putObject(bloco).put("densidadeKgM3", densidade);
                // Uma densidade analítica preenchida simultaneamente é uma duplicação inválida, não um backup.
                if (!analise.path("densidadeKgM3").path("valor").asText("").isBlank()) copiar(analise, efetiva, "densidadeKgM3");
            } else copiar(analise, efetiva, "densidadeKgM3");
        }
        if (Set.of("mg/kg N", "mg/kg P2O5", "mg/kg K2O").contains(base)) {
            var mineral = copia.has("mineral") ? (ObjectNode) copia.path("mineral") : copia.putObject("mineral");
            var conhecida = catalogoFertilizantes(contexto).buscar(entrada.path("produto").asText());
            if (conhecida.isPresent()) {
                var npk = conhecida.get();
                mineral.putObject("composicaoEfetiva").put("origem", "CATALOGO_CONGELADO")
                        .put("fracaoN", npk.fracaoNitrogenio()).put("fracaoP2o5", npk.fracaoP2o5()).put("fracaoK2o", npk.fracaoK2o())
                        .set("versaoCatalogo", contexto.at("/catalogos/fertilizantes/versao"));
            } else copiar(entrada.path("mineral").path("composicaoManual"), mineral.putObject("composicaoManual"), "percentualN", "percentualP2o5", "percentualK2o");
        }
    }
}
