package com.agricycle.p03;

import com.fasterxml.jackson.databind.JsonNode;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.h2.tools.Csv;

import java.io.StringReader;
import java.math.BigDecimal;
import java.math.MathContext;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.*;
import java.util.regex.Pattern;

import static java.math.RoundingMode.HALF_UP;
import static org.assertj.core.api.Assertions.assertThat;

/** Conferência independente das entregas para safras com um talhão por Ciclo e produtividade em kg/ha. */
final class ConferenciaEntregasIcv {
    private ConferenciaEntregasIcv() {}

    // CO2_AR existe tanto para CO₂ fóssil quanto para mudança de uso da terra.
    private record Chave(String ciclo, String tipo, String codigo, String motor) {}

    static void conferir(JsonNode snapshot, JsonNode manifesto, byte[] csv, byte[] pdf) throws Exception {
        for (var campo : List.of("exportacaoId", "revisao", "fluxosReferencia", "consolidado"))
            assertThat(manifesto.required(campo)).as(campo).isEqualTo(snapshot.required(campo));
        var ciclos = snapshot.required("ciclos");
        assertThat(manifesto.required("ciclosIncluidos")).isEqualTo(ciclos);
        assertThat(manifesto.required("fluxosReferencia")).hasSize(ciclos.size());
        var singular = manifesto.required("fluxoReferencia");
        if (ciclos.size() == 1) assertThat(singular).isEqualTo(manifesto.at("/fluxosReferencia/0"));
        else assertThat(singular).isEmpty();

        var linhas = lerFluxos(csv, manifesto);
        String textoPdf;
        try (var documento = Loader.loadPDF(pdf)) {
            textoPdf = new PDFTextStripper().getText(documento);
        }
        String textoCorrido = textoPdf.replaceAll("\\s+", " ");
        if ("CULTURA".equals(snapshot.path("escopo").asText()))
            assertThat(textoCorrido).contains("Cultura | " + snapshot.required("selecaoNome").asText());
        var blocos = textoCorrido.split("(?=Ciclo \\d+ [|] )");
        var esperadas = new ArrayList<String>();
        for (var ciclo : ciclos) {
            String id = ciclo.required("id").asText();
            String numero = ciclo.required("numero").asText();
            var doc = ciclo.required("documento");
            String cultura = doc.required("culturaCodigo").asText();
            String talhao = doc.requiredAt("/areasTalhoes/0/talhaoId").asText();
            String nomeTalhao = unico(snapshot.at("/revisao/contexto/talhoes"), "id", talhao).required("nome").asText();
            assertThat(doc.required("areasTalhoes")).hasSize(1);
            var area = decimal(doc, "/areasTalhoes/0/area/valor");
            assertThat(doc.at("/safra/produtividade/unidade").asText()).isEqualTo("kg/ha");
            var kg = area.multiply(decimal(doc, "/safra/produtividade/valor"));
            var ref = unico(manifesto.required("fluxosReferencia"), "cicloId", id);
            String produto = ref.required("produto").asText();
            assertThat(ref.required("codigo").asText()).isEqualTo(cultura);
            assertThat(ref.required("unidadeSi").asText()).isEqualTo("kg");
            assertThat(decimal(ref, "/quantidade")).isEqualByComparingTo(kg);
            for (var item : linhas.entrySet()) if (item.getKey().ciclo().equals(id)) {
                var linha = item.getValue();
                assertThat(linha).as("%s", item.getKey()).containsEntry("talhao_id", talhao)
                        .containsEntry("cultura_id", cultura).containsEntry("produto_referencia", produto)
                        .containsEntry("data_inicio", doc.required("dataInicial").asText())
                        .containsEntry("data_fim", doc.required("dataFinal").asText())
                        .containsEntry("fluxo_referencia_codigo", cultura).containsEntry("fluxo_referencia_unidade_si", "kg");
                assertThat(new BigDecimal(linha.get("fluxo_referencia_quantidade"))).isEqualByComparingTo(kg);
            }

            var saida = retirar(linhas, new Chave(id, "FLUXO_REFERENCIA", cultura, ""));
            assertThat(saida).containsEntry("unidade_origem", "kg").containsEntry("direcao", "SAIDA_TECNOSFERA");
            assertThat(new BigDecimal(saida.get("quantidade_origem"))).isEqualByComparingTo(kg);
            esperadas.add("Ciclo " + numero + " " + produto + " " + medida(kg) + " kg");

            for (var etapa : doc.required("etapas")) for (var recorte : etapa.required("recortes")) {
                assertThat(recorte.required("talhaoId").asText()).isEqualTo(talhao);
                for (var entrada : recorte.required("entradas")) {
                    String nome = entrada.required("produto").asText();
                    var dose = decimal(entrada, "/quantidade/valor");
                    var insumo = retirar(linhas, new Chave(id, "ENTRADA_TECNOSFERA", entrada.required("id").asText(), ""));
                    assertThat(insumo).containsEntry("fluxo_nome", nome).containsEntry("direcao", "ENTRADA")
                            .containsEntry("unidade_origem", entrada.requiredAt("/quantidade/unidade").asText())
                            .containsEntry("quantidade_por_ha", "").containsEntry("quantidade_por_kg_produto", "");
                    assertThat(new BigDecimal(insumo.get("quantidade_origem"))).isEqualByComparingTo(dose);
                    esperadas.add(String.join(" ", numero, nomeTalhao, etapa.required("nome").asText(),
                            "Urea".equalsIgnoreCase(nome) ? "Ureia" : nome, medida(dose), "kg/ha"));
                }
            }
            for (var fluxo : snapshot.required("contribuicoes")) if (id.equals(fluxo.required("cicloId").asText())) {
                var chave = new Chave(id, "EMISSAO_ELEMENTAR", fluxo.required("codigoFluxo").asText(), fluxo.required("motor").asText());
                var linha = retirar(linhas, chave);
                String base = fluxo.required("baseTemporal").asText();
                String unidade = fluxo.required("unidade").asText();
                assertThat(linha).as("%s", chave).containsEntry("tipo_motor", fluxo.required("motor").asText())
                        .containsEntry("resultado_id", fluxo.required("snapshotId").asText())
                        .containsEntry("fluxo_nome", fluxo.required("substancia").asText())
                        .containsEntry("direcao", fluxo.required("direcao").asText())
                        .containsEntry("compartimento", fluxo.required("compartimento").asText())
                        .containsEntry("subcompartimento", fluxo.path("subcompartimento").asText(""))
                        .containsEntry("base_origem", base).containsEntry("unidade_origem", unidade)
                        .containsEntry("unidade_por_ha", unidade + "/ha")
                        .containsEntry("unidade_por_kg_produto", unidade + "/kg produto");
                var massa = decimal(fluxo, "/quantidadeAbsoluta");
                var porHa = massa.divide(area, 12, HALF_UP);
                var porKg = massa.divide(kg, 12, HALF_UP);
                if ("CO2_BIOMASSA_AR".equals(chave.codigo())) assertThat(massa).isZero();
                else assertThat(massa).as("Fluxo positivo do ensaio %s", chave).isPositive();
                assertThat(decimal(fluxo, "/areaAtividadeHa")).isEqualByComparingTo(area);
                assertThat(decimal(fluxo, "/producaoRealTon").movePointRight(3)).isEqualByComparingTo(kg);
                assertThat(new BigDecimal(linha.get("quantidade_origem"))).as("%s", chave).isEqualByComparingTo(massa);
                assertThat(linha).as("%s", chave).containsEntry("quantidade_por_ha", porHa.toPlainString())
                        .containsEntry("quantidade_por_kg_produto", porKg.toPlainString());
                if ("AMONIA".equals(chave.motor())) {
                    var textoCiclo = Arrays.stream(blocos).filter(b -> b.startsWith("Ciclo " + numero + " | ")).toList();
                    assertThat(String.join(" ", textoCiclo)).as("Destaque de NH3 do Ciclo %s", numero).containsOnlyOnce(
                            "Amônia (NH3) BASE CICLO " + valor(porHa, massa) + " kg/ha " + valor(porKg, massa) + " kg/kg de produto");
                }
                esperadas.add(String.join(" ", numero, grupo(fluxo), rotulo(fluxo),
                        base.charAt(0) + base.substring(1).toLowerCase(Locale.ROOT), unidade,
                        valor(massa, massa), valor(porHa, massa), valor(porKg, massa)));
            }
        }
        assertThat(linhas.keySet()).as("Linhas excedentes no CSV").isEmpty();
        assertThat(linhasPdf(textoPdf)).as("Produção, insumos e fluxos por Ciclo e compartimento")
                .containsExactlyInAnyOrderElementsOf(esperadas);
    }

