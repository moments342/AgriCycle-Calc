package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.MensagemCalculo;

import com.agricycle.p03.emissoes.metaispesados.MotorMetaisPesados;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Cada recorte precisa ser válido; saldo negativo permanece diagnóstico sem contribuição. */
@Component
class ExecucaoMetaisCiclo {
    static final List<String> METAIS = List.of("cd", "cu", "pb", "cr", "hg", "as");
    private final MotorMetaisPesados motor;
    private final ObjectMapper json;
    ExecucaoMetaisCiclo(MotorMetaisPesados motor, ObjectMapper json) { this.motor = motor; this.json = json; }

    ExecucaoMotorCiclo executar(AdaptadorMetaisCiclo.Plano plano) {
        List<ObjectNode> subexecucoes = new ArrayList<>();
        String erro = null;
        try {
            for (var recorte : plano.recortes()) {
                // O denominador auxiliar positivo só permite executar o motor legado no recorte
                // sem colheita. Toda normalização sem produção real é descartada na projeção.
                BigDecimal produtividade = (recorte.producaoTon().signum() > 0 ? recorte.producaoTon() : plano.producaoTon())
                        .divide(recorte.areaHa(), 36, RoundingMode.HALF_UP);
                ObjectNode resultado = json.valueToTree(motor.calcular(recorte.entrada(), recorte.areaHa(), produtividade));
                boolean negativo = METAIS.stream().anyMatch(m -> resultado.path("soloAgricolaMgHaAno").path(m).decimalValue().signum() < 0);
                // Não permita que o arredondamento da saída transforme um saldo negativo em zero válido.
                JsonNode entrada = json.valueToTree(recorte.entrada());
                negativo |= METAIS.stream().anyMatch(m -> entrada.path("entradaMineralMgHaAno").path(m).decimalValue()
                        .add(entrada.path("entradaManureMgHaAno").path(m).decimalValue())
                        .compareTo(entrada.path("teorCropMgKgMateriaSeca").path(m).decimalValue()
                                .multiply(recorte.entrada().rendimentoMateriaSecaKgHaAno())) < 0);
                if (negativo) erro = "Saldo técnico de metais negativo: a retirada supera as entradas. Nenhuma contribuição de metais é publicada; confira teores, quantidades e base anual.";
                normalizar(resultado, recorte.producaoTon());
                ObjectNode sub = json.createObjectNode().put("talhaoId", recorte.talhaoId() == null ? null : recorte.talhaoId().toString())
                        .put("situacao", negativo ? "COM_ERRO" : "ATUAL");
                sub.set("resultado", resultado); sub.set("adaptacao", recorte.adaptacao()); subexecucoes.add(sub);
            }
            ObjectNode resultado = consolidar(plano, subexecucoes);
            return new ExecucaoMotorCiclo("METAIS_PESADOS", MotorMetaisPesados.VERSAO, plano.adaptacao(), subexecucoes, resultado, erro, true);
        } catch (IllegalArgumentException | ArithmeticException ex) {
            return new ExecucaoMotorCiclo("METAIS_PESADOS", MotorMetaisPesados.VERSAO, plano.adaptacao(), subexecucoes, null, MensagemCalculo.de(ex), true);
        }
    }

    private ObjectNode consolidar(AdaptadorMetaisCiclo.Plano plano, List<ObjectNode> subs) {
        ObjectNode resultado;
        if (subs.size() == 1) resultado = ((ObjectNode) subs.get(0).path("resultado")).deepCopy();
        else {
            resultado = json.createObjectNode().put("versaoMotor", MotorMetaisPesados.VERSAO).put("origemSoloErodido", "POR_TALHAO")
                    .put("origemTeorCrop", "FONTES_PRESERVADAS_NOS_RECORTES");
            for (String campo : List.of("soloErodidoKgHaAno", "rendimentoMateriaSecaKgHaAno")) {
                BigDecimal soma = BigDecimal.ZERO;
                for (int i = 0; i < subs.size(); i++) soma = soma.add(subs.get(i).path("resultado").path(campo).decimalValue().multiply(plano.recortes().get(i).areaHa()));
                resultado.put(campo, dividir(soma, plano.areaHa()));
            }
            for (String campo : List.of("erosaoAguaSuperficialMgHaAno", "erosaoAguaSuperficialKgHaAno", "entradaMineralMgHaAno",
                    "entradaManureMgHaAno", "retiradaColheitaMgHaAno", "soloAgricolaMgHaAno", "soloAgricolaKgHaAno")) {
                ObjectNode valores = resultado.putObject(campo);
                for (String metal : METAIS) {
                    BigDecimal soma = BigDecimal.ZERO;
                    for (int i = 0; i < subs.size(); i++) soma = soma.add(subs.get(i).path("resultado").path(campo).path(metal).decimalValue().multiply(plano.recortes().get(i).areaHa()));
                    valores.put(metal, dividir(soma, plano.areaHa()));
                }
            }
            for (String campo : List.of("erosaoAguaSuperficialKgTalhaoAno", "soloAgricolaKgTalhaoAno")) {
                ObjectNode valores = resultado.putObject(campo);
                for (String metal : METAIS) valores.put(metal, subs.stream().map(s -> s.path("resultado").path(campo).path(metal).decimalValue()).reduce(BigDecimal.ZERO, BigDecimal::add));
            }
            resultado.putArray("detalhes"); resultado.putArray("alertas").add("Composição, retirada e fatores preservados por Talhão; nenhum dado foi rateado.");
        }
        normalizar(resultado, plano.producaoTon());
        return resultado;
    }
    private void normalizar(ObjectNode resultado, BigDecimal producao) {
        for (String grupo : List.of("erosaoAguaSuperficial", "soloAgricola")) {
            if (producao.signum() <= 0) { resultado.putNull(grupo + "PorToneladaKg"); continue; }
            ObjectNode valores = resultado.putObject(grupo + "PorToneladaKg");
            for (String metal : METAIS) valores.put(metal, dividir(resultado.path(grupo + "KgTalhaoAno").path(metal).decimalValue(), producao));
        }
    }
    private BigDecimal dividir(BigDecimal numerador, BigDecimal denominador) { return numerador.divide(denominador, 6, RoundingMode.HALF_UP); }
}
