package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Color;
import java.io.IOException;
import java.math.*;
import java.text.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

/** Apresentação dos dados congelados; não altera cálculos, normalizações ou o ICV. */
final class RelatorioEditorialPdf {
    private static final float X = 46, W = 503, BASE = 59;
    private static final Color FOREST = new Color(24, 61, 49), GREEN = new Color(36, 105, 76);
    private static final Color INK = new Color(38, 54, 46), MUTED = new Color(83, 105, 94);
    private static final Color SOFT = new Color(237, 245, 239), LINE = new Color(211, 225, 216);
    private static final Color BLUE = new Color(15, 107, 148), BLUE_SOFT = new Color(234, 244, 248);
    private final PDDocument pdf;
    private final PDType0Font regular, bold;
    private final PDImageXObject logo;
    private PDPageContentStream page;
    private float y;
    private String chapter = "Resumo do Inventário";
    private int chapterNumber, subsection;
    private boolean guidePending;
    private JsonNode snapshot;
    private List<Reference> references;
    private record Reference(String citation, Set<String> engines) { }
    private record Field(String label, String value) { }

    RelatorioEditorialPdf(PDDocument pdf, PDType0Font regular, PDType0Font bold) throws IOException {
        this.pdf = pdf; this.regular = regular; this.bold = bold;
        try (var input = Objects.requireNonNull(getClass().getResourceAsStream("/exportacao/agricycle-logo.png"))) {
            logo = PDImageXObject.createFromByteArray(pdf, input.readAllBytes(), "AgriCycle");
        }
    }

    void render(JsonNode s) throws IOException {
        snapshot = s; references = references(s);
        Set<String> modules = new HashSet<>(); s.path("modulos").forEach(m -> modules.add(m.asText()));
        cover(s, modules); scopeAndData(s, modules);
        if (modules.contains("RESULTADOS")) results(s);
        if (modules.contains("METODOLOGIA") || modules.contains("RASTREABILIDADE")) methodology(s, modules);
        if (modules.contains("METODOLOGIA")) bibliography();
        identification(s); page.close(); page = null;
        int number = 0;
        for (var p : pdf.getPages()) try (var footer = new PDPageContentStream(pdf, p, PDPageContentStream.AppendMode.APPEND, true)) {
            footer.setStrokingColor(LINE); footer.setLineWidth(.5f); footer.moveTo(X, 46); footer.lineTo(X + W, 46); footer.stroke();
            brand(footer, X, 22, 49);
            text(footer, "Inventário do ciclo de vida | Revisão " + s.at("/revisao/numero").asText("1"), regular, 7, X + 61, 29, MUTED);
            String counter = (++number) + " / " + pdf.getNumberOfPages();
            text(footer, counter, bold, 8, X + W - width(counter, bold, 8), 29, GREEN);
        }
    }

    private void cover(JsonNode s, Set<String> modules) throws IOException {
        newPage(false); brand(page, X, 792, 145);
        metaAt("REVISÃO", s.at("/revisao/numero").asText("1") + " | FINAL", X + 309, 812, 82);
        metaAt("EMISSÃO UTC", dateInstant(s.path("geradoEmUtc").asText()), X + 410, 812, 93);
        y = 720;
        text(page, "RELATÓRIO TÉCNICO | INVENTÁRIO DO CICLO DE VIDA", bold, 8, X + 16, y, GREEN); y -= 27;
        float top = y + 15;
        for (String l : wrap(value(s.at("/revisao/nome"), "Inventário do ciclo de vida"), bold, 28, W - 18)) {
            ensure(36); text(page, l, bold, 28, X + 16, y, FOREST); y -= 34;
        }
        rect(X, y + 13, 4, Math.max(15, top - y - 13), GREEN);
        var farm = s.at("/revisao/contexto/fazenda"); String location = visible(localizacao(farm));
        block(value(farm.path("nome"), "Fazenda avaliada") + (location.isBlank() ? "" : " | " + location), regular, 11, MUTED, 15, X + 16, W - 18); y -= 14;
        if (demonstration(s)) {
            panel("EXEMPLO COM DADOS SINTÉTICOS. Uso exclusivo para demonstração; não utilizar em declarações ambientais.", new Color(255, 248, 235), new Color(133, 86, 12)); y -= 7;
        }
        var metrics = new ArrayList<Field>();
        metrics.add(new Field("PERÍODO AVALIADO", period(s.at("/revisao/dataInicial").asText(), s.at("/revisao/dataFinal").asText())));
        if (s.path("ciclos").size() == 1) {
            var d = s.path("ciclos").get(0).path("documento");
            metrics.add(new Field("ÁREA DO CICLO", measure(d.path("area"))));
            metrics.add(new Field(d.hasNonNull("safra") ? "PRODUTIVIDADE DO TALHÃO" : "PRODUÇÃO DO CICLO", production(d)));
            metrics.add(new Field("NORMALIZAÇÃO", "Por ha e por kg de " + culture(s, d.path("culturaCodigo").asText())));
        } else {
            metrics.add(new Field("REFERÊNCIA", "Por Ciclo")); metrics.add(new Field("CICLOS INCLUÍDOS", Integer.toString(s.path("ciclos").size())));
            metrics.add(new Field("NORMALIZAÇÃO", "Por ha e por kg do respectivo produto"));
        }
        metrics(metrics);
        if (modules.contains("RESULTADOS")) {
            y -= 7; heading("Principais fluxos do inventário", 14);
            note("Destaques por Ciclo. Substâncias, compartimentos e bases temporais permanecem separados; os fluxos completos estão nas tabelas do inventário.");
            for (var cycle : s.path("ciclos")) {
                var selected = highlights(cycle.path("id").asText()); if (selected.isEmpty()) continue;
                String title = "Ciclo " + cycle.path("numero").asText() + " | "
                        + value(cycle.at("/documento/nome"), culture(s, cycle.at("/documento/culturaCodigo").asText()));
                // A identificação precisa acompanhar a primeira fileira, inclusive em uma continuação.
                ensure(113 + 16 * wrap(title, bold, 9, W).size());
                heading(title, 9);
                for (int offset = 0; offset < selected.size(); offset += 3) {
                    if (y - 113 < BASE) {
                        newPage(true);
                        heading(title + " (continuação)", 9);
                    }
                    for (int i = 0; i < Math.min(3, selected.size() - offset); i++) card(selected.get(offset + i), X + i * 171, y, 161, 102);
                    y -= 112;
                }
            }
        } else { y -= 8; note("A composição desta entrega não inclui resultados ambientais. Os dados e as referências de produção dos Ciclos acompanham o relatório."); }
        readerGuide(true);
    }

