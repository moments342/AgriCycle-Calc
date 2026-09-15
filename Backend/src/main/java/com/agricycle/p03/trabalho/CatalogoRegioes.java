package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.LinkedHashMap;

@Component
public class CatalogoRegioes {
    private static final Set<String> UFS = Set.of("Acre", "Alagoas", "Amapá", "Amazonas", "Bahia", "Ceará",
            "Distrito Federal", "Espírito Santo", "Goiás", "Maranhão", "Mato Grosso", "Mato Grosso do Sul",
            "Minas Gerais", "Pará", "Paraíba", "Paraná", "Pernambuco", "Piauí", "Rio de Janeiro",
            "Rio Grande do Norte", "Rio Grande do Sul", "Rondônia", "Roraima", "Santa Catarina", "São Paulo", "Sergipe", "Tocantins");
    private final List<Regiao> regioes = carregar();

    private static List<Regiao> carregar() {
        // O índice legado por nome funde DISTRITO FEDERAL (mesorregião) e Distrito Federal (UF).
        // A fonte original preserva as duas linhas; a identidade nova inclui o nível territorial.
        try (var arquivo = CatalogoRegioes.class.getResourceAsStream("/fatores-regionais-br.csv")) {
            if (arquivo == null) throw new IllegalStateException("Catálogo de Regiões não encontrado.");
            byte[] dados = arquivo.readAllBytes();
            String versao = "regioes-v1:" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(dados));
            return new String(dados, StandardCharsets.UTF_8).lines().skip(1).filter(linha -> !linha.isBlank()).map(linha -> {
                String nome = linha.substring(0, linha.indexOf(';'));
                String nivel = nome.equals("WHOLE BRAZIL") ? "PAIS" : UFS.contains(nome) ? "UNIDADE_FEDERATIVA" : "MESORREGIAO";
                return new Regiao(nivel + ":" + nome, nome.equals("WHOLE BRAZIL") ? "Brasil" : nome, nivel, nome, versao);
            }).toList();
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new IllegalStateException("Não foi possível carregar o catálogo de Regiões.", e);
        }
    }

    public List<Regiao> listar() { return regioes; }

    public Map<String, String> fatores(String id) {
        Regiao regiao = exigir(id);
        try (var arquivo = CatalogoRegioes.class.getResourceAsStream("/fatores-regionais-br.csv")) {
            if (arquivo == null) throw new IllegalStateException("Catálogo de Regiões não encontrado.");
            var linhas = new String(arquivo.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            String[] campos = linhas.get(0).split(";", -1);
            for (String linha : linhas.subList(1, linhas.size())) {
                String[] valores = linha.split(";", -1);
                if (!valores[0].equals(regiao.nomeCanonico())) continue;
                if (valores.length != campos.length) throw new IllegalStateException("Linha regional incompleta.");
                Map<String, String> fatores = new LinkedHashMap<>();
                for (int i = 1; i < campos.length; i++) fatores.put(campos[i], valores[i]);
                return fatores;
            }
            throw new IllegalStateException("Fatores da Região não encontrados.");
        } catch (IOException e) { throw new IllegalStateException("Não foi possível carregar os fatores regionais.", e); }
    }

    public Regiao exigir(String id) {
        return regioes.stream().filter(regiao -> regiao.id().equals(id)).findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Escolha uma Região do catálogo."));
    }

    public record Regiao(String id, String nome, String nivel, String nomeCanonico, String versaoCatalogo) { }
}
