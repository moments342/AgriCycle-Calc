package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.MensagemCalculo;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.emissoes.no2.MotorNo2;
import com.agricycle.p03.emissoes.no2.No2Resultado;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Executa NO2 após Amônia, preservando o escopo territorial de cada tentativa. */
@Component
class ExecucaoNo2Ciclo {
    private final AdaptadorNo2Ciclo adaptador;
    private final MotorNo2 motor;
    private final ObjectMapper json;

    ExecucaoNo2Ciclo(AdaptadorNo2Ciclo adaptador, MotorNo2 motor, ObjectMapper json) {
        this.adaptador = adaptador;
        this.motor = motor;
        this.json = json;
    }

    record MotorExecucao(String motor, String versaoMotor, ObjectNode adaptacao,
                         ArrayNode dependencias, List<ObjectNode> subexecucoes,
                         Object resultado, String erro, boolean invocacaoReal) {
    }

    MotorExecucao executar(AdaptadorAmoniaCiclo.Plano plano, ExecucaoAmoniaCiclo.Tentativa amonia,
                           DocumentoAgricola documento) {
        if (plano == null) {
            return new MotorExecucao("NO2", MotorNo2.VERSAO, null, null, List.of(), null,
                    "O cálculo de NO2 precisa dos dados de Amônia. Confira as aplicações e as pendências de Amônia antes de recalcular.", false);
        }
        if (amonia == null || amonia.resultado() == null) {
            String detalhe = amonia == null || amonia.erro() == null
                    ? "resultado de Amônia indisponível" : amonia.erro();
            return new MotorExecucao("NO2", MotorNo2.VERSAO, null, null, List.of(), null,
                    "O resultado de Amônia necessário para calcular NO2 não está válido. Confira o motivo: " + detalhe, false);
        }
        List<AdaptadorNo2Ciclo.Escopo> escopos;
        try {
            escopos = adaptador.escopos(plano, amonia, documento);
        } catch (ApiException | IllegalArgumentException | ArithmeticException ex) {
            return new MotorExecucao("NO2", MotorNo2.VERSAO, null, null, List.of(), null, MensagemCalculo.de(ex), false);
        }
        List<No2Resultado> resultados = new ArrayList<>();
        List<ObjectNode> subexecucoes = new ArrayList<>();
        List<ObjectNode> preparacoes = new ArrayList<>();
        ObjectNode primeiraAdaptacao = null;
        ArrayNode dependencias = null;
        String erro = null;
        boolean invocacaoReal = false;
        for (var escopo : escopos) {
            AdaptadorNo2Ciclo.Preparacao preparacao = null;
            try {
                preparacao = adaptador.preparar(escopo);
                preparacoes.add(preparacao.adaptacao());
                if (primeiraAdaptacao == null) {
                    primeiraAdaptacao = preparacao.adaptacao();
                    dependencias = preparacao.dependencias();
                }
                invocacaoReal = true;
                No2Resultado resultado = motor.calcular(preparacao.entrada(), escopo.areaHa(), produtividade(escopo));
                if (resultado.nitrogenioBaseNo2KgNHa().compareTo(BigDecimal.ZERO) < 0) {
                    throw new IllegalArgumentException("A base de nitrogênio para NO2 ficou negativa após descontar a Amônia. O resultado ficou fora dos totais; confira as quantidades, as unidades e o resultado de Amônia.");
                }
                resultados.add(resultado);
                ObjectNode sub = json.createObjectNode();
                sub.put("talhaoId", escopo.talhaoId() == null ? (String) null : escopo.talhaoId().toString());
                sub.set("adaptacao", preparacao.adaptacao().deepCopy());
                sub.put("situacao", "ATUAL");
                sub.set("resultado", json.valueToTree(resultado));
                subexecucoes.add(sub);
            } catch (ApiException | IllegalArgumentException | ArithmeticException ex) {
                erro = erro == null ? MensagemCalculo.de(ex) : erro;
                ObjectNode sub = json.createObjectNode();
                sub.put("talhaoId", escopo.talhaoId() == null ? (String) null : escopo.talhaoId().toString());
                if (preparacao != null) sub.set("adaptacao", preparacao.adaptacao().deepCopy());
                sub.put("situacao", "COM_ERRO").put("erro", MensagemCalculo.de(ex));
                subexecucoes.add(sub);
            }
        }
        if (erro != null || resultados.size() != escopos.size()) {
            return new MotorExecucao("NO2", MotorNo2.VERSAO, primeiraAdaptacao == null ? null : primeiraAdaptacao,
                    dependencias, List.copyOf(subexecucoes), null,
                    erro == null ? "Não foi possível calcular NO2 em toda a área necessária. Confira as pendências de cada Talhão ou do Ciclo." : erro,
                    invocacaoReal);
        }
        No2Resultado resultado = agregar(resultados, escopos, plano.consolidado().areaHa(), plano.consolidado().producaoTon());
        ObjectNode adaptacao = adaptacaoAgregada(preparacoes, plano, primeiraAdaptacao);
        ArrayNode dependenciasAgregadas = adaptacao != null && adaptacao.path("dependencias").isArray()
                ? (ArrayNode) adaptacao.path("dependencias") : dependencias;
        return new MotorExecucao("NO2", MotorNo2.VERSAO, adaptacao, dependenciasAgregadas,
                List.copyOf(subexecucoes), resultado, null, invocacaoReal);
    }

