package com.agricycle.p03.trabalho;

import java.math.BigDecimal;
import java.util.*;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;

/** Valores externos em kg/ha. A aplicação é a Entrada que contém este registro. */
public record PestLciAgricola(UUID id, String substancia, String cas, String fonte, String versao,
                              Map<Campo, Medida> inicial, Map<Campo, Medida> secundaria) {
    public PestLciAgricola {
        substancia = Objects.requireNonNullElse(substancia, "");
        inicial = inicial == null ? Map.of() : inicial;
        secundaria = secundaria == null ? Map.of() : secundaria;
    }
    public enum Campo { AIR, FIELD_SOIL_SURFACE, LEAF_SURFACE, OFF_FIELD_SURFACE, LEAF_UPTAKE, GROUNDWATER, DEGRADATION }
    private static final Set<Campo> INICIAIS = EnumSet.of(Campo.AIR, Campo.FIELD_SOIL_SURFACE, Campo.LEAF_SURFACE, Campo.OFF_FIELD_SURFACE);
    void validarEstrutura() {
        exigir(id != null, "Resultado PestLCI sem identidade.");
        for (String texto : Arrays.asList(substancia, cas, fonte, versao))
            if (texto != null) texto(texto, 1200);
        validarValores(inicial, INICIAIS); validarValores(secundaria, EnumSet.allOf(Campo.class));
    }
    private void validarValores(Map<Campo, Medida> valores, Set<Campo> permitidos) {
        if (valores == null) return;
        exigir(permitidos.containsAll(valores.keySet()), "Compartimento PestLCI incompatível com a distribuição.");
        valores.forEach((campo, medida) -> {
            exigir(medida != null && "kg/ha".equals(medida.unidade()) && medida.escala() >= 0 && medida.escala() <= 12,
                    "PestLCI exige kg/ha e escala de 0 a 12; frações e kg totais devem ser preparados externamente.");
            texto(medida.valor(), 80);
            if (!medida.valor().isBlank()) {
                BigDecimal valor = decimal(medida);
                exigir(valor != null && valor.signum() >= 0 && valor.scale() <= medida.escala()
                        && valor.precision() - valor.scale() <= 18, "PestLCI exige decimal não negativo compatível com a escala declarada.");
            }
        });
    }
    void pendencias(List<Pendencia> pendencias, String entrada) {
        String campo = entrada + "/pestLci:" + id;
        if (substancia == null || substancia.isBlank()) pendencias.add(new Pendencia(campo, "Informe a substância do resultado PestLCI."));
        if (valor(inicial, Campo.AIR) == null && valor(secundaria, Campo.AIR) == null)
            pendencias.add(new Pendencia(campo, "Ar: informe o resultado inicial ou secundário em kg/ha."));
        // OR do workbook escolhe o par inteiro. Não misturar campo inicial com fora secundário.
        boolean usaInicial = valor(inicial, Campo.FIELD_SOIL_SURFACE) != null || valor(inicial, Campo.OFF_FIELD_SURFACE) != null;
        var par = usaInicial ? inicial : secundaria;
        if (valor(par, Campo.FIELD_SOIL_SURFACE) == null)
            pendencias.add(new Pendencia(campo, "Solo do campo: informe o valor " + (usaInicial ? "inicial" : "secundário") + " em kg/ha."));
        if (valor(par, Campo.OFF_FIELD_SURFACE) == null)
            pendencias.add(new Pendencia(campo, "Fora do campo: informe o valor " + (usaInicial ? "inicial" : "secundário") + " em kg/ha para completar o par selecionado."));
    }
    static BigDecimal valor(Map<Campo, Medida> valores, Campo campo) { return valores == null ? null : decimal(valores.get(campo)); }
    private static BigDecimal decimal(Medida medida) {
        if (medida == null || medida.valor() == null || !medida.valor().matches("-?\\d+(\\.\\d+)?")) return null;
        return new BigDecimal(medida.valor());
    }
    PestLciAgricola copiar() { return new PestLciAgricola(UUID.randomUUID(), substancia, cas, fonte, versao, inicial, secundaria); }
}