    private List<JsonNode> highlights(String cycleId) {
        List<JsonNode> flows = new ArrayList<>(), selected = new ArrayList<>();
        for (var c : snapshot.path("contribuicoes")) if (cycleId.equals(c.path("cicloId").asText())) flows.add(c);
        for (String engine : List.of("CARBON_UPTAKE", "CO2_FOSSIL", "N2O_AR", "AMONIA", "NITRATE_LEACHING", "FOSFORO_AGUA"))
            for (var c : flows) if (engine.equals(c.path("motor").asText()) && selected.size() < 6) selected.add(c);
        if (selected.isEmpty()) selected.addAll(flows.subList(0, Math.min(6, flows.size())));
        return selected;
    }

    private void card(JsonNode flow, float x, float top, float w, float h) throws IOException {
        boolean removal = "REMOCAO_DO_AR".equals(flow.path("direcao").asText()); Color accent = removal ? BLUE : GREEN;
        rounded(x, top - h, w, h, 5, Color.WHITE, LINE); line(x + 5, top, x + w - 5, top, accent, 2);
        float yy = top - 14;
        for (String l : wrap(flowName(flow), bold, 7.8f, w - 20)) { text(page, l, bold, 7.8f, x + 10, yy, INK); yy -= 10; }
        text(page, "BASE " + temporal(flow.path("baseTemporal").asText()).toUpperCase(Locale.ROOT), bold, 6.5f, x + 10, yy - 2, accent);
        var q = PacoteIcv.normalizar(flow); String amount = normalizedResultNumber(q.porHa(), q.absoluto()); float size = 19;
        while (width(amount, bold, size) > w - 20 && size > 11) size -= .5f;
        text(page, amount, bold, size, x + 10, yy - 24, accent);
        text(page, flow.path("unidade").asText() + "/ha", regular, 7, x + 10, yy - 36, MUTED);
        text(page, normalizedResultNumber(q.porKgProduto(), q.absoluto()) + " " + flow.path("unidade").asText() + "/kg de produto", regular, 7, x + 10, top - h + 23, INK);
        line(x + 10, top - h + 16, x + w - 10, top - h + 16, LINE, .4f);
        text(page, removal ? "Remoção do ar" : environment(flow), regular, 6.8f, x + 10, top - h + 6, MUTED);
    }

    private void readerGuide(boolean deferIfNeeded) throws IOException {
        String precisao = duasCasas() ? "Duas casas decimais, com notação científica abaixo de 0,01"
                : "Até 3 algarismos significativos, com notação científica abaixo de 0,001";
        List<Field> left = List.of(new Field("Unidades e precisão", precisao + " ou a partir de 1.000.000. O CSV conserva a precisão dos dados."),
                new Field("Remoções e emissões", "Entradas do ambiente e emissões são separadas. Não há soma automática em CO2 equivalente."));
        List<Field> right = List.of(new Field("Base temporal", "Ciclo, anual e evento permanecem distintos. A normalização não converte uma base na outra."),
                new Field("Zero e ausência", "Zero é um resultado calculado; a ausência de um fluxo não significa emissão nula."));
        float cw = (W - 38) / 2, height = Math.max(guideHeight(left, cw), guideHeight(right, cw)) + 55;
        if (deferIfNeeded && y - height - 6 < BASE) { guidePending = true; return; }
        ensure(height + 6); y -= 5; rounded(X, y - height, W, height, 5, new Color(245, 249, 246), null);
        text(page, "Como ler este relatório", bold, 9, X + 12, y - 17, GREEN);
        text(page, "Critérios de apresentação dos resultados", regular, 7.3f, X + 12, y - 30, MUTED);
        guideColumn(left, X + 12, y - 46, cw); guideColumn(right, X + 26 + cw, y - 46, cw); y -= height + 8;
    }
    private float guideHeight(List<Field> fields, float w) throws IOException {
        float height = 0; for (var f : fields) height += 12 + wrap(f.value, regular, 7.3f, w).size() * 10 + 6; return height;
    }
    private void guideColumn(List<Field> fields, float x, float yy, float w) throws IOException {
        for (var f : fields) {
            text(page, f.label, bold, 7.5f, x, yy, INK); yy -= 12;
            for (String l : wrap(f.value, regular, 7.3f, w)) { text(page, l, regular, 7.3f, x, yy, INK); yy -= 10; } yy -= 6;
        }
    }

