package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.io.*;
import java.math.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;
import org.springframework.http.HttpStatus;

/** Serialização do contrato canônico: nunca executa motores nem soma espécies diferentes. */
final class PacoteIcv {
    static final List<String> COLUNAS = List.of(("schema_version exportacao_id snapshot_sha256 estado inventario_id inventario_revisao ciclo_id ciclo_revisao fazenda_id talhao_id cultura_id data_inicio data_fim tipo_motor versao_motor resultado_id fluxo_tipo fluxo_codigo fluxo_nome substancia regiao compartimento subcompartimento direcao quantidade_origem unidade_origem base_origem quantidade_por_ha unidade_por_ha quantidade_por_kg_produto unidade_por_kg_produto fluxo_referencia_codigo fluxo_referencia_quantidade fluxo_referencia_unidade_si produto_referencia regra_alocacao regra_normalizacao tipo_dado origem_dado status_valor motivo_dado_ausente incerteza_tipo incerteza_parametros pedigree_confiabilidade pedigree_completude pedigree_diferenca_temporal pedigree_diferenca_geografica pedigree_diferenca_tecnologica comentario_qualidade origem_agua destino_agua mapeamento_origem mapeamento_status entrada_sha256 resultado_sha256 alertas").split(" "));
    static final List<String> DECLARACOES = List.of(("schema_version exportacao_id snapshot_sha256 inventario_id ciclo_id tipo_declaracao residuo_catalogo_id residuo_catalogo_versao natureza_residuo descricao_outro descricao quantidade unidade destino_ou_tratamento observacoes status_calculo motivo_sem_calculo status_projecao motivo_sem_projecao mapeamento_origem entrada_sha256").split(" "));
    private final ObjectMapper json;
    PacoteIcv(ObjectMapper json) { this.json = json.copy().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS); }
    record Pacote(byte[] snapshot, byte[] zip) { }

    Pacote gerar(ObjectNode snapshot) {
        try {
            ContratoExportacao.validar(snapshot, "snapshot", json);
            byte[] bytes = escrever(snapshot); String hash = sha256(bytes);
            var linhas = linhas(snapshot, hash);
            Map<String, byte[]> arquivos = new LinkedHashMap<>();
            arquivos.put("snapshot.json", bytes);
            arquivos.put("fluxos.csv", csv(COLUNAS, linhas));
            List<Map<String, String>> declaracoes = new ArrayList<>();
            for (var d : snapshot.path("declaracoes")) {
                Map<String, String> linha = new LinkedHashMap<>();
                linha.put("schema_version", "1"); linha.put("exportacao_id", texto(snapshot, "exportacaoId")); linha.put("snapshot_sha256", hash);
                linha.put("inventario_id", snapshot.at("/revisao/inventarioId").asText());
                for (String[] par : List.of(new String[]{"ciclo_id", "cicloId"}, new String[]{"descricao", "descricao"}, new String[]{"status_projecao", "statusProjecao"},
                        new String[]{"motivo_sem_projecao", "motivoSemProjecao"}, new String[]{"quantidade", "quantidade"}, new String[]{"unidade", "unidade"})) linha.put(par[0], texto(d, par[1]));
                if (d.path("declaracao").isObject()) {
                    var declarada = d.path("declaracao");
                    linha.put("tipo_declaracao", "RESIDUO_SOLIDO"); linha.put("natureza_residuo", texto(declarada, "natureza"));
                    linha.put("descricao", texto(declarada, "tipoResiduo")); linha.put("quantidade", declarada.at("/quantidade/valor").asText());
                    linha.put("unidade", declarada.at("/quantidade/unidade").asText()); linha.put("destino_ou_tratamento", texto(declarada, "destino"));
                    linha.put("observacoes", texto(declarada, "observacao")); linha.put("residuo_catalogo_versao", texto(declarada, "versaoReferencia"));
                    linha.put("status_calculo", "DECLARADO_SEM_CALCULO"); linha.put("motivo_sem_calculo", "Declaração preservada no Resultado oficial; não representa uma execução de motor.");
                    linha.put("status_projecao", texto(d, "situacao")); linha.put("entrada_sha256", sha256(escrever(declarada)));
                }
                declaracoes.add(linha);
            }
            arquivos.put("declaracoes.csv", csv(DECLARACOES, declaracoes));
            var manifesto = json.createObjectNode().put("schema", "agricycle.icv.manifest/v1").put("formato", "Agricycle ICV v1")
                    .put("exportacaoId", texto(snapshot, "exportacaoId")).put("estado", "FINAL").put("snapshotSha256", hash)
                    .put("geradoEmUtc", texto(snapshot, "geradoEmUtc")).put("autorId", texto(snapshot, "autorId")).put("autorNome", texto(snapshot, "autorNome"))
                    .put("escopo", texto(snapshot, "escopo")).put("selecao", texto(snapshot, "selecao")).put("perfil", texto(snapshot, "perfil"))
                    .put("versaoAplicacao", "agricycle-export-v1").put("normalizacao", "massa absoluta / área ha; massa absoluta / produção kg; escala 12 HALF_UP");
            manifesto.set("modulos", snapshot.path("modulos")); manifesto.set("revisao", snapshot.path("revisao"));
            manifesto.set("metadataDataset", snapshot.at("/preparacaoEntrega/dados/metadados")); manifesto.set("fluxoReferencia", snapshot.at("/preparacaoEntrega/dados/fluxoReferencia"));
            manifesto.set("ciclosIncluidos", snapshot.path("ciclos")); manifesto.set("consolidado", snapshot.path("consolidado"));
            var motores = manifesto.putArray("motores");
            for (var m : snapshot.path("motores")) {
                var motor = motores.addObject().put("cicloId", texto(m, "cicloId")).put("tipo", texto(m, "motor")).put("status", texto(m, "situacao"))
                        .put("versao", m.at("/snapshotAtual/versaoMotor").asText());
                for (String campo : List.of("resultado", "adaptacao", "dependencias", "composicoesLegadas"))
                    if (m.path("snapshotAtual").has(campo)) motor.set(campo, m.path("snapshotAtual").path(campo));
            }
            var tabelas = manifesto.putArray("tabelas");
            tabela(tabelas, "fluxos.csv", COLUNAS, linhas.size()); tabela(tabelas, "declaracoes.csv", DECLARACOES, declaracoes.size());
            var descritores = manifesto.putArray("arquivos");
            arquivos.forEach((nome, conteudo) -> descritores.addObject().put("nome", nome).put("sha256", sha256(conteudo)).put("bytes", conteudo.length)
                    .put("mediaType", nome.endsWith("csv") ? "text/csv; charset=UTF-8" : "application/json"));
            ContratoExportacao.validar(manifesto, "manifest", json);
            arquivos.put("manifest.json", escrever(manifesto));
            StringBuilder checksums = new StringBuilder();
            arquivos.forEach((nome, conteudo) -> checksums.append(sha256(conteudo)).append("  ").append(nome).append('\n'));
            arquivos.put("checksums.sha256", checksums.toString().getBytes(StandardCharsets.UTF_8));
            var output = new ByteArrayOutputStream();
            try (var zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {
                for (var entry : arquivos.entrySet()) {
                    var item = new ZipEntry(entry.getKey()); item.setTime(0); zip.putNextEntry(item); zip.write(entry.getValue()); zip.closeEntry();
                }
            }
            return new Pacote(bytes, output.toByteArray());
        } catch (IOException e) { throw new IllegalStateException("Não foi possível gerar o pacote ICV", e); }
    }
    private void tabela(ArrayNode tabelas, String nome, List<String> colunas, int linhas) {
        var tabela = tabelas.addObject().put("nome", nome).put("linhas", linhas).put("encoding", "UTF-8").put("separador", ",").put("decimal", ".").put("fimDeLinha", "CRLF");
        tabela.set("colunas", json.valueToTree(colunas));
    }
    List<Map<String, String>> linhas(JsonNode s, String hash) {
        List<Map<String, String>> linhas = new ArrayList<>();
        Set<String> modulos = new HashSet<>(); s.path("modulos").forEach(m -> modulos.add(m.asText()));
        for (var c : s.path("contribuicoes")) {
            if (!modulos.contains("RESULTADOS")) continue;
            if (!ConsolidacaoPrevia.validada(c)) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "O resultado contém contribuição sem identidade ou quantidade válida.");
            var linha = comum(s, hash, texto(c, "cicloId")); var q = ExportacoesService.qualidade(s.path("preparacaoEntrega"), texto(c, "id"));
            var quantidades = normalizar(c);
            linha.put("fluxo_tipo", "RESIDUO_SOLIDO".equals(texto(c, "tipo")) ? "SAIDA_TECNOSFERA"
                    : "CONSUMO".equals(texto(c, "tipo")) || "TECNOSFERA".equals(texto(c, "compartimento")) ? "ENTRADA_TECNOSFERA" : "EMISSAO_ELEMENTAR");
            for (String[] par : List.of(new String[]{"tipo_motor", "motor"}, new String[]{"versao_motor", "versaoMotor"}, new String[]{"resultado_id", "snapshotId"},
                    new String[]{"fluxo_codigo", "codigoFluxo"}, new String[]{"fluxo_nome", "substancia"}, new String[]{"substancia", "substancia"},
                    new String[]{"regiao", "regiao"}, new String[]{"compartimento", "compartimento"}, new String[]{"subcompartimento", "subcompartimento"},
                    new String[]{"direcao", "direcao"}, new String[]{"unidade_origem", "unidade"}, new String[]{"base_origem", "baseTemporal"},
                    new String[]{"produto_referencia", "produtoReferencia"}, new String[]{"regra_alocacao", "alocacao"}, new String[]{"origem_dado", "natureza"},
                    new String[]{"mapeamento_origem", "versaoSemantica"}, new String[]{"mapeamento_status", "mapeamento"}, new String[]{"origem_agua", "origemAgua"}, new String[]{"destino_agua", "destinoAgua"})) linha.put(par[0], texto(c, par[1]));
            linha.put("quantidade_origem", numero(quantidades.absoluto())); linha.put("quantidade_por_ha", numero(quantidades.porHa()));
            linha.put("quantidade_por_kg_produto", numero(quantidades.porKgProduto()));
            linha.put("unidade_por_ha", texto(c, "unidade") + "/ha"); linha.put("unidade_por_kg_produto", texto(c, "unidade") + "/kg produto");
            linha.put("regra_normalizacao", "ABSOLUTO/AREA_HA;ABSOLUTO/PRODUCAO_KG;12_HALF_UP"); linha.put("status_valor", "CALCULADA".equals(texto(c, "natureza")) ? "CALCULADO" : "DECLARADO");
            if (c.hasNonNull("versaoMapeamento")) linha.put("mapeamento_origem", texto(c, "versaoMapeamento"));
            for (String[] par : List.of(new String[]{"tipo_dado", "tipoDado"}, new String[]{"incerteza_tipo", "incertezaTipo"}, new String[]{"incerteza_parametros", "incertezaParametros"},
                    new String[]{"pedigree_confiabilidade", "confiabilidade"}, new String[]{"pedigree_completude", "completude"}, new String[]{"pedigree_diferenca_temporal", "diferencaTemporal"},
                    new String[]{"pedigree_diferenca_geografica", "diferencaGeografica"}, new String[]{"pedigree_diferenca_tecnologica", "diferencaTecnologica"}, new String[]{"comentario_qualidade", "comentario"})) linha.put(par[0], texto(q, par[1]));
            for (var m : s.path("motores")) if (texto(c, "snapshotId").equals(m.at("/snapshotAtual/id").asText())) {
                var snapshot = m.path("snapshotAtual");
                linha.put("versao_motor", snapshot.path("versaoMotor").asText());
                linha.put("entrada_sha256", sha256(escrever(snapshot.path("documento")))); linha.put("resultado_sha256", sha256(escrever(snapshot.path("resultado"))));
                linha.put("alertas", snapshot.path("resultado").path("alertas").isMissingNode() ? "" : snapshot.path("resultado").path("alertas").toString());
            }
            linhas.add(linha);
        }
        // O fluxo de produção real de cada Ciclo sempre acompanha o envelope técnico.
        for (var ciclo : s.path("ciclos")) {
            var linha = comum(s, hash, texto(ciclo, "id"));
            linha.put("fluxo_tipo", "FLUXO_REFERENCIA"); linha.put("fluxo_codigo", s.at("/preparacaoEntrega/dados/fluxoReferencia/codigo").asText());
            linha.put("fluxo_nome", ciclo.at("/documento/culturaCodigo").asText()); linha.put("direcao", "SAIDA_TECNOSFERA");
            linha.put("quantidade_origem", numero(producaoKg(ciclo.path("documento")))); linha.put("unidade_origem", "kg");
            linha.put("base_origem", "CICLO"); linha.put("status_valor", "DECLARADO"); linha.put("origem_dado", "DOCUMENTO_AGRICOLA");
            linha.put("entrada_sha256", sha256(escrever(ciclo.path("documento")))); linhas.add(linha);
            if (modulos.contains("INSUMOS")) for (var etapa : ciclo.at("/documento/etapas")) for (var entrada : etapa.path("entradas")) {
                if (!"INFORMADO".equals(texto(entrada, "declaracao"))) continue;
                var insumo = comum(s, hash, texto(ciclo, "id"));
                insumo.put("fluxo_tipo", "ENTRADA_TECNOSFERA"); insumo.put("fluxo_codigo", texto(entrada, "id")); insumo.put("fluxo_nome", texto(entrada, "produto"));
                insumo.put("quantidade_origem", entrada.at("/quantidade/valor").asText()); insumo.put("unidade_origem", entrada.at("/quantidade/unidade").asText());
                insumo.put("base_origem", "DECLARADA_NO_DOCUMENTO"); insumo.put("direcao", "ENTRADA"); insumo.put("status_valor", "DECLARADO");
                insumo.put("origem_dado", "DOCUMENTO_AGRICOLA"); insumo.put("entrada_sha256", sha256(escrever(ciclo.path("documento")))); linhas.add(insumo);
            }
        }
        for (var linha : linhas) for (var valor : linha.values()) if (valor.matches("(?is).*(#DIV/0!|#N/A|#REF!|#VALUE!|#NUM!|#NAME\\?|#NULL!|\\[Select[^]]*]|\\bNaN\\b|\\bInfinity\\b|∞).*"))
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Um campo exportável contém erro ou placeholder. Corrija a preparação da entrega.");
        return linhas;
    }
    private BigDecimal producaoKg(JsonNode documento) {
        if ("DISTRIBUIDA".equals(documento.at("/producaoTerritorial/modo").asText())) {
            BigDecimal total = BigDecimal.ZERO;
            for (var parcela : documento.at("/producaoTerritorial/parcelas")) if ("INFORMADO".equals(texto(parcela, "declaracao"))) total = total.add(massaKg(parcela.path("quantidade")));
            return total;
        }
        return massaKg(documento.path("producao"));
    }
    private BigDecimal massaKg(JsonNode medida) {
        try {
            var valor = new BigDecimal(medida.path("valor").asText());
            return switch (medida.path("unidade").asText()) { case "t" -> valor.movePointRight(3); case "kg" -> valor;
                default -> throw new IllegalArgumentException("Unidade de produção sem conversão"); };
        } catch (IllegalArgumentException e) { throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "A produção não possui uma base válida em massa para a exportação."); }
    }
    private Map<String, String> comum(JsonNode s, String hash, String cicloId) {
        Map<String, String> linha = new LinkedHashMap<>();
        linha.put("schema_version", "1"); linha.put("exportacao_id", texto(s, "exportacaoId")); linha.put("snapshot_sha256", hash); linha.put("estado", "FINAL");
        linha.put("inventario_id", s.at("/revisao/inventarioId").asText()); linha.put("inventario_revisao", s.at("/revisao/numero").asText());
        linha.put("fazenda_id", s.at("/revisao/contexto/fazenda/id").asText()); linha.put("ciclo_id", cicloId);
        for (var ciclo : s.path("ciclos")) if (cicloId.equals(texto(ciclo, "id"))) {
            linha.put("ciclo_revisao", texto(ciclo, "versao")); linha.put("cultura_id", ciclo.at("/documento/culturaCodigo").asText());
            linha.put("data_inicio", ciclo.at("/documento/dataInicial").asText()); linha.put("data_fim", ciclo.at("/documento/dataFinal").asText());
            if (ciclo.at("/documento/areasTalhoes").size() == 1) linha.put("talhao_id", ciclo.at("/documento/areasTalhoes/0/talhaoId").asText());
        }
        var ref = s.at("/preparacaoEntrega/dados/fluxoReferencia");
        linha.put("fluxo_referencia_codigo", texto(ref, "codigo")); linha.put("fluxo_referencia_quantidade", texto(ref, "quantidade"));
        linha.put("fluxo_referencia_unidade_si", texto(ref, "unidadeSi")); linha.put("produto_referencia", texto(ref, "produto")); linha.put("regra_alocacao", texto(ref, "regraAlocacao"));
        return linha;
    }
    record QuantidadesNormalizadas(BigDecimal absoluto, BigDecimal porHa, BigDecimal porKgProduto) { }
    static QuantidadesNormalizadas normalizar(JsonNode contribuicao) {
        var area = positivo(contribuicao.path("areaAtividadeHa"));
        var producaoKg = positivo(contribuicao.path("producaoRealTon")).movePointRight(3);
        var absoluto = contribuicao.path("quantidadeAbsoluta").decimalValue();
        return new QuantidadesNormalizadas(absoluto, absoluto.divide(area, 12, RoundingMode.HALF_UP), absoluto.divide(producaoKg, 12, RoundingMode.HALF_UP));
    }
    private static BigDecimal positivo(JsonNode valor) {
        if (!valor.isNumber() || valor.decimalValue().signum() <= 0) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Área e produção precisam de bases numéricas positivas para exportação.");
        return valor.decimalValue();
    }
    private static String numero(BigDecimal n) { return n.toPlainString(); }
    static String texto(JsonNode node, String campo) { var v = node.path(campo); return v.isNull() || v.isMissingNode() ? "" : v.isNumber() ? numero(v.decimalValue()) : v.asText(); }
    static byte[] csv(List<String> colunas, List<Map<String, String>> linhas) {
        StringBuilder csv = new StringBuilder(String.join(",", colunas)).append("\r\n");
        for (var linha : linhas) { for (int i = 0; i < colunas.size(); i++) {
            if (i > 0) csv.append(',');
            String valor = linha.getOrDefault(colunas.get(i), "");
            csv.append('"').append(valor.replace("\"", "\"\"")).append('"');
        } csv.append("\r\n"); }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }
    byte[] escrever(JsonNode node) { try { return json.writer().with(com.fasterxml.jackson.core.JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN).writeValueAsBytes(node); } catch (IOException e) { throw new IllegalStateException(e); } }
    static String sha256(byte[] bytes) { try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); } }
}
