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

/** Layout e vocabulário do relatório humano, sem alterar o snapshot ou os valores do ICV. */
final class ApresentacaoRelatorioPdf {
    private static final float X = 46, W = 503, BASE = 64;
    private static final Color FOREST = new Color(24, 61, 49), GREEN = new Color(36, 105, 76);
    private static final Color INK = new Color(38, 54, 46), MUTED = new Color(83, 105, 94);
    private static final Color SOFT = new Color(237, 245, 239), LINE = new Color(211, 225, 216);
    private final PDDocument pdf;
    private final PDType0Font regular, bold;
    private final PDImageXObject logo;
    private PDPageContentStream page;
    private float y;
    private String chapter = "Inventário do ciclo de vida";

    ApresentacaoRelatorioPdf(PDDocument pdf, PDType0Font regular, PDType0Font bold) throws IOException {
        this.pdf = pdf; this.regular = regular; this.bold = bold;
        try (var input = Objects.requireNonNull(getClass().getResourceAsStream("/exportacao/agricycle-logo.png"))) {
            logo = PDImageXObject.createFromByteArray(pdf, input.readAllBytes(), "AgriCycle");
        }
    }

    void render(JsonNode s) throws IOException {
        Set<String> modules = new HashSet<>(); s.path("modulos").forEach(m -> modules.add(m.asText()));
        cover(s, modules);
        if (modules.contains("INSUMOS")) inputs(s);
        if (modules.contains("RESULTADOS")) results(s);
        if (modules.contains("METODOLOGIA")) methodology(s);
        identification(s, modules.contains("RASTREABILIDADE"));
        if (modules.contains("METODOLOGIA")) bibliography(s);
        page.close(); page = null;
        int number = 0;
        for (var p : pdf.getPages()) try (var footer = new PDPageContentStream(pdf, p, PDPageContentStream.AppendMode.APPEND, true)) {
            footer.setStrokingColor(LINE); footer.setLineWidth(.5f); footer.moveTo(X, 46); footer.lineTo(X + W, 46); footer.stroke();
            brand(footer, X, 21, 62);
            text(footer, "Inventário do ciclo de vida", regular, 8, X + 76, 29, MUTED);
            String counter = (++number) + " / " + pdf.getNumberOfPages();
            text(footer, counter, bold, 8, X + W - width(counter, bold, 8), 29, GREEN);
        }
    }

    private void cover(JsonNode s, Set<String> modules) throws IOException {
        newPage(false);
        brand(page, X, 797, 128);
        title("Inventário do ciclo de vida", 24);
        paragraph("ICV  |  Revisão " + s.at("/revisao/numero").asText("1") + "  |  FINAL");
        inventoryBand("Visão geral da fazenda");
        var farm = s.at("/revisao/contexto/fazenda");
        table(List.of("Informação", "Descrição"), new float[]{170, 333}, List.of(
                List.of("Fazenda", value(farm.path("nome"), "Fazenda avaliada")),
                List.of("Período do inventário", period(s.at("/revisao/dataInicial").asText(), s.at("/revisao/dataFinal").asText())),
                List.of("Área total da fazenda", farm.hasNonNull("areaTotal") ? numberText(farm.path("areaTotal").asText()) + " ha" : "Não informada"),
                List.of("Área produtiva da fazenda", farm.hasNonNull("areaProdutiva") ? numberText(farm.path("areaProdutiva").asText()) + " ha" : "Não informada"),
                List.of("Recorte da avaliação", scope(s.path("escopo").asText()) + " - " + s.path("selecaoNome").asText()),
                List.of("Organização territorial", "COM_TALHOES".equals(s.at("/revisao/modoTerritorial").asText()) ? "Com Talhões" : "Sem Talhões")), Set.of());
        var ref = s.at("/preparacaoEntrega/dados/fluxoReferencia");
        if (!ref.isMissingNode()) {
            inventoryBand("Fluxo de referência");
            highlight(value(ref.path("nome"), ref.path("produto").asText()) + "  |  " + numberText(ref.path("quantidade").asText()) + " " + ref.path("unidadeSi").asText(), "Alocação: " + visible(ref.path("regraAlocacao").asText()));
        }
        if (modules.contains("PRODUCAO") || modules.contains("IDENTIFICACAO")) {
            inventoryBand(modules.contains("PRODUCAO") ? "Saídas para a tecnosfera - produção" : "Ciclos incluídos");
            List<List<String>> rows = new ArrayList<>();
            for (var c : s.path("ciclos")) {
                var d = c.path("documento"); String name = "Ciclo " + c.path("numero").asText() + " - " + value(d.path("nome"), "Produção agrícola") + "\n" + culture(s, d.path("culturaCodigo").asText());
                if (modules.contains("PRODUCAO")) rows.add(List.of(name, measure(d.path("area")), production(d), period(d.path("dataInicial").asText(), d.path("dataFinal").asText())));
                else rows.add(List.of(name, period(d.path("dataInicial").asText(), d.path("dataFinal").asText())));
            }
            if (modules.contains("PRODUCAO")) table(List.of("Ciclo / cultura", "Área", "Produção", "Período"), new float[]{170, 70, 87, 176}, rows, Set.of(1, 2));
            else table(List.of("Ciclo / cultura", "Período"), new float[]{270, 233}, rows, Set.of());
        }
    }