    private void scopeAndData(JsonNode s, Set<String> modules) throws IOException {
        chapter("Escopo e dados declarados", "Dados agrícolas que identificam o recorte e a produção a que os resultados se referem.");
        if (guidePending && !modules.contains("RESULTADOS")) { readerGuide(false); guidePending = false; y -= 6; }
        section("Propriedade e recorte da avaliação"); var f = s.at("/revisao/contexto/fazenda");
        fieldGrid(List.of(new Field("FAZENDA", value(f.path("nome"), "Fazenda avaliada")), new Field(f.hasNonNull("municipio") ? "MUNICÍPIO" : "REGIÃO (CADASTRO ANTERIOR)", localizacao(f)),
                new Field("ÁREA TOTAL", f.hasNonNull("areaTotal") ? numberText(f.path("areaTotal").asText()) + " ha" : "Não informada"),
                new Field("ÁREA PRODUTIVA", f.hasNonNull("areaProdutiva") ? numberText(f.path("areaProdutiva").asText()) + " ha" : "Não informada"),
                new Field("RECORTE DA AVALIAÇÃO", scope(s.path("escopo").asText()) + " | " + s.path("selecaoNome").asText()),
                new Field("ORGANIZAÇÃO TERRITORIAL", "COM_TALHOES".equals(s.at("/revisao/modoTerritorial").asText()) ? "Com Talhões" : "Sem Talhões")));
        section("Produção de referência por Ciclo"); List<List<String>> refs = new ArrayList<>();
        for (var ref : s.path("fluxosReferencia")) refs.add(List.of("Ciclo " + cycle(s, ref.path("cicloId").asText()), ref.path("produto").asText(),
                numberText(ref.path("quantidade").asText()) + " " + ref.path("unidadeSi").asText()));
        table(List.of("Ciclo", "Produto", "Produção real"), new float[]{64, 246, 193}, refs, Set.of(2), "Produção de referência");
        note("A referência é obtida da produção real de cada Ciclo. Quantidades por hectare e por kg usam a área e o respectivo produto do próprio Ciclo, sem somar culturas ou áreas sobrepostas.");
        if (modules.contains("INSUMOS")) inputs(s);
    }
    private void inputs(JsonNode s) throws IOException {
        section("Insumos declarados - entradas da tecnosfera"); List<List<String>> rows = new ArrayList<>();
        boolean comTalhoes = "COM_TALHOES".equals(s.at("/revisao/modoTerritorial").asText());
        Map<String, String> talhoes = new HashMap<>();
        for (var t : s.at("/revisao/contexto/talhoes")) talhoes.put(t.path("id").asText(), visible(t.path("nome").asText()));
        for (var c : s.path("ciclos")) for (var insumo : InsumoDeclarado.doCiclo(c)) {
            var entry = insumo.entrada();
            String product = entry.path("produto").asText();
            List<String> row = new ArrayList<>();
            row.add(c.path("numero").asText());
            if (comTalhoes) row.add(insumo.talhaoId() == null ? "Ciclo inteiro" : talhoes.getOrDefault(insumo.talhaoId(), "Não identificado"));
            row.add(visible(insumo.etapa()));
            row.add("Urea".equalsIgnoreCase(product) ? "Ureia" : visible(product));
            row.add(measure(entry.path("quantidade")));
            rows.add(row);
        }
        if (comTalhoes)
            table(List.of("Ciclo", "Talhão", "Etapa", "Produto", "Quantidade declarada"), new float[]{38, 98, 100, 150, 117}, rows, Set.of(4), "Insumos declarados");
        else
            table(List.of("Ciclo", "Etapa", "Produto", "Quantidade declarada"), new float[]{38, 124, 174, 167}, rows, Set.of(3), "Insumos declarados");
        if (rows.isEmpty()) note("Não há insumos declarados no recorte desta entrega.");
        note("As quantidades mantêm a unidade informada. A presença de um insumo não constitui, por si só, uma emissão ambiental.");
    }

    private void results(JsonNode s) throws IOException {
        chapter("Inventário de fluxos", "Entradas e saídas ambientais por Ciclo, com quantidades totais e normalizadas por hectare e por kg de produto.");
        if (guidePending) { readerGuide(false); guidePending = false; y -= 6; }
        note("Total mantém a base indicada. Por 1 ha: unidade/ha; Por 1 kg: unidade/kg de produto. Normalizar não anualiza o Ciclo.");
        for (var cycle : s.path("ciclos")) {
            var groups = groups(s, cycle.path("id").asText());
            if (groups.isEmpty()) continue;
            String anoMetais = groups.values().stream().flatMap(List::stream)
                    .filter(c -> "METAIS_PESADOS".equals(c.path("motor").asText()) && c.hasNonNull("anoReferencia"))
                    .map(c -> c.path("anoReferencia").asText()).findFirst().orElse("");
            ensure(138);
            cycleBand(cycle, anoMetais);
            var t = new Table(List.of("Fluxo elementar", "Base", "Un.", "Total na base indicada", "Por 1 ha", "Por 1 kg"), new float[]{160, 41, 33, 85, 88, 96}, Set.of(3, 4, 5),
                    "Ciclo " + cycle.path("numero").asText() + " | " + culture(s, cycle.at("/documento/culturaCodigo").asText()));
            for (var group : groups.entrySet()) {
                t.group(group.getKey(), group.getKey().startsWith("Remoções"));
                for (var flow : group.getValue()) {
                    var q = PacoteIcv.normalizar(flow);
                    t.row(List.of(flowName(flow), temporal(flow.path("baseTemporal").asText()), flow.path("unidade").asText(), resultNumber(q.absoluto()), normalizedResultNumber(q.porHa(), q.absoluto()), normalizedResultNumber(q.porKgProduto(), q.absoluto())));
                }
            }
            t.end(); nitrate(s, cycle.path("id").asText());
        }
        if (!s.path("declaracoes").isEmpty()) {
            section("Declarações sem cálculo ambiental");
            for (var declaration : s.path("declaracoes")) {
                var d = declaration.has("declaracao") ? declaration.path("declaracao") : declaration;
                field("Descrição", visible(value(d.path("tipoResiduo"), d.path("descricao").asText())));
                if (d.has("quantidade")) field("Quantidade declarada", measure(d.path("quantidade")));
                if (d.has("destino")) field("Destino informado", visible(d.path("destino").asText()));
            }
        }
    }
    private LinkedHashMap<String, List<JsonNode>> groups(JsonNode s, String cycleId) {
        LinkedHashMap<String, List<JsonNode>> found = new LinkedHashMap<>(), ordered = new LinkedHashMap<>();
        for (var c : s.path("contribuicoes")) if (cycleId.equals(c.path("cicloId").asText())) {
            String key = "REMOCAO_DO_AR".equals(c.path("direcao").asText()) ? "Remoções do ar - entrada do ambiente" : emissionTitle(environment(c));
            found.computeIfAbsent(key, k -> new ArrayList<>()).add(c);
        }
        for (String key : List.of("Remoções do ar - entrada do ambiente", "Emissões para o ar", "Emissões para a água subterrânea", "Emissões para a água superficial",
                "Emissões para a água - sem subcompartimento especificado", "Emissões para o solo agrícola", "Emissões para o solo natural", "Emissões para o solo"))
            if (found.containsKey(key)) ordered.put(key, found.remove(key));
        ordered.putAll(found); return ordered;
    }
    private void cycleBand(JsonNode cycle, String anoMetais) throws IOException {
        String title = "Ciclo " + cycle.path("numero").asText() + " | " + value(cycle.at("/documento/nome"), "Produção agrícola");
        var lines = wrap(title, bold, 10, W - 20);
        var details = wrap("Área: " + measure(cycle.at("/documento/area"))
                + (cycle.path("documento").hasNonNull("safra") ? " | Produtividade: " : " | Produção: ") + production(cycle.path("documento")) + " | "
                + period(cycle.at("/documento/dataInicial").asText(), cycle.at("/documento/dataFinal").asText())
                + (anoMetais.isEmpty() ? "" : " | Metais no ano agrícola " + anoMetais), regular, 8, W - 20);
        ensure(Math.min(640, lines.size() * 13 + details.size() * 11 + 85));
        for (String l : lines) { ensure(16); text(page, l, bold, 10, X + 8, y - 12, FOREST); y -= 13; }
        for (String l : details) { ensure(14); text(page, l, regular, 8, X + 8, y - 12, MUTED); y -= 11; } y -= 10;
    }
    private void nitrate(JsonNode s, String cycleId) throws IOException {
        for (var m : s.path("motores")) if (cycleId.equals(m.path("cicloId").asText()) && "NITRATE_LEACHING".equals(m.path("motor").asText())) {
            var r = m.at("/snapshotAtual/resultado");
            if (r.has("nitratoLciKgNo3HaAno") && r.has("nitratoTotalTecnicoKgNo3HaAno")) {
                String detail = "Fluxo de nitrato do inventário: " + resultNumber(r.path("nitratoLciKgNo3HaAno").decimalValue()) + " kg NO3/ha/ano. Total técnico de nitrato: "
                        + resultNumber(r.path("nitratoTotalTecnicoKgNo3HaAno").decimalValue()) + " kg NO3/ha/ano. O total técnico é diagnóstico; os dois valores não devem ser somados.";
                ensure(25 + wrap(detail, regular, 7.8f, W).size() * 11); heading("Lixiviação de nitrato", 9); note(detail);
            }
        }
    }

