package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class CatalogoMunicipios {
    private final Map<String, Municipio> municipios;

    public CatalogoMunicipios(CatalogoRegioes regioes) {
        var mesorregioes = regioes.listar().stream().filter(r -> r.nivel().equals("MESORREGIAO"))
                .collect(Collectors.toMap(r -> normalizar(r.nomeCanonico()), Function.identity()));
        try (var arquivo = CatalogoMunicipios.class.getResourceAsStream("/municipios-br-ibge.csv")) {
            if (arquivo == null) throw new IllegalStateException("Catálogo de Municípios não encontrado.");
            byte[] dados = arquivo.readAllBytes();
            String versao = "municipios-ibge-v1:" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(dados));
            var indice = new LinkedHashMap<String, Municipio>();
            new String(dados, StandardCharsets.UTF_8).lines().skip(1).filter(l -> !l.isBlank()).forEach(linha -> {
                String[] c = linha.split(";", -1);
                if (c.length != 10 || !c[3].matches("[0-9]{7}") || !c[3].startsWith(c[8]))
                    throw new IllegalStateException("Município inválido no catálogo: " + linha);
                var regiao = mesorregioes.get(normalizar(c[1]));
                if (regiao == null) throw new IllegalStateException("Mesorregião sem fatores: " + c[1]);
                var municipio = new Municipio(c[3], c[2], c[7], c[0], c[8], c[1], c[4], c[5], c[6], c[9], regiao.id(), versao);
                if (indice.putIfAbsent(municipio.id(), municipio) != null)
                    throw new IllegalStateException("Código IBGE de Município duplicado: " + municipio.id());
            });
            municipios = java.util.Collections.unmodifiableMap(indice);
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new IllegalStateException("Não foi possível carregar o catálogo de Municípios.", e);
        }
    }

    private static String normalizar(String nome) {
        return Normalizer.normalize(nome, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }

    public List<Municipio> listar() { return List.copyOf(municipios.values()); }

    public Municipio exigir(String id) {
        Municipio municipio = id == null ? null : municipios.get(id);
        if (municipio == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Escolha um Município do catálogo.");
        return municipio;
    }

    public record Municipio(String id, String nome, String uf, String estado, String codigoUf,
                            String mesorregiao, String codigoMesorregiao, String microrregiao, String codigoMicrorregiao,
                            String observacao, String regiaoId, String versaoCatalogo) { }
}
