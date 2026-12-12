package com.agricycle.p03;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.verapdf.gf.foundry.VeraGreenfieldFoundryProvider;
import org.verapdf.pdfa.Foundries;
import org.verapdf.pdfa.flavours.PDFAFlavour;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;

import static org.assertj.core.api.Assertions.assertThat;

/** Verifica os próprios downloads do Chrome, sem gerar novas exportações nem depender do banco do ensaio. */
class EntregasNavegadorIT {
    private final ObjectMapper json = new ObjectMapper().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    @TestFactory
    List<DynamicTest> entregasDaFazenda() throws Exception {
        var pasta = Path.of("../Frontend/test-results/homologacao");
        var projeto = System.getProperty("icv.projeto", "todos");
        var projetos = "todos".equals(projeto) ? List.of("desktop", "tablet", "celular") : List.of(projeto);
        var testes = new ArrayList<DynamicTest>();
        VeraGreenfieldFoundryProvider.initialise();
        for (var largura : projetos) {
            List<Path> pastas;
            try (var arquivos = Files.list(pasta)) {
                pastas = arquivos.filter(p -> p.getFileName().toString().endsWith("-" + largura))
                        .filter(p -> Files.isRegularFile(p.resolve("previa.json"))).toList();
            }
            assertThat(pastas).as("Uma prévia do Playwright para %s", largura).hasSize(1);
            Path pastaProjeto = pastas.getFirst();
            JsonNode fazenda;
            try (var zip = new ZipFile(pastaProjeto.resolve("FAZENDA.zip").toFile())) {
                fazenda = json.readTree(zip.getInputStream(zip.getEntry("snapshot.json")));
            }
            for (var escopo : List.of("FAZENDA", "CULTURA", "TALHAO", "CICLO"))
                testes.add(DynamicTest.dynamicTest(largura + " / " + escopo, () -> conferir(pastaProjeto, escopo, fazenda)));
        }
        return testes;
    }

    private void conferir(Path pasta, String escopo, JsonNode fazenda) throws Exception {
        var pdf = Files.readAllBytes(pasta.resolve(escopo + ".pdf"));
        try (var parser = Foundries.defaultInstance().createParser(new ByteArrayInputStream(pdf), PDFAFlavour.PDFA_2_B)) {
            var resultado = Foundries.defaultInstance().createValidator(PDFAFlavour.PDFA_2_B, false).validate(parser);
            assertThat(resultado.isCompliant()).as("PDF/A-2b").isTrue();
        }
        try (var zip = new ZipFile(pasta.resolve(escopo + ".zip").toFile())) {
            var nomes = List.of("snapshot.json", "manifest.json", "fluxos.csv", "declaracoes.csv");
            assertThat(zip.stream().map(e -> e.getName()).toList())
                    .containsExactlyInAnyOrder("snapshot.json", "manifest.json", "fluxos.csv", "declaracoes.csv", "checksums.sha256");
            var somas = new String(zip.getInputStream(zip.getEntry("checksums.sha256")).readAllBytes(), StandardCharsets.UTF_8);
            assertThat(somas.lines()).hasSize(nomes.size());
            for (var nome : nomes) {
                var hash = MessageDigest.getInstance("SHA-256").digest(zip.getInputStream(zip.getEntry(nome)).readAllBytes());
                assertThat(somas.lines()).contains(HexFormat.of().formatHex(hash) + "  " + nome);
            }
            var bytes = zip.getInputStream(zip.getEntry("snapshot.json")).readAllBytes();
            var snapshot = json.readTree(bytes);
            var manifesto = json.readTree(zip.getInputStream(zip.getEntry("manifest.json")));
            assertThat(manifesto.required("snapshotSha256").asText())
                    .isEqualTo(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
            assertThat(manifesto.required("escopo").asText()).isEqualTo(escopo);
            assertThat(snapshot.required("escopo").asText()).isEqualTo(escopo);
            var ciclos = identificarCiclos(snapshot, escopo);
            var selecao = switch (escopo) {
                case "CULTURA" -> "soybeans";
                case "TALHAO" -> snapshot.requiredAt("/ciclos/0/documento/areasTalhoes/0/talhaoId").asText();
                case "CICLO" -> snapshot.requiredAt("/ciclos/0/id").asText();
                default -> "";
            };
            assertThat(snapshot.required("selecao").asText("")).isEqualTo(selecao);
            assertThat(manifesto.required("selecao").asText()).isEqualTo(selecao);
            if ("CULTURA".equals(escopo)) assertThat(snapshot.required("selecaoNome").asText()).isEqualTo("Soja");
            if ("FAZENDA".equals(escopo))
                IcvCalcInventario.conferir(ciclos, json.readTree(pasta.resolve("previa.json").toFile()), snapshot);
            else {
                assertThat(snapshot.required("revisao")).isEqualTo(fazenda.required("revisao"));
                for (var campo : List.of("ciclos", "contribuicoes", "motores", "fluxosReferencia")) {
                    var chave = "ciclos".equals(campo) ? "id" : "cicloId";
                    var esperados = fazenda.required(campo).valueStream()
                            .filter(dado -> ciclos.containsKey(dado.required(chave).asText())).toList();
                    assertThat(snapshot.required(campo).valueStream().toList()).as("Recorte de %s", campo)
                            .containsExactlyInAnyOrderElementsOf(esperados);
                }
                IcvCalcInventario.conferirRecorte(ciclos, snapshot);
            }
            ConferenciaEntregasIcv.conferir(snapshot, manifesto, zip.getInputStream(zip.getEntry("fluxos.csv")).readAllBytes(), pdf);
        }
    }

    private Map<String, IcvCalcInventario> identificarCiclos(JsonNode snapshot, String escopo) throws Exception {
        var perfis = IcvCalcInventario.cenarios("fazenda");
        var esperados = switch (escopo) {
            case "FAZENDA" -> Set.of("soja-verao", "milho-inverno", "soja-leste", "soja-oeste");
            case "CULTURA" -> Set.of("soja-verao", "soja-leste", "soja-oeste");
            case "TALHAO" -> Set.of("soja-verao", "milho-inverno");
            case "CICLO" -> Set.of("milho-inverno");
            default -> throw new IllegalArgumentException(escopo);
        };
        var ciclos = new LinkedHashMap<String, IcvCalcInventario>();
        for (var ciclo : snapshot.required("ciclos")) {
            var id = ciclo.requiredAt("/documento/areasTalhoes/0/talhaoId");
            var nome = snapshot.requiredAt("/revisao/contexto/talhoes").valueStream()
                    .filter(t -> t.required("id").equals(id)).findFirst().orElseThrow().required("nome").asText();
            var estacao = ciclo.requiredAt("/documento/safra/estacao").asText();
            var caso = perfis.stream().filter(p -> nome.equals(p.talhao()) && estacao.equals(p.estacao())).findFirst().orElseThrow();
            assertThat(ciclos.put(ciclo.required("id").asText(), caso)).isNull();
        }
        assertThat(ciclos.values()).extracting(IcvCalcInventario::id).containsExactlyInAnyOrderElementsOf(esperados);
        return ciclos;
    }
}