    private void methodology(JsonNode s, Set<String> modules) throws IOException {
        boolean meta = modules.contains("METODOLOGIA"), trace = modules.contains("RASTREABILIDADE"); List<JsonNode> engines = new ArrayList<>();
        for (var m : s.path("motores")) if (!m.path("motor").asText().isBlank() && m.hasNonNull("snapshotAtual") && "ATUAL".equals(m.path("situacao").asText())) engines.add(m);
        var m = s.at("/preparacaoEntrega/dados/metadados"); List<List<String>> metadata = new ArrayList<>();
        if (meta) for (var c : ContratoPreparacaoEntrega.METADADOS_REGISTRADOS) {
            if (Set.of("fonte", "referencias", "metodoQualidadeDados").contains(c.codigo())) continue; String value = visible(m.path(c.codigo()).asText());
            if (!value.isBlank() && ContratoPreparacaoEntrega.completo(c, m.path(c.codigo()))) metadata.add(List.of(c.rotulo(), value));
        }
        if (engines.isEmpty() && metadata.isEmpty()) return;
        chapter(meta ? "Metodologia aplicada" : "Rastreabilidade dos cálculos", "Métodos e versões efetivamente registrados nos cálculos dos Ciclos incluídos nesta entrega.");
        if (!metadata.isEmpty()) { section("Informações complementares preservadas"); table(List.of("Informação", "Descrição"), new float[]{166, 337}, metadata, Set.of(), "Informações complementares"); }
        if (engines.isEmpty()) return;
        section(trace ? "Modelos e versões dos cálculos" : "Modelos de cálculo aplicados"); List<List<String>> rows = new ArrayList<>();
        for (var engine : engines) {
            String code = engine.path("motor").asText(); var row = new ArrayList<String>();
            row.add(motorName(code) + "\nCiclo " + cycle(s, engine.path("cicloId").asText()));
            if (meta) { row.add(methodName(code)); row.add(referenceNumbers(code)); }
            if (trace) row.add(visible(engine.at("/snapshotAtual/versaoMotor").asText())); rows.add(row);
        }
        if (meta && trace) table(List.of("Cálculo / Ciclo", "Base metodológica", "Ref.", "Versão registrada"), new float[]{153, 119, 43, 188}, rows, Set.of(), "Modelos de cálculo");
        else if (meta) table(List.of("Cálculo / Ciclo", "Base metodológica", "Referências"), new float[]{200, 205, 98}, rows, Set.of(), "Modelos de cálculo");
        else table(List.of("Cálculo / Ciclo", "Versão registrada"), new float[]{205, 298}, rows, Set.of(), "Versões dos cálculos");
        if (meta) note("Os números entre colchetes identificam as referências bibliográficas desta entrega. São bases metodológicas, não evidência de medição dos insumos declarados.");
    }
    private List<Reference> references(JsonNode s) {
        Map<String, Set<String>> sources = new LinkedHashMap<>();
        for (var r : s.at("/bibliografia/referencias")) {
            String citation = visible(r.path("citacao").asText()).strip(); if (citation.isBlank()) continue;
            var engines = sources.computeIfAbsent(citation, k -> new LinkedHashSet<>()); r.path("motores").forEach(engine -> engines.add(engine.asText()));
        }
        for (String field : List.of("fonte", "referencias")) {
            String citation = visible(s.at("/preparacaoEntrega/dados/metadados").path(field).asText()).strip();
            if (!citation.isBlank() && !citation.matches("[A-Z0-9_:. -]+")) sources.computeIfAbsent(citation, k -> new LinkedHashSet<>());
        }
        return sources.entrySet().stream().map(e -> new Reference(e.getKey(), e.getValue())).toList();
    }
    private String referenceNumbers(String engine) {
        List<String> numbers = new ArrayList<>(); for (int i = 0; i < references.size(); i++) if (references.get(i).engines.contains(engine)) numbers.add(Integer.toString(i + 1));
        return numbers.isEmpty() ? "-" : "[" + String.join(", ", numbers) + "]";
    }
    private void bibliography() throws IOException {
        if (references.isEmpty()) return; chapter("Referências e fontes", "Referências bibliográficas dos métodos e das bases de dados utilizados no recorte da avaliação."); int index = 0;
        for (var reference : references) {
            var lines = wrap(reference.citation, regular, 7.8f, W - 26); ensure(Math.min(610, lines.size() * 11 + 13));
            String label = "[" + (++index) + "]"; text(page, label, bold, 7.8f, X, y, GREEN);
            for (String l : lines) {
                if (y - 11 < BASE) { newPage(true); text(page, label, bold, 7.8f, X, y, GREEN); }
                text(page, l, regular, 7.8f, X + 26, y, INK); y -= 11;
            } y -= 5;
        }
    }
    private void identification(JsonNode s) throws IOException {
        List<Field> fields = List.of(new Field("Responsável pela emissão", visible(s.path("autorNome").asText())),
                new Field("Emitido em", instant(s.path("geradoEmUtc").asText())), new Field("Revisão e formato", s.at("/revisao/numero").asText("1") + " | FINAL | PDF/A-2b"));
        float height = 43;
        for (var f : fields) height = Math.max(height, 25 + wrap(f.value, bold, 9, W / 3 - 16).size() * 12);
        ensure(height + 59); y -= 8; line(X, y + 4, X + W, y + 4, LINE, .6f); y -= 15; heading("Controle do documento", 13); fieldGrid(fields);
    }

