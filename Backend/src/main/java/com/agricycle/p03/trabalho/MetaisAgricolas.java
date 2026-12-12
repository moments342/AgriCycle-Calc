package com.agricycle.p03.trabalho;

import java.time.LocalDate;
import java.time.MonthDay;
import java.time.format.DateTimeParseException;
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
        opcional(anoReferencia, 9); opcional(fontePeriodo, 400);
        validarTeores(teoresColheita, Set.of("mg/kg MS"));
    }

    /** O ano agrícola identifica uma safra, sem converter datas em frações de uma taxa anual. */
    static String pendenciaPeriodo(DocumentoAgricola documento) {
        String referencia = documento.metais() == null ? null : documento.metais().anoReferencia();
        if (referencia == null || !referencia.matches("[1-9][0-9]{3}(/[1-9][0-9]{3})?"))
            return "Informe o ano civil (AAAA) ou o ano agrícola (AAAA/AAAA) dos metais.";
        LocalDate inicio, fim;
        try {
            inicio = LocalDate.parse(documento.dataInicial());
            fim = LocalDate.parse(documento.dataFinal());
        } catch (DateTimeParseException e) {
            return "Preencha as datas do Ciclo para conferir a referência anual dos metais.";
        }
        if (fim.isBefore(inicio)) return "Confira a ordem das datas do Ciclo.";
        // As duas datas contam. De 29/02 até 28/02 do ano seguinte cabe em uma base anual.
        int viradas = fim.getYear() - inicio.getYear();
        if (viradas > 1 || viradas == 1 && MonthDay.from(fim).compareTo(MonthDay.from(inicio)) >= 0)
            return "O Ciclo ultrapassa um ano. O balanço de metais exige dados de um único período anual.";

        int primeiro = Integer.parseInt(referencia.substring(0, 4));
        int ultimo = referencia.length() == 4 ? primeiro : Integer.parseInt(referencia.substring(5));
        if (referencia.length() == 9 && ultimo != primeiro + 1)
            return "Informe dois anos consecutivos para o ano agrícola dos metais.";
        if (inicio.getYear() < primeiro || fim.getYear() > ultimo) {
            if (viradas == 1) return "Para estas datas, informe o ano agrícola " + inicio.getYear() + "/" + fim.getYear() + ".";
            return "Informe " + inicio.getYear() + " ou um ano agrícola que inclua esse ano.";
        }
        return null;
    }

    static final String CONFIRMACAO_ANUAL = "Confirme que as aplicações, a colheita e a erosão correspondem a este Ciclo, sem repetir totais de outras culturas.";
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
