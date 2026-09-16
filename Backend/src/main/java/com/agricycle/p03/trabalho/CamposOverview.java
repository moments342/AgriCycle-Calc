package com.agricycle.p03.trabalho;

import com.agricycle.p03.fertilizantes.CatalogoComposicaoFertilizantes;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** Regras dimensionais do resumo de composição; esses valores nunca alimentam motores. */
public final class CamposOverview {
    private CamposOverview() { }
    public record Origem(UUID talhaoId, UUID entradaId, String produto, String valor, String fonte) { }
    public record Campo(String codigo, String rotulo, String unidade, String regra, String situacao, String valor, List<Origem> origens) { }
    private static final class Ponderacao {
        private BigDecimal peso = BigDecimal.ZERO, soma = BigDecimal.ZERO;
        private boolean completo = true;
        private final List<Origem> origens = new ArrayList<>();
        void adicionar(BigDecimal valor, BigDecimal base, Origem origem) {
            origens.add(origem);
            if (valor == null || base == null) { completo = false; return; }
            peso = peso.add(base); soma = soma.add(valor.multiply(base));
        }
        Campo resultado(String codigo, String rotulo, String unidade, String regra) {
            String situacao = !completo ? "PENDENTE" : peso.signum() == 0 ? "SEM_BASE" : "DISPONIVEL";
            return new Campo(codigo, rotulo, unidade, regra, situacao, "DISPONIVEL".equals(situacao)
                    ? soma.divide(peso, 6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() : null, List.copyOf(origens));
        }
    }