    private void metrics(List<Field> fields) throws IOException {
        float w = W / fields.size(), height = 18;
        for (var f : fields) height = Math.max(height, 26 + wrap(f.value, bold, 9, w - 20).size() * 12);
        height += 12; ensure(height + 8); rounded(X, y - height, W, height, 5, Color.WHITE, LINE);
        for (int i = 0; i < fields.size(); i++) {
            float x = X + i * w; if (i > 0) line(x, y, x, y - height, LINE, .5f); float yy = y - 15;
            for (String l : wrap(fields.get(i).label, regular, 6.4f, w - 20)) { text(page, l, regular, 6.4f, x + 10, yy, MUTED); yy -= 8; } yy -= 6;
            for (String l : wrap(fields.get(i).value, bold, 9, w - 20)) { text(page, l, bold, 9, x + 10, yy, FOREST); yy -= 12; }
        } y -= height + 15;
    }
    private void fieldGrid(List<Field> fields) throws IOException {
        float w = W / 3;
        for (int offset = 0; offset < fields.size(); offset += 3) {
            float height = 43;
            for (int i = offset; i < Math.min(offset + 3, fields.size()); i++) height = Math.max(height, 25 + wrap(fields.get(i).value, bold, 9, w - 16).size() * 12);
            ensure(height + 5);
            for (int i = 0; i < 3 && offset + i < fields.size(); i++) {
                var f = fields.get(offset + i); float x = X + i * w; text(page, f.label, regular, 6.6f, x + 7, y - 12, MUTED); float yy = y - 28;
                for (String l : wrap(f.value, bold, 9, w - 16)) { text(page, l, bold, 9, x + 7, yy, INK); yy -= 12; }
            } y -= height; line(X, y, X + W, y, LINE, .5f);
        } y -= 11;
    }
    private void metaAt(String label, String value, float x, float yy, float w) throws IOException {
        text(page, label, regular, 6.5f, x, yy, MUTED); for (String l : wrap(value, bold, 9, w)) { yy -= 13; text(page, l, bold, 9, x, yy, INK); }
    }
    private void panel(String message, Color fill, Color ink) throws IOException {
        var lines = wrap(message, regular, 7.5f, W - 20); float height = lines.size() * 10 + 18;
        ensure(height + 4); rounded(X, y - height, W, height, 4, fill, null); float yy = y - 14;
        for (String l : lines) { text(page, l, regular, 7.5f, X + 10, yy, ink); yy -= 10; } y -= height + 8;
    }
    private void chapter(String title, String description) throws IOException {
        chapter = title; chapterNumber++; subsection = 0; newPage(true); float top = y;
        page.setNonStrokingColor(GREEN); circle(X + 11, top - 1, 11); page.fill(); String number = Integer.toString(chapterNumber);
        text(page, number, bold, 11, X + 11 - width(number, bold, 11) / 2, top - 5, Color.WHITE);
        for (String l : wrap(title, bold, 23, W - 35)) { text(page, l, bold, 23, X + 34, y - 7, FOREST); y -= 30; }
        y -= 8; paragraph(description); y -= 7;
    }
    private void section(String title) throws IOException { ensure(110); y -= 8; heading(chapterNumber + "." + (++subsection) + " " + title, 11); }
    private void heading(String value, float size) throws IOException {
        for (String l : wrap(value, bold, size, W)) { ensure(size + 9); text(page, l, bold, size, X, y, FOREST); y -= size + 7; }
    }
    private void paragraph(String value) throws IOException { block(value, regular, 9, INK, 13, X, W); y -= 5; }
    private void note(String value) throws IOException { block(value, regular, 7.8f, MUTED, 11, X, W); y -= 7; }
    private void block(String value, PDFont font, float size, Color color, float leading, float x, float w) throws IOException {
        for (String l : wrap(value, font, size, w)) { ensure(leading + 2); text(page, l, font, size, x, y, color); y -= leading; }
    }
    private void field(String label, String value) throws IOException { if (value == null || value.isBlank()) return; ensure(35); heading(label, 8); paragraph(value); }
    private void newPage(boolean header) throws IOException {
        if (page != null) page.close(); var p = new PDPage(PDRectangle.A4); pdf.addPage(p); page = new PDPageContentStream(pdf, p); y = 750;
        if (header) {
            brand(page, X, 800, 104); String revision = "Revisão " + snapshot.at("/revisao/numero").asText("1") + " | FINAL"; float size = 7.5f;
            while (width(chapter, regular, size) > 300 && size > 6) size -= .25f;
            text(page, chapter, regular, size, X + W - width(chapter, regular, size), 815, MUTED);
            text(page, revision, regular, 7, X + W - width(revision, regular, 7), 802, MUTED); line(X, 788, X + W, 788, LINE, .5f);
        }
    }
    private void ensure(float height) throws IOException { if (y - height < BASE) newPage(true); }
    private void brand(PDPageContentStream stream, float x, float yy, float width) throws IOException { stream.drawImage(logo, x, yy, width, width * logo.getHeight() / logo.getWidth()); }
    private void table(List<String> headers, float[] widths, List<List<String>> rows, Set<Integer> right, String context) throws IOException {
        if (rows.isEmpty()) return; var table = new Table(headers, widths, right, context);
        for (int i = 0; i < rows.size(); i++) table.row(rows.get(i), i == rows.size() - 1 ? 42 : 0); table.end();
    }