    MotorExecucao executar(AdaptadorAmoniaCiclo.Plano plano, ExecucaoAmoniaCiclo.Tentativa amonia) {
        return executar(plano, amonia, null);
    }

    private BigDecimal produtividade(AdaptadorNo2Ciclo.Escopo escopo) {
        if (escopo.producaoTon() == null || escopo.producaoTon().compareTo(BigDecimal.ZERO) <= 0) return null;
        return escopo.producaoTon().divide(escopo.areaHa(), 12, RoundingMode.HALF_UP);
    }

    private No2Resultado agregar(List<No2Resultado> resultados, List<AdaptadorNo2Ciclo.Escopo> escopos,
                                 BigDecimal areaCanonica, BigDecimal producaoCanonica) {
        if (resultados.size() == 1 && escopos.size() == 1 && escopos.get(0).talhaoId() == null) return resultados.get(0);
        BigDecimal area = areaCanonica == null || areaCanonica.signum() <= 0 ? somaAreas(escopos) : areaCanonica;
        BigDecimal producao = producaoCanonica != null && producaoCanonica.compareTo(BigDecimal.ZERO) > 0
                ? producaoCanonica : somaProducoes(escopos);
        BigDecimal mineral = BigDecimal.ZERO, organico = BigDecimal.ZERO, vin = BigDecimal.ZERO,
                aplicado = BigDecimal.ZERO, amoniaMineral = BigDecimal.ZERO, amoniaManure = BigDecimal.ZERO,
                amoniaVin = BigDecimal.ZERO, amoniaTotal = BigDecimal.ZERO, volatilizado = BigDecimal.ZERO,
                base = BigDecimal.ZERO, nox = BigDecimal.ZERO, no2Total = BigDecimal.ZERO;
        LinkedHashSet<String> alertas = new LinkedHashSet<>();
        for (int i = 0; i < resultados.size(); i++) {
            No2Resultado r = resultados.get(i);
            BigDecimal a = escopos.get(i).areaHa();
            mineral = mineral.add(r.nitrogenioMineralKgNHa().multiply(a));
            organico = organico.add(r.nitrogenioOrganicoKgNHa().multiply(a));
            vin = vin.add(r.nitrogenioVinhacaKgNHa().multiply(a));
            aplicado = aplicado.add(r.nitrogenioAplicadoTotalKgNHa().multiply(a));
            amoniaMineral = amoniaMineral.add(r.amoniaMineralKgNh3Ha().multiply(a));
            amoniaManure = amoniaManure.add(r.amoniaManureKgNh3Ha().multiply(a));
            amoniaVin = amoniaVin.add(r.amoniaVinhacaKgNh3Ha().multiply(a));
            amoniaTotal = amoniaTotal.add(r.amoniaTotalKgNh3Ha().multiply(a));
            volatilizado = volatilizado.add(r.nitrogenioVolatilizadoComoNh3NKgNHa().multiply(a));
            base = base.add(r.nitrogenioBaseNo2KgNHa().multiply(a));
            nox = nox.add(r.emissaoNoxNKgNHa().multiply(a));
            no2Total = no2Total.add(r.emissaoNo2KgTalhao());
            alertas.addAll(r.alertas());
        }
        No2Resultado primeiro = resultados.get(0);
        BigDecimal aplicadoHa = dividir(aplicado, area);
        BigDecimal no2HaPonderado = dividir(no2Total, area);
        return new No2Resultado(
                primeiro.versaoMotor(), dividir(mineral, area), dividir(organico, area), dividir(vin, area),
                resultados.stream().map(No2Resultado::origemNitrogenioVinhaca).distinct().count() == 1
                        ? primeiro.origemNitrogenioVinhaca() : "AGREGADO",
                aplicadoHa, dividir(amoniaMineral, area), dividir(amoniaManure, area), dividir(amoniaVin, area),
                dividir(amoniaTotal, area), dividir(volatilizado, area), dividir(base, area), primeiro.fatorEmissaoNoxN(),
                dividir(nox, area), primeiro.conversaoNoxNParaNo2(), no2HaPonderado, no2Total,
                producao == null || producao.compareTo(BigDecimal.ZERO) <= 0 ? null : dividir(no2Total, producao), escala(area),
                producao == null || producao.compareTo(BigDecimal.ZERO) <= 0 ? null : escala(producao.divide(area, 12, RoundingMode.HALF_UP)),
                List.of(), List.copyOf(alertas));
    }