    static List<Campo> derivar(List<RecortesCiclo.Recorte> recortes, CatalogoComposicaoFertilizantes catalogo) {
        Map<String, Ponderacao> nutrientes = new LinkedHashMap<>();
        Ponderacao vinhaca = new Ponderacao();
        List<Origem> gruposAnimais = new ArrayList<>(), fatoresSazonais = new ArrayList<>();
        for (var recorte : recortes) for (var entrada : recorte.entradas()) {
            if (entrada.declaracao() != DocumentoAgricola.Declaracao.INFORMADO) continue;
            if (entrada.tipo() == DocumentoAgricola.TipoEntrada.FERTILIZANTE_ORGANICO) {
                var dados = entrada.esterco();
                String grupo = dados == null || dados.grupoAnimal() == null || dados.grupoAnimal().isBlank() ? null : dados.grupoAnimal();
                var fator = dados == null ? null : percentual(dados.fatorSazonalPercentual());
                gruposAnimais.add(new Origem(recorte.talhaoId(), entrada.id(), entrada.produto(), grupo, "Informado na entrada"));
                fatoresSazonais.add(new Origem(recorte.talhaoId(), entrada.id(), entrada.produto(), fator == null ? null : fator.stripTrailingZeros().toPlainString(), "Informado na entrada"));
                continue;
            }
            if (entrada.tipo() == DocumentoAgricola.TipoEntrada.VINHACA) {
                var dados = entrada.vinhaca();
                boolean padrao = dados != null && "PADRAO_BR".equals(dados.origemTeorN());
                String fonte = padrao ? "amonia/vinhaca.md; padrão brasileiro" : dados == null ? "" : Objects.toString(dados.fonte(), "");
                var teor = padrao ? new BigDecimal("0.38") : dados != null && "MANUAL".equals(dados.origemTeorN()) && !fonte.isBlank() ? decimal(dados.nitrogenioTotalKgNM3()) : null;
                vinhaca.adicionar(teor, volumeVinhaca(entrada, recorte.areaHa()), new Origem(recorte.talhaoId(), entrada.id(), entrada.produto(), teor == null ? null : teor.stripTrailingZeros().toPlainString(), fonte));
                continue;
            }
            if (entrada.tipo() != DocumentoAgricola.TipoEntrada.FERTILIZANTE_MINERAL) continue;
            var conhecida = catalogo.buscar(entrada.produto());
            var manual = entrada.mineral() == null ? null : entrada.mineral().composicaoManual();
            String fonte = conhecida.isPresent() ? conhecida.get().fonte() : manual == null ? "" : manual.fonte();
            BigDecimal n = conhecida.isPresent() ? conhecida.get().fracaoNitrogenio().movePointRight(2) : manual == null ? null : percentual(manual.percentualN());
            BigDecimal p = conhecida.isPresent() ? conhecida.get().fracaoP2o5().movePointRight(2) : manual == null ? null : percentual(manual.percentualP2o5());
            BigDecimal k = conhecida.isPresent() ? conhecida.get().fracaoK2o().movePointRight(2) : manual == null ? null : percentual(manual.percentualK2o());
            BigDecimal massa = massaMineral(entrada, recorte.areaHa());
            if (fonte.isBlank()) massa = null;
            adicionar(nutrientes, "N", n, massa, entrada, recorte.talhaoId(), fonte);
            adicionar(nutrientes, "P2O5", p, massa, entrada, recorte.talhaoId(), fonte);
            adicionar(nutrientes, "K2O", k, massa, entrada, recorte.talhaoId(), fonte);
        }
        List<Campo> campos = new ArrayList<>(nutrientes.entrySet().stream().map(e -> e.getValue().resultado(e.getKey() + "_MINERAL_PERCENTUAL",
                "Composição média das aplicações minerais: " + e.getKey(), "%", "PONDERACAO_POR_MASSA")).toList());
        if (!vinhaca.origens.isEmpty()) campos.add(vinhaca.resultado("N_VINHACA_CONCENTRACAO", "Concentração média de N na vinhaça", "kg N/m3", "PONDERACAO_POR_VOLUME"));
        if (!gruposAnimais.isEmpty()) campos.add(preservado("GRUPO_ANIMAL", "Grupo animal", "", gruposAnimais));
        if (!fatoresSazonais.isEmpty()) campos.add(preservado("FATOR_SAZONAL_ESTERCOS", "Fator sazonal dos estercos", "%", fatoresSazonais));
        return List.copyOf(campos);
    }
    private static Campo preservado(String codigo, String rotulo, String unidade, List<Origem> origens) {
        boolean completo = origens.stream().noneMatch(o -> o.valor() == null);
        Map<UUID, Set<String>> porRecorte = new HashMap<>();
        origens.forEach(o -> porRecorte.computeIfAbsent(o.talhaoId(), ignorado -> new HashSet<>()).add(o.valor()));
        String situacao = !completo ? "PENDENTE" : porRecorte.values().stream().distinct().count() > 1 ? "VARIA_POR_TALHAO" : "DISPONIVEL";
        return new Campo(codigo, rotulo, unidade, "PRESERVADO_POR_ENTRADA", situacao, null, List.copyOf(origens));
    }
    private static BigDecimal volumeVinhaca(DocumentoAgricola.Entrada entrada, BigDecimal area) {
        var dose = decimal(entrada.quantidade().valor());
        if (dose == null) return null;
        var volumePorHa = switch (entrada.quantidade().unidade()) {
            case "m3/ha" -> dose;
            case "L/ha" -> dose.movePointLeft(3);
            case "mm" -> dose.movePointRight(1);
            default -> null;
        };
        return volumePorHa == null ? null : volumePorHa.multiply(area);
    }
    private static void adicionar(Map<String, Ponderacao> campos, String nutriente, BigDecimal valor, BigDecimal massa, DocumentoAgricola.Entrada entrada, UUID talhaoId, String fonte) {
        campos.computeIfAbsent(nutriente, ignorado -> new Ponderacao()).adicionar(valor, massa,
                new Origem(talhaoId, entrada.id(), entrada.produto(), valor == null ? null : valor.stripTrailingZeros().toPlainString(), fonte));
    }
    private static BigDecimal massaMineral(DocumentoAgricola.Entrada entrada, BigDecimal area) {
        BigDecimal dose = decimal(entrada.quantidade().valor());
        if (dose == null) return null;
        if ("kg/ha".equals(entrada.quantidade().unidade())) return dose.multiply(area);
        if ("L/ha".equals(entrada.quantidade().unidade()) && entrada.mineral() != null) {
            var densidade = decimal(entrada.mineral().densidadeKgM3());
            if (densidade != null && densidade.signum() > 0) return dose.multiply(area).multiply(densidade).movePointLeft(3);
        }
        return null;
    }
    private static BigDecimal percentual(String texto) {
        var valor = decimal(texto);
        return valor != null && valor.compareTo(new BigDecimal("100")) <= 0 ? valor : null;
    }
    private static BigDecimal decimal(String texto) {
        try {
            if (texto == null || !texto.matches("\\d+(\\.\\d+)?")) return null;
            var valor = new BigDecimal(texto);
            return valor.scale() <= 6 && valor.precision() - valor.scale() <= 18 ? valor : null;
        } catch (NumberFormatException e) { return null; }
    }
}