    /** Repete cabeçalho, grupo e contexto nas continuações, sem truncar linhas extensas. */
    private final class Table {
        private final List<String> headers; private final float[] widths; private final Set<Integer> right; private final String context;
        private String group; private boolean removal; private int row;
        private static final float FONT = 7.8f, LEADING = 10.5f, PAD = 7;
        Table(List<String> headers, float[] widths, Set<Integer> right, String context) throws IOException {
            this.headers = headers; this.widths = widths; this.right = right; this.context = context; ensure(75); header();
        }
        void group(String label, boolean isRemoval) throws IOException { group = label; removal = isRemoval; if (y - 49 < BASE) nextPage(); else groupBand(false); }
        private void groupBand(boolean continued) throws IOException {
            var lines = wrap(group + (continued ? " (continuação)" : ""), bold, FONT, W - 14); float height = lines.size() * LEADING + 10;
            rect(X, y - height, W, height, removal ? BLUE_SOFT : SOFT); float yy = y - 13;
            for (String l : lines) { text(page, l, bold, FONT, X + PAD, yy, removal ? BLUE : FOREST); yy -= LEADING; } y -= height;
        }
        void row(List<String> values) throws IOException {
            row(values, 0);
        }
        void row(List<String> values, float reserveAfter) throws IOException {
            List<List<String>> parts = new ArrayList<>(); int count = 1;
            for (int i = 0; i < widths.length; i++) { var lines = wrap(values.get(i), regular, FONT, widths[i] - PAD * 2); parts.add(lines); count = Math.max(count, lines.size()); }
            float height = Math.max(18, count * LEADING + 7); if (height < 600 && y - height - reserveAfter < BASE) nextPage(); int offset = 0;
            while (offset < count) {
                int available = (int) ((y - BASE - 7) / LEADING); if (available < 1) { nextPage(); continue; }
                int take = Math.min(count - offset, available); float partHeight = Math.max(18, take * LEADING + 7);
                if (y - partHeight < BASE) { nextPage(); continue; }
                if (row % 2 == 0) rect(X, y - partHeight, W, partHeight, new Color(248, 250, 248)); float x = X;
                for (int i = 0; i < parts.size(); i++) {
                    var cell = parts.get(i);
                    for (int j = 0; j < take && offset + j < cell.size(); j++) {
                        String value = cell.get(offset + j); float xx = right.contains(i) ? x + widths[i] - PAD - width(value, regular, FONT) : x + PAD;
                        text(page, value, regular, FONT, xx, y - 14 - j * LEADING, INK);
                    } x += widths[i];
                }
                y -= partHeight; line(X, y, X + W, y, LINE, .4f); offset += take; if (offset < count) nextPage();
            } row++;
        }
        private void header() throws IOException {
            List<List<String>> labels = new ArrayList<>(); int lines = 1;
            for (int i = 0; i < widths.length; i++) { var label = wrap(headers.get(i), bold, 7.3f, widths[i] - PAD * 2); labels.add(label); lines = Math.max(lines, label.size()); }
            float height = Math.max(25, lines * 10 + 12); rect(X, y - height, W, height, GREEN); float x = X;
            for (int i = 0; i < labels.size(); i++) {
                float yy = y - 14;
                for (String l : labels.get(i)) { float xx = right.contains(i) ? x + widths[i] - PAD - width(l, bold, 7.3f) : x + PAD; text(page, l, bold, 7.3f, xx, yy, Color.WHITE); yy -= 10; }
                x += widths[i];
            } y -= height;
        }
        private void nextPage() throws IOException {
            newPage(true); if (context != null) { heading(context + " (continuação)", 9); y -= 2; } header(); if (group != null) groupBand(true);
        }
        void end() { y -= 12; }
    }