    private static BigDecimal decimal(JsonNode no, String caminho) {
        return new BigDecimal(no.requiredAt(caminho).asText());
    }

    private static JsonNode unico(JsonNode itens, String campo, String valor) {
        var encontrados = new ArrayList<JsonNode>();
        for (var item : itens) if (valor.equals(item.required(campo).asText())) encontrados.add(item);
        assertThat(encontrados).as("%s = %s", campo, valor).hasSize(1);
        return encontrados.getFirst();
    }

    private static Map<String, String> retirar(Map<Chave, Map<String, String>> linhas, Chave chave) {
        assertThat(linhas.keySet()).as("fluxos.csv").contains(chave);
        return linhas.remove(chave);
    }

    private static Map<Chave, Map<String, String>> lerFluxos(byte[] csv, JsonNode manifesto) throws Exception {
        var arquivo = unico(manifesto.required("arquivos"), "nome", "fluxos.csv");
        assertThat(arquivo.required("sha256").asText()).isEqualTo(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(csv)));
        assertThat(arquivo.required("bytes").asInt()).isEqualTo(csv.length);
        var tabela = unico(manifesto.required("tabelas"), "nome", "fluxos.csv");
        var leitor = new Csv(); // Leitor de texto do H2, sem conexão com o banco dos testes.
        leitor.setCaseSensitiveColumnNames(true);
        var linhas = new LinkedHashMap<Chave, Map<String, String>>();
        try (var dados = leitor.read(new StringReader(new String(csv, StandardCharsets.UTF_8)), null)) {
            var cabecalho = dados.getMetaData();
            var colunas = tabela.required("colunas");
            assertThat(colunas).hasSize(cabecalho.getColumnCount());
            for (int i = 0; i < colunas.size(); i++)
                assertThat(cabecalho.getColumnName(i + 1)).isEqualTo(colunas.get(i).asText());
            while (dados.next()) {
                Map<String, String> linha = new HashMap<>();
                for (int i = 0; i < colunas.size(); i++) linha.put(colunas.get(i).asText(), dados.getString(i + 1));
                assertThat(linha).containsEntry("exportacao_id", manifesto.required("exportacaoId").asText())
                        .containsEntry("snapshot_sha256", manifesto.required("snapshotSha256").asText())
                        .containsEntry("inventario_id", manifesto.requiredAt("/revisao/inventarioId").asText());
                var chave = new Chave(linha.get("ciclo_id"), linha.get("fluxo_tipo"), linha.get("fluxo_codigo"), linha.get("tipo_motor"));
                assertThat(linhas.putIfAbsent(chave, linha)).as("Fluxo repetido %s", chave).isNull();
            }
        }
        assertThat(linhas).hasSize(tabela.required("linhas").asInt());
        return linhas;
    }

    private static List<String> linhasPdf(String textoPdf) {
        var linhas = new ArrayList<String>();
        var faixa = Pattern.compile("Ciclo (\\d+) \\| .+");
        String ciclo = "", grupo = "";
        for (String texto : textoPdf.lines().toList()) {
            var linha = texto.strip().replaceAll("\\s+", " ");
            var titulo = faixa.matcher(linha);
            if (titulo.matches()) ciclo = titulo.group(1);
            else if (linha.startsWith("Emissões para ") || linha.startsWith("Remoções do ar"))
                grupo = linha.replace(" (continuação)", "");
            else if (linha.matches(".+ (Anual|Ciclo|Evento) kg .+")) {
                if (!linha.startsWith("CO2 de queima de biomassa "))
                    assertThat(linha).as("O PDF não pode mostrar zero para massa positiva no Ciclo %s", ciclo)
                            .doesNotContainPattern(" 0,00(?: |$)");
                linhas.add(ciclo + " " + grupo + " " + linha);
            } else if (linha.matches("Ciclo \\d+ .+ kg|\\d+ .+ kg/ha")) linhas.add(linha);
        }
        return linhas;
    }

    private static String medida(BigDecimal n) {
        var formato = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR")));
        formato.setRoundingMode(HALF_UP);
        return formato.format(n);
    }

    private static String valor(BigDecimal n, BigDecimal absoluto) {
        if (n.signum() == 0) return absoluto.signum() > 0 ? "< 1,00 x 10^-12" : "0,00";
        var arredondado = n.round(new MathContext(3, HALF_UP));
        if (arredondado.compareTo(new BigDecimal("0.01")) >= 0 && arredondado.compareTo(new BigDecimal("1000000")) < 0)
            return medida(n);
        var formato = new DecimalFormat("0.00E0", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR")));
        return formato.format(arredondado).replace("E", " x 10^");
    }

    private static String grupo(JsonNode fluxo) {
        if ("REMOCAO_DO_AR".equals(fluxo.path("direcao").asText())) return "Remoções do ar - entrada do ambiente";
        return switch (fluxo.required("compartimento").asText()) {
            case "AR" -> "Emissões para o ar";
            case "AGUA" -> "SUPERFICIAL".equals(fluxo.path("subcompartimento").asText())
                    ? "Emissões para a água superficial" : "Emissões para a água - sem subcompartimento especificado";
            case "SOLO" -> "NATURAL".equals(fluxo.path("subcompartimento").asText())
                    ? "Emissões para o solo natural" : "Emissões para o solo agrícola";
            default -> throw new AssertionError(fluxo.path("compartimento"));
        };
    }

    private static String rotulo(JsonNode fluxo) {
        return switch (fluxo.required("motor").asText()) {
            case "CARBON_UPTAKE" -> "CO2 removido do ar";
            case "CO2_FOSSIL" -> "CO2 de calcário e ureia";
            case "LUC_BRLUC" -> "CO2 de mudança de uso da terra";
            case "AMONIA" -> "Amônia (NH3)";
            case "NO2" -> "Dióxido de nitrogênio (NO2)";
            case "N2O_AR" -> "Óxido nitroso (N2O)";
            case "NITRATE_LEACHING" -> "Nitrato (NO3)";
            case "FOSFORO_AGUA" -> "Fósforo (P)";
            case "PESTICIDAS_PESTLCI" -> fluxo.required("substancia").asText();
            case "BIOMASSA_QUEIMADA" -> switch (fluxo.required("substancia").asText()) {
                case "CO2" -> "CO2 de queima de biomassa";
                case "CO" -> "Monóxido de carbono (CO)";
                case "CH4" -> "Metano (CH4)";
                case "N2O" -> "Óxido nitroso (N2O)";
                case "NOx" -> "Óxidos de nitrogênio (NOx)";
                default -> throw new AssertionError(fluxo.path("substancia"));
            };
            case "METAIS_PESADOS" -> switch (fluxo.required("substancia").asText()) {
                case "As" -> "Arsênio (As)";
                case "Cd" -> "Cádmio (Cd)";
                case "Cr" -> "Cromo (Cr)";
                case "Cu" -> "Cobre (Cu)";
                case "Hg" -> "Mercúrio (Hg)";
                case "Pb" -> "Chumbo (Pb)";
                default -> throw new AssertionError(fluxo.path("substancia"));
            };
            default -> throw new AssertionError(fluxo.path("motor"));
        };
    }
}