    private BigDecimal somaAreas(List<AdaptadorNo2Ciclo.Escopo> escopos) {
        return escopos.stream().map(AdaptadorNo2Ciclo.Escopo::areaHa).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal somaProducoes(List<AdaptadorNo2Ciclo.Escopo> escopos) {
        if (escopos.stream().anyMatch(escopo -> escopo.producaoTon() == null)) return null;
        return escopos.stream().map(AdaptadorNo2Ciclo.Escopo::producaoTon).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal dividir(BigDecimal numerador, BigDecimal denominador) {
        return numerador.divide(denominador, 6, RoundingMode.HALF_UP);
    }

    private BigDecimal escala(BigDecimal valor) {
        return valor.setScale(6, RoundingMode.HALF_UP);
    }

    /** A adaptação raiz descreve o Ciclo; cada recorte permanece em sua subexecução. */
    private ObjectNode adaptacaoAgregada(List<ObjectNode> preparacoes,
                                         AdaptadorAmoniaCiclo.Plano plano,
                                         ObjectNode primeira) {
        boolean unicoConsolidado = plano.recortes().size() == 1 && plano.recortes().get(0).talhaoId() == null;
        if (unicoConsolidado || primeira == null) return primeira;
        ObjectNode agregado = primeira.deepCopy();
        BigDecimal area = plano.consolidado().areaHa();
        BigDecimal producao = plano.consolidado().producaoTon();
        agregado.put("motor", "NO2").put("escopo", "CICLO_AGREGADO").putNull("talhaoId").put("areaHa", area);
        if (producao == null) agregado.putNull("producaoTon");
        else agregado.put("producaoTon", producao);
        if (producao == null || area == null || area.signum() <= 0) agregado.putNull("produtividadeTonHa");
        else agregado.put("produtividadeTonHa", producao.divide(area, 12, RoundingMode.HALF_UP));
        agregado.put("entradaDisponivelPorEscopo", true);
        agregado.remove("entrada");
        ArrayNode origens = json.createArrayNode();
        for (ObjectNode preparacao : preparacoes) {
            if (preparacao.path("origensAplicacoes").isArray()) origens.addAll((ArrayNode) preparacao.path("origensAplicacoes"));
        }
        agregado.set("origensAplicacoes", origens);
        ArrayNode dependencias = json.createArrayNode();
        if (primeira.path("dependencias").isArray()) {
            for (JsonNode dependencia : primeira.path("dependencias")) {
                ObjectNode copia = dependencia.deepCopy();
                copia.put("escopo", "CICLO_AGREGADO");
                dependencias.add(copia);
            }
        }
        agregado.set("dependencias", dependencias);
        return agregado;
    }
}
