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
        exigir(id != null, "Não conseguimos identificar este registro PestLCI. Adicione o registro novamente e confira os valores antes de salvar.");
        for (String texto : Arrays.asList(substancia, cas, fonte, versao))
            if (texto != null) texto(texto, 1200);
        validarValores(inicial, INICIAIS); validarValores(secundaria, EnumSet.allOf(Campo.class));
    }
    private void validarValores(Map<Campo, Medida> valores, Set<Campo> permitidos) {
        if (valores == null) return;
        exigir(permitidos.containsAll(valores.keySet()), "Confira o destino do resultado PestLCI. Use uma das opções disponíveis para a distribuição inicial ou para as emissões secundárias.");
        valores.forEach((campo, medida) -> {
            exigir(medida != null && "kg/ha".equals(medida.unidade()) && medida.escala() >= 0 && medida.escala() <= 12,
                    "Informe os resultados PestLCI em kg/ha, com até 12 casas decimais. Converta frações ou massas totais para kg/ha fora do sistema antes de registrá-las.");
            texto(medida.valor(), 80);
            if (!medida.valor().isBlank()) {
                BigDecimal valor = decimal(medida);
                exigir(valor != null && valor.signum() >= 0 && valor.scale() <= medida.escala()
                        && valor.precision() - valor.scale() <= 18, "Informe um resultado PestLCI igual ou maior que zero, respeitando as casas decimais indicadas e o limite de 18 dígitos antes da vírgula.");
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