    private void results(JsonNode s) throws IOException {
        chapter("Inventário de fluxos", "Entradas e saídas ambientais por Ciclo, com quantidades totais e normalizadas por hectare e por kg de produto.");
        note("Por 1 ha: unidade do fluxo/ha. Por 1 kg: unidade do fluxo/kg de produto. A base temporal de cada linha é preservada nos três valores; a normalização não anualiza o Ciclo.");
        for (var cycle : s.path("ciclos")) {
            List<JsonNode> removals = new ArrayList<>(); Map<String, List<JsonNode>> emissions = new LinkedHashMap<>();
            for (var flow : s.path("contribuicoes")) {
                if (!cycle.path("id").asText().equals(flow.path("cicloId").asText())) continue;
                if ("REMOCAO_DO_AR".equals(flow.path("direcao").asText())) removals.add(flow);
                else emissions.computeIfAbsent(environment(flow), k -> new ArrayList<>()).add(flow);
            }
            if (removals.isEmpty() && emissions.isEmpty()) continue;
            ensure(120);
            section("Ciclo " + cycle.path("numero").asText() + " - " + cycle.at("/documento/nome").asText());
            note("Área avaliada: " + measure(cycle.at("/documento/area")) + ". Produção: " + production(cycle.path("documento")) + ". " + period(cycle.at("/documento/dataInicial").asText(), cycle.at("/documento/dataFinal").asText()) + ".");
            if (!removals.isEmpty()) { inventoryBand("Entradas do ambiente - remoções do ar"); flows(s, removals); }
            List<String> order = List.of("Ar", "Água subterrânea", "Água superficial", "Água", "Solo agrícola", "Solo natural", "Solo", "Tecnosfera");
            for (String environment : order) if (emissions.containsKey(environment)) {
                inventoryBand(emissionTitle(environment)); flows(s, emissions.remove(environment));
            }
            for (var group : emissions.entrySet()) { inventoryBand("Fluxos para " + group.getKey()); flows(s, group.getValue()); }
        }
        section("Critérios de apresentação dos resultados");
        note("Remoções do ar são entradas ambientais e aparecem separadas das emissões. Zero calculado permanece zero; a ausência de um fluxo não significa emissão nula. Substâncias e bases temporais diferentes não são somadas em um indicador único.");
        for (var m : s.path("motores")) if ("NITRATE_LEACHING".equals(m.path("motor").asText())) {
            var r = m.at("/snapshotAtual/resultado");
            if (r.has("nitratoLciKgNo3HaAno") && r.has("nitratoTotalTecnicoKgNo3HaAno")) {
                section("Lixiviação de nitrato");
                paragraph("Resultados de nitrato do Ciclo " + cycle(s, m.path("cicloId").asText()) + ", apresentados por finalidade: fluxo de inventário e total técnico. As quantidades não devem ser somadas.");
                table(List.of("Resultado", "Quantidade"), new float[]{340, 163}, List.of(
                        List.of("Fluxo de nitrato do inventário", number(r.path("nitratoLciKgNo3HaAno")) + " kg NO3/ha/ano"),
                        List.of("Total técnico de nitrato", number(r.path("nitratoTotalTecnicoKgNo3HaAno")) + " kg NO3/ha/ano")), Set.of(1));
            }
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
    private void flows(JsonNode snapshot, List<JsonNode> flows) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        for (var flow : flows) {
            var q = PacoteIcv.normalizar(flow);
            var row = new ArrayList<>(List.of(flowName(flow) + "\n" + temporal(flow.path("baseTemporal").asText()), flow.path("unidade").asText(), number(q.absoluto()), normalizedNumber(q.porHa()), normalizedNumber(q.porKgProduto())));
            rows.add(row);
        }
        var first = flows.get(0);
        String context = "Ciclo " + cycle(snapshot, first.path("cicloId").asText()) + " / "
                + ("REMOCAO_DO_AR".equals(first.path("direcao").asText()) ? "Remoções do ar" : environment(first));
        table(List.of("Fluxo / base temporal", "Un.", "Total", "Por 1 ha", "Por 1 kg"), new float[]{185, 37, 85, 98, 98}, rows, Set.of(2, 3, 4), context);
    }
    private void inputs(JsonNode s) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        for (var c : s.path("ciclos")) for (var stage : c.at("/documento/etapas")) for (var entry : stage.path("entradas")) {
            if (!"INFORMADO".equals(entry.path("declaracao").asText())) continue;
            String product = entry.path("produto").asText();
            rows.add(List.of(c.path("numero").asText(), visible(stage.path("nome").asText()), "Urea".equalsIgnoreCase(product) ? "Ureia" : visible(product), measure(entry.path("quantidade"))));
        }
        if (rows.isEmpty()) return;
        inventoryBand("Entradas da tecnosfera - insumos"); table(List.of("Ciclo", "Etapa", "Produto", "Quantidade declarada"), new float[]{48, 155, 165, 135}, rows, Set.of(3));
        note("As quantidades mantêm a unidade informada. A presença de um insumo não constitui, por si só, uma emissão ambiental.");
    }
    private void methodology(JsonNode s) throws IOException {
        chapter("Metodologia e cobertura", "Informações declaradas sobre a avaliação, o período representado e os critérios de organização dos dados.");
        var m = s.at("/preparacaoEntrega/dados/metadados");
        metadataGroup(m, "Dados e critérios da avaliação", List.of("coberturaTemporal", "coberturaGeografica", "coberturaTecnologica", "representatividade", "validade",
                "abordagemIcv", "fronteiraSistema", "cutoff", "agregacao", "multifuncionalidadeAlocacao", "tratamentoMudancaUsoTerra", "conexoesIntermediarias", "validacao", "bensCapital", "revisaoCritica",
                "identificacao", "idioma", "administracao", "primarioOuReferencia", "aplicacaoPretendida"));
    }
    private void bibliography(JsonNode s) throws IOException {
        Set<String> sources = new LinkedHashSet<>();
        for (var reference : s.at("/bibliografia/referencias")) source(reference.path("citacao").asText(), sources);
        for (String field : List.of("fonte", "referencias")) source(s.at("/preparacaoEntrega/dados/metadados").path(field).asText(), sources);
        if (sources.isEmpty()) return;
        chapter("Referências e fontes", "Referências bibliográficas dos métodos e das bases de dados da avaliação.");
        int index = 0;
        for (String source : sources) {
            var lines = wrap(source, regular, 9, W - 28);
            ensure(Math.min(650, lines.size() * 13 + 14));
            text(page, Integer.toString(++index) + ".", bold, 9, X, y, FOREST);
            for (String line : lines) { ensure(13); text(page, line, regular, 9, X + 28, y, INK); y -= 13; }
            y -= 14;
        }
    }
    private void metadataGroup(JsonNode data, String title, List<String> fields) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        for (String code : fields) {
            var field = ContratoPreparacaoEntrega.CAMPOS_ATIVOS.stream().filter(c -> c.grupo().equals("metadados") && c.codigo().equals(code)).findFirst();
            String value = visible(data.path(code).asText());
            if (field.isPresent() && !value.isBlank()) rows.add(List.of(field.get().rotulo(), value));
        }
        if (!rows.isEmpty()) {
            float[] widths = {170, 333};
            // Mantém grupos pequenos juntos, sem uma última linha isolada na página seguinte.
            float height = 80;
            for (var row : rows) height += rowHeight(row, widths);
            if (height <= 390) ensure(height);
            section(title); table(List.of("Informação", "Descrição"), widths, rows, Set.of());
        }
    }
    private void identification(JsonNode s, boolean detailed) throws IOException {
        chapter("Identificação da entrega", "Responsável, data de emissão e revisão do relatório.");
        table(List.of("Informação", "Registro"), new float[]{140, 363}, List.of(
                List.of("Responsável pela emissão", visible(s.path("autorNome").asText())), List.of("Emitido em", instant(s.path("geradoEmUtc").asText())),
                List.of("Revisão e formato", s.at("/revisao/numero").asText() + " - FINAL / PDF/A-2b")), Set.of());
        if (detailed) {
            List<List<String>> rows = new ArrayList<>();
            for (var m : s.path("motores")) if (m.has("snapshotAtual")) rows.add(List.of(motorName(m.path("motor").asText()) + " / Ciclo " + cycle(s, m.path("cicloId").asText()), visible(m.at("/snapshotAtual/versaoMotor").asText())));
            if (!rows.isEmpty()) { section("Versões dos cálculos"); table(List.of("Cálculo", "Versão registrada"), new float[]{200, 303}, rows, Set.of()); }
        }
        note("Os números usam vírgula decimal. Totais têm até seis casas na apresentação; quantidades por hectare e por kg mantêm as até doze casas da normalização do CSV. Totais positivos abaixo da precisão visual usam < 0,000001. Não há soma automática de substâncias em CO2 equivalente.");
    }

    private void inventoryBand(String label) throws IOException {
        ensure(85); y -= 6; rect(X, y - 23, W, 23, SOFT); text(page, label, bold, 10, X + 8, y - 15, FOREST); y -= 23;
    }
    private void chapter(String title, String description) throws IOException { chapter = title; newPage(true); title(title, 22); paragraph(description); y -= 7; }
    private void newPage(boolean header) throws IOException {
        if (page != null) page.close(); var p = new PDPage(PDRectangle.A4); pdf.addPage(p); page = new PDPageContentStream(pdf, p); y = 754;
        if (header) {
            brand(page, X, 800, 108);
            text(page, chapter, regular, 8, X + W - width(chapter, regular, 8), 814, MUTED);
            page.setStrokingColor(LINE); page.setLineWidth(.5f); page.moveTo(X, 790); page.lineTo(X + W, 790); page.stroke();
        }
    }
    private void brand(PDPageContentStream stream, float x, float y, float width) throws IOException {
        float height = width * logo.getHeight() / logo.getWidth();
        stream.drawImage(logo, x, y, width, height);
    }
    private void ensure(float height) throws IOException { if (y - height < BASE) newPage(true); }
    private void section(String title) throws IOException { ensure(59); y -= 10; title(title, 13); }
    private void subtitle(String title) throws IOException { ensure(40); y -= 5; title(title, 10); }
    private void title(String value, float size) throws IOException { for (String l : wrap(value, bold, size, W)) { ensure(size + 10); text(page, l, bold, size, X, y, FOREST); y -= size + 8; } }
    private void paragraph(String value) throws IOException { block(value, regular, 9, INK, 13); y -= 5; }
    private void note(String value) throws IOException { block(value, regular, 8, MUTED, 12); y -= 6; }
    private void block(String value, PDFont font, float size, Color color, float leading) throws IOException { for (String l : wrap(value, font, size, W)) { ensure(leading); text(page, l, font, size, X, y, color); y -= leading; } }
    private void field(String label, String value) throws IOException { if (value == null || value.isBlank()) return; ensure(33); text(page, label, bold, 8, X, y, MUTED); y -= 13; block(value, regular, 9, INK, 13); y -= 7; }
    private void highlight(String title, String description) throws IOException {
        var lines = wrap(title, bold, 11, W - 28); var sub = wrap(description, regular, 9, W - 28);
        float height = lines.size() * 15 + sub.size() * 13 + 24; ensure(height + 8); rect(X, y - height, W, height, SOFT); float yy = y - 17;
        for (String l : lines) { text(page, l, bold, 11, X + 14, yy, FOREST); yy -= 15; } for (String l : sub) { text(page, l, regular, 9, X + 14, yy - 3, INK); yy -= 13; } y -= height + 5;
    }
    private void table(List<String> headers, float[] widths, List<List<String>> rows, Set<Integer> right) throws IOException {
        table(headers, widths, rows, right, null);
    }
    private void table(List<String> headers, float[] widths, List<List<String>> rows, Set<Integer> right, String context) throws IOException {
        if (rows.isEmpty()) return; ensure(60); tableHeader(headers, widths, right); int number = 0;
        for (var values : rows) {
            List<List<String>> parts = new ArrayList<>(); int count = 1;
            for (int i = 0; i < values.size(); i++) { var lines = wrap(values.get(i), regular, 8, widths[i] - 16); parts.add(lines); count = Math.max(count, lines.size()); }
            float rowHeight = Math.max(22, count * 11 + 8);
            if (rowHeight < 600 && y - rowHeight < BASE) nextTablePage(headers, widths, right, context);
            int offset = 0;
            while (offset < count) {
                int available = (int) ((y - BASE - 8) / 11);
                if (available < 1) { nextTablePage(headers, widths, right, context); available = (int) ((y - BASE - 8) / 11); }
                int take = Math.min(count - offset, available); float height = Math.max(22, take * 11 + 8);
                if (y - height < BASE) { nextTablePage(headers, widths, right, context); continue; }
                if (number % 2 == 0) rect(X, y - height, W, height, new Color(246, 249, 246)); float x = X;
                for (int i = 0; i < parts.size(); i++) {
                    var cell = parts.get(i);
                    for (int j = 0; j < take && offset + j < cell.size(); j++) { String value = cell.get(offset + j); float xx = right.contains(i) ? x + widths[i] - 8 - width(value, regular, 8) : x + 8; text(page, value, regular, 8, xx, y - 16 - j * 11, INK); }
                    x += widths[i];
                }
                y -= height; page.setStrokingColor(LINE); page.setLineWidth(.4f); page.moveTo(X, y); page.lineTo(X + W, y); page.stroke(); offset += take;
                if (offset < count) nextTablePage(headers, widths, right, context);
            }
            number++;
        }
        y -= 12;
    }
    private void nextTablePage(List<String> headers, float[] widths, Set<Integer> right, String context) throws IOException {
        newPage(true);
        if (context != null) inventoryBand(context + " (continuação)");
        tableHeader(headers, widths, right);
    }
    private float rowHeight(List<String> row, float[] widths) throws IOException {
        int lines = 1;
        for (int i = 0; i < row.size(); i++) lines = Math.max(lines, wrap(row.get(i), regular, 8, widths[i] - 16).size());
        return Math.max(22, lines * 11 + 8);
    }
    private void tableHeader(List<String> headers, float[] widths, Set<Integer> right) throws IOException { rect(X, y - 25, W, 25, GREEN); float x = X; for (int i = 0; i < headers.size(); i++) { float xx = right.contains(i) ? x + widths[i] - 8 - width(headers.get(i), bold, 8) : x + 8; text(page, headers.get(i), bold, 8, xx, y - 16, Color.WHITE); x += widths[i]; } y -= 25; }
    private void rect(float x, float y, float w, float h, Color color) throws IOException { page.setNonStrokingColor(color); page.addRect(x, y, w, h); page.fill(); }
    private static void text(PDPageContentStream stream, String value, PDFont font, float size, float x, float y, Color color) throws IOException { stream.beginText(); stream.setNonStrokingColor(color); stream.setFont(font, size); stream.newLineAtOffset(x, y); stream.showText(value); stream.endText(); }
    private float width(String value, PDFont font, float size) throws IOException { return font.getStringWidth(value) / 1000 * size; }
    private List<String> wrap(String value, PDFont font, float size, float limit) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String paragraph : value.split("\\R", -1)) {
            String current = "";
            for (String word : safe(paragraph).strip().split("\\s+")) {
                if (word.isEmpty()) continue; String candidate = current.isEmpty() ? word : current + " " + word;
                if (width(candidate, font, size) <= limit) { current = candidate; continue; }
                if (!current.isEmpty()) { lines.add(current); current = ""; }
                for (int cp : word.codePoints().toArray()) { String letter = new String(Character.toChars(cp)); if (!current.isEmpty() && width(current + letter, font, size) > limit) { lines.add(current); current = ""; } current += letter; }
            }
            lines.add(current);
        }
        return lines;
    }
    private String safe(String value) throws IOException { var out = new StringBuilder(); for (int cp : value.codePoints().toArray()) { if (Character.isISOControl(cp)) out.append(' '); else if (regular.hasGlyph(cp)) out.appendCodePoint(cp); else out.append("[U+").append(Integer.toHexString(cp).toUpperCase(Locale.ROOT)).append(']'); } return out.toString(); }

    private static String flowName(JsonNode c) {
        String name = c.path("substancia").asText();
        if ("CO2".equals(name)) return switch (c.path("motor").asText()) { case "CARBON_UPTAKE" -> "Carbono capturado (CO2)"; case "CO2_FOSSIL" -> "CO2 - calcário e ureia"; case "LUC_BRLUC" -> "CO2 - uso da terra"; case "BIOMASSA_QUEIMADA" -> "CO2 - queima de biomassa"; default -> "Dióxido de carbono (CO2)"; };
        return switch (name) { case "NH3" -> "Amônia (NH3)"; case "NO2" -> "Dióxido de nitrogênio (NO2)"; case "N2O" -> "Óxido nitroso (N2O)"; case "NO3" -> "Nitrato (NO3)"; case "NOx" -> "Óxidos de nitrogênio (NOx)"; case "CH4" -> "Metano (CH4)"; case "CO" -> "Monóxido de carbono (CO)"; case "P" -> "Fósforo (P)"; case "As" -> "Arsênio (As)"; case "Cd" -> "Cádmio (Cd)"; case "Cr" -> "Cromo (Cr)"; case "Cu" -> "Cobre (Cu)"; case "Hg" -> "Mercúrio (Hg)"; case "Pb" -> "Chumbo (Pb)"; default -> visible(name); };
    }
    private static String environment(JsonNode c) { return switch (c.path("compartimento").asText()) { case "AR" -> "Ar"; case "SOLO" -> "AGRICOLA".equals(c.path("subcompartimento").asText()) ? "Solo agrícola" : "NATURAL".equals(c.path("subcompartimento").asText()) ? "Solo natural" : "Solo"; case "AGUA" -> "SUPERFICIAL".equals(c.path("subcompartimento").asText()) ? "Água superficial" : "SUBTERRANEA".equals(c.path("subcompartimento").asText()) ? "Água subterrânea" : "Água"; case "TECNOSFERA" -> "Tecnosfera"; default -> c.path("compartimento").asText(); }; }
    private static String temporal(String v) { return switch (v) { case "ANUAL" -> "Anual"; case "CICLO" -> "Ciclo"; case "EVENTO" -> "Evento"; default -> v; }; }
    private static String emissionTitle(String environment) { return switch (environment) { case "Ar" -> "Emissões para o ar"; case "Água subterrânea" -> "Emissões para a água subterrânea"; case "Água superficial" -> "Emissões para a água superficial"; case "Água" -> "Emissões para a água - sem subcompartimento especificado"; case "Solo agrícola" -> "Emissões para o solo agrícola"; case "Solo natural" -> "Emissões para o solo natural"; case "Solo" -> "Emissões para o solo"; default -> "Entradas e saídas da tecnosfera"; }; }
    private static String scope(String v) { return switch (v) { case "FAZENDA" -> "Fazenda consolidada"; case "CULTURA" -> "Cultura"; case "TALHAO" -> "Talhão"; case "CICLO" -> "Ciclo produtivo"; default -> v; }; }
    private static String motorName(String v) { return switch (v) { case "AMONIA" -> "Amônia"; case "NITRATE_LEACHING" -> "Lixiviação de nitrato"; case "NO2" -> "Dióxido de nitrogênio"; case "N2O_AR" -> "Óxido nitroso"; case "CARBON_UPTAKE" -> "Captura de carbono"; case "CO2_FOSSIL" -> "CO2 de calcário e ureia"; case "LUC_BRLUC" -> "Mudança de uso da terra"; case "METAIS_PESADOS" -> "Metais pesados"; case "FOSFORO_AGUA" -> "Fósforo na água"; case "BIOMASSA_QUEIMADA" -> "Queima de biomassa"; case "PESTICIDAS_PESTLCI" -> "Pesticidas"; default -> v.replace('_', ' '); }; }
    private static String cycle(JsonNode s, String id) { for (var c : s.path("ciclos")) if (id.equals(c.path("id").asText())) return c.path("numero").asText(); return "-"; }
    private static String culture(JsonNode s, String code) { for (var c : s.at("/revisao/contexto/catalogos/culturas/dados")) if (code.equals(c.path("codigo").asText())) { String name = c.path("nome").asText(); return "Maize".equalsIgnoreCase(name) ? "Milho" : "Soybean".equalsIgnoreCase(name) ? "Soja" : name; } return code; }
    private static String value(JsonNode n, String fallback) { return n.isMissingNode() || n.isNull() || n.asText().isBlank() ? fallback : n.asText(); }
    private static String number(JsonNode n) { return n.isNumber() ? number(n.decimalValue()) : numberText(n.asText()); }
    private static String numberText(String v) { try { return number(new BigDecimal(v)); } catch (NumberFormatException e) { return v; } }
    private static String number(BigDecimal v) { var rounded = v.setScale(6, RoundingMode.HALF_UP); if (v.signum() > 0 && rounded.signum() == 0) return "< 0,000001"; var f = new DecimalFormat("#,##0.######", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR"))); f.setRoundingMode(RoundingMode.HALF_UP); return f.format(rounded); }
    private static String normalizedNumber(BigDecimal v) { return new DecimalFormat("#,##0.############", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR"))).format(v); }
    private static String measure(JsonNode n) { return n.isMissingNode() || n.isNull() ? "-" : numberText(n.path("valor").asText()) + " " + n.path("unidade").asText(); }
    private static String production(JsonNode d) { if (!"DISTRIBUIDA".equals(d.at("/producaoTerritorial/modo").asText())) return measure(d.path("producao")); BigDecimal kg = BigDecimal.ZERO; for (var p : d.at("/producaoTerritorial/parcelas")) if ("INFORMADO".equals(p.path("declaracao").asText())) { var v = new BigDecimal(p.at("/quantidade/valor").asText()); kg = kg.add("t".equals(p.at("/quantidade/unidade").asText()) ? v.movePointRight(3) : v); } return number(kg.movePointLeft(3)) + " t"; }
    private static String date(String v) { try { return LocalDate.parse(v).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")); } catch (RuntimeException e) { return v; } }
    private static String period(String start, String end) { return date(start) + " a " + date(end); }
    private static String instant(String v) { try { return OffsetDateTime.parse(v).format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm 'UTC'")); } catch (RuntimeException e) { return v; } }
    private static String visible(String v) { return v == null || v.matches("(?is).*(planilh|workbook|BR\\s*-\\s*(Calc|LCI)|Input Data|Metadata!|!\\s*\\$?[A-Z]{1,3}\\$?\\d+|\\.xlsx|fatores-regionais-br\\.csv|REGIONAL_FATOR|CATALOGO_).*") ? "" : v; }
    private static void source(String s, Set<String> sources) { s = visible(s).strip(); if (!s.isEmpty() && !s.matches("[A-Z0-9_:. -]+")) sources.add(s); }
}
