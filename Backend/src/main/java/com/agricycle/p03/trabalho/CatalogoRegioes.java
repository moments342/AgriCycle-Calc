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

    public Regiao exigir(String id) {
        return regioes.stream().filter(regiao -> regiao.id().equals(id)).findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Escolha uma Região do catálogo."));
    }

    public record Regiao(String id, String nome, String nivel, String nomeCanonico, String versaoCatalogo) { }
}