    private void rect(float x, float yy, float w, float h, Color color) throws IOException { page.setNonStrokingColor(color); page.addRect(x, yy, w, h); page.fill(); }
    private void line(float x1, float y1, float x2, float y2, Color color, float size) throws IOException { page.setStrokingColor(color); page.setLineWidth(size); page.moveTo(x1, y1); page.lineTo(x2, y2); page.stroke(); }
    private void rounded(float x, float yy, float w, float h, float r, Color fill, Color stroke) throws IOException {
        float k = r * .5522848f;
        page.moveTo(x + r, yy); page.lineTo(x + w - r, yy); page.curveTo(x + w - r + k, yy, x + w, yy + r - k, x + w, yy + r);
        page.lineTo(x + w, yy + h - r); page.curveTo(x + w, yy + h - r + k, x + w - r + k, yy + h, x + w - r, yy + h);
        page.lineTo(x + r, yy + h); page.curveTo(x + r - k, yy + h, x, yy + h - r + k, x, yy + h - r);
        page.lineTo(x, yy + r); page.curveTo(x, yy + r - k, x + r - k, yy, x + r, yy); page.closePath();
        if (fill != null) page.setNonStrokingColor(fill); if (stroke != null) { page.setStrokingColor(stroke); page.setLineWidth(.6f); }
        if (fill != null && stroke != null) page.fillAndStroke(); else if (fill != null) page.fill(); else page.stroke();
    }
    private void circle(float x, float yy, float r) throws IOException {
        float k = r * .5522848f; page.moveTo(x + r, yy); page.curveTo(x + r, yy + k, x + k, yy + r, x, yy + r);
        page.curveTo(x - k, yy + r, x - r, yy + k, x - r, yy); page.curveTo(x - r, yy - k, x - k, yy - r, x, yy - r);
        page.curveTo(x + k, yy - r, x + r, yy - k, x + r, yy); page.closePath();
    }
    private void text(PDPageContentStream stream, String value, PDFont font, float size, float x, float yy, Color color) throws IOException {
        stream.beginText(); stream.setNonStrokingColor(color); stream.setFont(font, size); stream.newLineAtOffset(x, yy); stream.showText(safe(value)); stream.endText();
    }
    private float width(String value, PDFont font, float size) throws IOException { return font.getStringWidth(safe(value)) / 1000 * size; }
    private List<String> wrap(String value, PDFont font, float size, float limit) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String paragraph : value.split("\\R", -1)) {
            String current = "";
            for (String word : safe(paragraph).strip().split("\\s+")) {
                if (word.isEmpty()) continue; String candidate = current.isEmpty() ? word : current + " " + word;
                if (width(candidate, font, size) <= limit) { current = candidate; continue; }
                if (!current.isEmpty()) { lines.add(current); current = ""; }
                for (int cp : word.codePoints().toArray()) {
                    String letter = new String(Character.toChars(cp)); if (!current.isEmpty() && width(current + letter, font, size) > limit) { lines.add(current); current = ""; } current += letter;
                }
            } lines.add(current);
        } return lines;
    }
    private String safe(String value) throws IOException {
        var out = new StringBuilder(); for (int cp : value.codePoints().toArray()) {
            if (Character.isISOControl(cp)) out.append(' '); else if (regular.hasGlyph(cp)) out.appendCodePoint(cp);
            else out.append("[U+").append(Integer.toHexString(cp).toUpperCase(Locale.ROOT)).append(']');
        } return out.toString();
    }

    private boolean duasCasas() { return "COM_TALHOES".equals(snapshot.at("/revisao/modoTerritorial").asText()); }
    private String resultNumber(BigDecimal value) {
        if (value.signum() == 0) return duasCasas() ? "0,00" : "0";
        var rounded = value.round(new MathContext(3, RoundingMode.HALF_UP));
        int exponent = rounded.precision() - rounded.scale() - 1;
        // Com duas casas fixas, valores como 0,00219 apareceriam como 0,00.
        if (exponent < (duasCasas() ? -2 : -3) || exponent >= 6)
            return rounded.movePointLeft(exponent).setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " x 10^" + exponent;
        if (duasCasas()) return numberText(value.toPlainString());
        int decimals = Math.max(0, 2 - exponent);
        return new DecimalFormat("#,##0" + (decimals == 0 ? "" : "." + "#".repeat(decimals)), DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR"))).format(rounded);
    }
    private String normalizedResultNumber(BigDecimal value, BigDecimal absolute) {
        return value.signum() == 0 && absolute.signum() > 0 ? "< 1,00 x 10^-12" : resultNumber(value);
    }
    private static String flowName(JsonNode c) {
        String name = c.path("substancia").asText();
        if ("CO2".equals(name)) return switch (c.path("motor").asText()) { case "CARBON_UPTAKE" -> "CO2 removido do ar"; case "CO2_FOSSIL" -> "CO2 de calcário e ureia"; case "LUC_BRLUC" -> "CO2 de mudança de uso da terra"; case "BIOMASSA_QUEIMADA" -> "CO2 de queima de biomassa"; default -> "Dióxido de carbono (CO2)"; };
        return switch (name) { case "NH3" -> "Amônia (NH3)"; case "NO2" -> "Dióxido de nitrogênio (NO2)"; case "N2O" -> "Óxido nitroso (N2O)"; case "NO3" -> "Nitrato (NO3)"; case "NOx" -> "Óxidos de nitrogênio (NOx)"; case "CH4" -> "Metano (CH4)"; case "CO" -> "Monóxido de carbono (CO)"; case "P" -> "Fósforo (P)"; case "As" -> "Arsênio (As)"; case "Cd" -> "Cádmio (Cd)"; case "Cr" -> "Cromo (Cr)"; case "Cu" -> "Cobre (Cu)"; case "Hg" -> "Mercúrio (Hg)"; case "Pb" -> "Chumbo (Pb)"; default -> visible(name); };
    }
    private static String environment(JsonNode c) { return switch (c.path("compartimento").asText()) { case "AR" -> "Ar"; case "SOLO" -> "AGRICOLA".equals(c.path("subcompartimento").asText()) ? "Solo agrícola" : "NATURAL".equals(c.path("subcompartimento").asText()) ? "Solo natural" : "Solo"; case "AGUA" -> "SUPERFICIAL".equals(c.path("subcompartimento").asText()) ? "Água superficial" : "SUBTERRANEA".equals(c.path("subcompartimento").asText()) ? "Água subterrânea" : "Água"; case "TECNOSFERA" -> "Tecnosfera"; default -> c.path("compartimento").asText(); }; }
    private static String emissionTitle(String e) { return switch (e) { case "Ar" -> "Emissões para o ar"; case "Água subterrânea" -> "Emissões para a água subterrânea"; case "Água superficial" -> "Emissões para a água superficial"; case "Água" -> "Emissões para a água - sem subcompartimento especificado"; case "Solo agrícola" -> "Emissões para o solo agrícola"; case "Solo natural" -> "Emissões para o solo natural"; case "Solo" -> "Emissões para o solo"; default -> "Entradas e saídas da tecnosfera"; }; }
    private static String motorName(String v) { return switch (v) { case "AMONIA" -> "Amônia"; case "NITRATE_LEACHING" -> "Lixiviação de nitrato"; case "NO2" -> "Dióxido de nitrogênio"; case "N2O_AR" -> "Óxido nitroso"; case "CARBON_UPTAKE" -> "Captura de carbono"; case "CO2_FOSSIL" -> "CO2 de calcário e ureia"; case "LUC_BRLUC" -> "Mudança de uso da terra"; case "METAIS_PESADOS" -> "Metais pesados"; case "FOSFORO_AGUA" -> "Fósforo na água"; case "BIOMASSA_QUEIMADA" -> "Queima de biomassa"; case "PESTICIDAS_PESTLCI" -> "Pesticidas"; default -> v.replace('_', ' '); }; }
    private static String methodName(String v) { return switch (v) { case "AMONIA" -> "AGRAMMON / EMEP-EEA (adaptado)"; case "NITRATE_LEACHING" -> "SQCB / WFLDB (adaptado)"; case "NO2", "CARBON_UPTAKE" -> "WFLDB"; case "N2O_AR" -> "IPCC 2019 (adaptado)"; case "CO2_FOSSIL" -> "IPCC 2006"; case "LUC_BRLUC" -> "BRLUC"; case "FOSFORO_AGUA" -> "SALCA-P / WFLDB"; case "METAIS_PESADOS" -> "SALCA / WFLDB"; case "BIOMASSA_QUEIMADA" -> "IPCC"; case "PESTICIDAS_PESTLCI" -> "PestLCI"; default -> motorName(v); }; }
    private static String temporal(String v) { return switch (v) { case "ANUAL" -> "Anual"; case "CICLO" -> "Ciclo"; case "EVENTO" -> "Evento"; default -> v; }; }
    private static String scope(String v) { return switch (v) { case "FAZENDA" -> "Fazenda consolidada"; case "CULTURA" -> "Cultura"; case "TALHAO" -> "Talhão"; case "CICLO" -> "Ciclo produtivo"; default -> v; }; }
    private static String cycle(JsonNode s, String id) { for (var c : s.path("ciclos")) if (id.equals(c.path("id").asText())) return c.path("numero").asText(); return "-"; }
    private static String culture(JsonNode s, String code) {
        return ReferenciasProducao.nomeProduto(s.at("/revisao/contexto"), code);
    }
    private static String value(JsonNode n, String fallback) { return n.isMissingNode() || n.isNull() || n.asText().isBlank() ? fallback : n.asText(); }
    private static String localizacao(JsonNode fazenda) {
        var municipio = fazenda.path("municipio");
        return municipio.isObject() ? value(municipio.path("nome"), "Não informado") + " / " + value(municipio.path("uf"), "")
                : value(fazenda.at("/regiao/nome"), "Não informada");
    }
    private String numberText(String v) { try { var f = new DecimalFormat(duasCasas() ? "#,##0.00" : "#,##0.######", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR"))); f.setRoundingMode(RoundingMode.HALF_UP); return f.format(new BigDecimal(v)); } catch (NumberFormatException e) { return v; } }
    private String measure(JsonNode n) { return n.isMissingNode() || n.isNull() ? "-" : numberText(n.path("valor").asText()) + " " + n.path("unidade").asText(); }
    private String production(JsonNode d) {
        if (d.hasNonNull("safra")) return measure(d.at("/safra/produtividade"));
        if (!"DISTRIBUIDA".equals(d.at("/producaoTerritorial/modo").asText())) return measure(d.path("producao")); BigDecimal kg = BigDecimal.ZERO;
        for (var p : d.at("/producaoTerritorial/parcelas")) if ("INFORMADO".equals(p.path("declaracao").asText())) { var v = new BigDecimal(p.at("/quantidade/valor").asText()); kg = kg.add("t".equals(p.at("/quantidade/unidade").asText()) ? v.movePointRight(3) : v); }
        return numberText(kg.movePointLeft(3).toPlainString()) + " t";
    }
    private static String date(String v) { try { return LocalDate.parse(v).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); } catch (RuntimeException e) { return v; } }
    private static String period(String start, String end) { return date(start) + " a " + date(end); }
    private static String dateInstant(String v) { try { return OffsetDateTime.parse(v).withOffsetSameInstant(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); } catch (RuntimeException e) { return v; } }
    private static String instant(String v) { try { return OffsetDateTime.parse(v).withOffsetSameInstant(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm 'UTC'")); } catch (RuntimeException e) { return v; } }
    private static boolean demonstration(JsonNode s) { return s.path("demonstracao").asBoolean() || s.at("/preparacaoEntrega/dados/metadados/validade").asText().toLowerCase(Locale.ROOT).contains("uso exclusivo para demonstração"); }
    private static String visible(String v) { return v == null || v.matches("(?is).*(planilh|workbook|BR\\s*-\\s*(Calc|LCI)|Input Data|Metadata!|!\\s*\\$?[A-Z]{1,3}\\$?\\d+|\\.xlsx|fatores-regionais-br\\.csv|REGIONAL_FATOR|CATALOGO_).*") ? "" : v; }
}
