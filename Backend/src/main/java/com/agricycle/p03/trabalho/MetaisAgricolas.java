package com.agricycle.p03.trabalho;

import java.util.Set;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;

/** Análises manuais e seleção opcional da referência do produto; fontes históricas são preservadas. */
@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
public record MetaisAgricolas(String anoReferencia, Boolean baseAnualConfirmada, String fontePeriodo, Teores teoresColheita) {
    public record Valores(String cd, String cu, String pb, String cr, String hg, String as) { }
    public record Teores(String unidade, String fonte, Valores valores) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Composicao(Teores teores, Medida fracaoMateriaSeca, String fonteMateriaSeca,
                             Medida densidadeKgM3, String fonteDensidade, String produtoReferencia, Boolean usarReferencia) { }
    static final Set<String> UNIDADES = Set.of("mg/kg produto", "mg/kg MS", "mg/L", "mg/kg N", "mg/kg P2O5", "mg/kg K2O");

    void validarEstrutura() {
        opcional(anoReferencia, 4); opcional(fontePeriodo, 400);
        validarTeores(teoresColheita, Set.of("mg/kg MS"));
    }
    static void validarComposicao(Composicao composicao) {
        opcional(composicao.produtoReferencia(), 80);
        validarTeores(composicao.teores(), UNIDADES);
        medidaOpcional(composicao.fracaoMateriaSeca(), Set.of("fracao", "%"));
        medidaOpcional(composicao.densidadeKgM3(), Set.of("kg/m3"));
        opcional(composicao.fonteMateriaSeca(), 400); opcional(composicao.fonteDensidade(), 400);
    }
    private static void validarTeores(Teores teores, Set<String> unidades) {
        if (teores == null) return;
        exigir(teores.unidade() != null && unidades.contains(teores.unidade()), "Selecione uma das unidades disponíveis para o teor de metais.");
        opcional(teores.fonte(), 1200);
        if (teores.valores() == null) return;
        for (var valor : new String[]{teores.valores().cd(), teores.valores().cu(), teores.valores().pb(),
                teores.valores().cr(), teores.valores().hg(), teores.valores().as()}) opcional(valor, 80);
    }
    private static void opcional(String valor, int limite) { if (valor != null) texto(valor, limite); }
}
