package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.List;
import static com.agricycle.p03.trabalho.AdaptadorCarbonoComum.bloquear;

/** Decisão por campo compartilhada por diagnóstico, preparação e atualidade; nunca executa motor. */
final class FatoresErosao {
    record Campo(String nome, String rotulo, String unidade, String regional, String padrao, String celula, boolean fracao) { }
    static final String MEDICAO = "soloErodidoMedidoKgHaAno";
    static final List<Campo> CAMPOS = List.of(
            new Campo(MEDICAO, "solo erodido medido", "kg solo/ha/ano", null, null, null, false),
            new Campo("kErodibilidade", "K de erodibilidade", "t h/MJ/mm", "erodibilityFactor", null, null, false),
            new Campo("lsDeclividade", "LS da declividade", "fracao", "slopeFactor", null, null, false),
            new Campo("c1FatorCultura", "fator de cultura C1", "fracao", "cropFactor", null, null, false),
            new Campo("c2FatorPreparoSolo", "fator de preparo do solo C2", "fracao", "tillageFactor", null, null, false),
            new Campo("rErosividade", "R de erosividade", "MJ mm/ha/h/ano", "erosivityFactor", null, null, false),
            new Campo("fatorPraticaConservacionista", "prática conservacionista", "fracao", null, "0.5", "E184", false),
            new Campo("teorFosforoTopsoilKgPKgSolo", "teor de fósforo no solo", "kg P/kg solo", null, "0.00055", "E174", true),
            new Campo("fatorEnriquecimentoFosforo", "enriquecimento de fósforo", "fracao", null, "1.86", "E175", false),
            new Campo("fracaoSoloErodidoChegaRio", "fração do solo erodido que chega ao rio", "fracao", null, "0.2", "E176", true),
            new Campo("fatorAcumulacaoMetais", "acumulação de metais", "fracao", null, "1.86", "D245", false),
            new Campo("fatorErosaoMetais", "erosão de metais até a água", "fracao", null, "0.2", "D246", true));

    record Efetivo(String campo, String valor, String unidade, String tipo, String fonte, String versao,
                   String situacao, String motivo) {
        BigDecimal numero() {
            if (!"DISPONIVEL".equals(situacao)) throw bloquear(motivo);
            return new BigDecimal(valor);
        }
    }
    static Campo campo(String nome) { return CAMPOS.stream().filter(c -> nome.equals(c.nome())).findFirst().orElseThrow(); }
    static DocumentoAgricola.Medida medida(ErosaoAgricola.Dados d, String campo) {
        if (d == null) return null;
        return switch (campo) {
            case MEDICAO -> d.soloErodidoMedidoKgHaAno(); case "kErodibilidade" -> d.kErodibilidade();
            case "lsDeclividade" -> d.lsDeclividade(); case "c1FatorCultura" -> d.c1FatorCultura(); case "c2FatorPreparoSolo" -> d.c2FatorPreparoSolo();
            case "rErosividade" -> d.rErosividade(); case "fatorPraticaConservacionista" -> d.fatorPraticaConservacionista();
            case "teorFosforoTopsoilKgPKgSolo" -> d.teorFosforoTopsoilKgPKgSolo(); case "fatorEnriquecimentoFosforo" -> d.fatorEnriquecimentoFosforo();
            case "fracaoSoloErodidoChegaRio" -> d.fracaoSoloErodidoChegaRio(); case "fatorAcumulacaoMetais" -> d.fatorAcumulacaoMetais();
            case "fatorErosaoMetais" -> d.fatorErosaoMetais(); default -> throw new IllegalArgumentException(campo);
        };
    }
    static boolean ativo(ErosaoAgricola.Dados dados, String campo) { return dados != null && dados.usa(campo, medida(dados, campo)); }
    static Efetivo resolver(ErosaoAgricola.Dados dados, String nome, JsonNode contexto) {
        var c = campo(nome);
        var guardado = dados == null ? null : dados.dadosNecessarios() != null ? dados.dadosNecessarios().get(nome)
                : dados.camposNecessarios() != null && dados.camposNecessarios().contains(nome) ? medida(dados, nome) : null;
        boolean necessario = c.regional() != null && guardado != null
                && !referenciaValida(contexto.path("fatoresRegionais").path(c.regional()).asText(""), c.fracao());
        boolean ajuste = ativo(dados, nome), manual = ajuste || necessario;
        var medida = ajuste ? medida(dados, nome) : guardado;
        if (!manual && MEDICAO.equals(nome)) return new Efetivo(nome, "", c.unidade(), "NAO_SELECIONADO", "", "", "NAO_SELECIONADO", "Medição não selecionada; usa estimativa por fatores.");
        String tipo = manual ? necessario && !ajuste ? "DADO_NECESSARIO" : "MANUAL" : c.regional() != null ? "REGIONAL_CONGELADO" : "PADRAO_MODELO";
        String valor = manual ? medida == null ? "" : medida.valor() : c.regional() != null ? contexto.path("fatoresRegionais").path(c.regional()).asText("") : c.padrao();
        String unidade = manual && medida != null ? medida.unidade() : c.unidade();
        String fonte = manual ? ajuste && dados.origens() != null ? dados.origens().getOrDefault(nome, "") : "" : c.regional() != null ? contexto.path("origemFatores").asText("") : "WFLDB BR - Calc!" + c.celula();
        String versao = c.regional() != null && !manual ? contexto.path("versaoRegional").asText("") : "";
        if (c.regional() != null && !manual) fonte = "REGIONAL:" + versao + "; " + fonte;
        String situacao = "DISPONIVEL", motivo = manual ? "Ajuste ativo, inclusive zero." : "Referência congelada adotada automaticamente.";
        if (valor == null || valor.isBlank()) {
            situacao = "AUSENTE"; valor = "";
            motivo = manual ? "Informe o número de " + c.rotulo() + " ou use Voltar ao valor default." : "Referência de " + c.rotulo() + " indisponível. Informe o dado necessário.";
        } else try {
            var numero = manual ? AdaptadorErosaoCiclo.decimal(medida, c.rotulo()) : new BigDecimal(valor);
            if (numero.signum() < 0 || c.fracao() && numero.compareTo(BigDecimal.ONE) > 0 || manual && numero.scale() > medida.escala() || !c.unidade().equals(unidade)) throw new IllegalArgumentException();
            valor = numero.stripTrailingZeros().toPlainString();
        } catch (com.agricycle.p03.comum.ApiException | IllegalArgumentException e) {
            situacao = "INVALIDO"; motivo = "Confira o número, a unidade e o intervalo de " + c.rotulo() + ".";
        }
        return new Efetivo(nome, valor, unidade, tipo, fonte, versao, situacao, motivo);
    }
    private static boolean referenciaValida(String valor, boolean fracao) {
        try { var numero = new BigDecimal(valor); return numero.signum() >= 0 && (!fracao || numero.compareTo(BigDecimal.ONE) <= 0); }
        catch (IllegalArgumentException e) { return false; }
    }
}
