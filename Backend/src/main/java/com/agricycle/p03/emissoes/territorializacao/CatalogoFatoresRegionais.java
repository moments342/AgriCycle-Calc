package com.agricycle.p03.emissoes.territorializacao;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class CatalogoFatoresRegionais {

    private static final String SELECT = "[Select]";
    private static final String RESOURCE = "/fatores-regionais-br.csv";
    private static final CatalogoFatoresRegionais PADRAO = carregarPadrao();

    private final Map<String, UnidadeTerritorialRegional> unidadesPorChave;

    private CatalogoFatoresRegionais(Map<String, UnidadeTerritorialRegional> unidadesPorChave) {
        this.unidadesPorChave = Collections.unmodifiableMap(new LinkedHashMap<>(unidadesPorChave));
    }

    public static CatalogoFatoresRegionais padrao() {
        return PADRAO;
    }

    public Optional<UnidadeTerritorialRegional> buscar(String nome) {
        if (semSelecao(nome)) {
            return Optional.empty();
        }
        return Optional.ofNullable(unidadesPorChave.get(chave(nome)));
    }

    public BigDecimal fatorOpcionalOuZero(String nome, FatorRegional fator) {
        return buscar(nome)
                .map(unidade -> unidade.fator(fator))
                .orElse(BigDecimal.ZERO);
    }

    public BigDecimal exigirFator(String nome, FatorRegional fator) {
        return buscar(nome)
                .map(unidade -> unidade.fator(fator))
                .orElseThrow(() -> new IllegalArgumentException("Não encontramos a região selecionada: " + nome + ". Escolha uma região disponível no catálogo."));
    }

    public Collection<UnidadeTerritorialRegional> unidades() {
        return unidadesPorChave.values();
    }

    private static CatalogoFatoresRegionais carregarPadrao() {
        InputStream stream = CatalogoFatoresRegionais.class.getResourceAsStream(RESOURCE);
        if (stream == null) {
            throw new IllegalStateException("Recurso de fatores regionais nao encontrado: " + RESOURCE);
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            Map<String, UnidadeTerritorialRegional> unidades = new LinkedHashMap<>();
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                UnidadeTerritorialRegional unidade = parse(line);
                unidades.put(chave(unidade.nome()), unidade);
            }
            return new CatalogoFatoresRegionais(unidades);
        } catch (IOException exception) {
            throw new IllegalStateException("Nao foi possivel carregar fatores regionais.", exception);
        }
    }

    private static UnidadeTerritorialRegional parse(String line) {
        String[] values = line.split(";", -1);
        if (values.length != 16) {
            throw new IllegalStateException("Linha invalida no catalogo regional: " + line);
        }
        return new UnidadeTerritorialRegional(
                values[0],
                values[1],
                decimal(values[2]),
                decimal(values[3]),
                decimal(values[4]),
                decimal(values[5]),
                decimal(values[6]),
                decimal(values[7]),
                decimal(values[8]),
                decimal(values[9]),
                decimal(values[10]),
                decimal(values[11]),
                decimal(values[12]),
                decimal(values[13]),
                decimal(values[14]),
                decimal(values[15])
        );
    }

    private static BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }

    private static boolean semSelecao(String nome) {
        return nome == null || nome.isBlank() || SELECT.equalsIgnoreCase(nome.trim());
    }

    private static String chave(String nome) {
        String normalizado = Normalizer.normalize(nome.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return normalizado.toUpperCase(Locale.ROOT);
    }
}
