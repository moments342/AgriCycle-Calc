package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.MensagemCalculo;

import com.agricycle.p03.emissoes.amonia.AmoniaComponentes;
import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.emissoes.n2oar.MotorN2OAr;
import com.agricycle.p03.emissoes.n2oar.N2OArResultado;
import com.agricycle.p03.emissoes.nitrateleaching.MotorNitrateLeaching;
import com.agricycle.p03.emissoes.nitrateleaching.NitrateLeachingResultado;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Executa Nitrate Leaching e N2O Ar por escopo canônico do Ciclo.
 *
 * <p>Nitrate é uma decisão independente: a tentativa de Amônia só é lida
 * quando N2O é preparado. N2O exige Amônia e Nitrate válidos e mantém a base
 * anual do modelo; não há conversão para dias do Ciclo.</p>
 */
@Component
class ExecucaoNitrogenioCiclo {
    private final AdaptadorNitrogenioCiclo adaptador;
    private final MotorNitrateLeaching motorNitrate;
    private final MotorN2OAr motorN2o;
    private final ObjectMapper json;

    ExecucaoNitrogenioCiclo(AdaptadorNitrogenioCiclo adaptador, MotorNitrateLeaching motorNitrate,
                            MotorN2OAr motorN2o, ObjectMapper json) {
        this.adaptador = adaptador;
        this.motorNitrate = motorNitrate;
        this.motorN2o = motorN2o;
        this.json = json;
    }

    record MotorExecucao(String motor, String versaoMotor, ObjectNode adaptacao,
                         ArrayNode dependencias, List<ObjectNode> subexecucoes,
                         Object resultado, String erro, boolean invocacaoReal) {
        MotorExecucao(String motor, String versaoMotor, ObjectNode adaptacao,
                      ArrayNode dependencias, List<ObjectNode> subexecucoes,
                      Object resultado, String erro) {
            this(motor, versaoMotor, adaptacao, dependencias, subexecucoes, resultado, erro, resultado != null);
        }
    }

    record Resultado(MotorExecucao nitrate, MotorExecucao n2o) {
    }

    record SnapshotIds(Map<String, UUID> nitrate, Map<String, UUID> amonia) {
        static SnapshotIds vazios() {
            return new SnapshotIds(Map.of(), Map.of());
        }
    }

    private record NitrateRun(AdaptadorNitrogenioCiclo.Escopo escopo,
                              AdaptadorNitrogenioCiclo.PreparacaoNitrate preparacao,
                              NitrateLeachingResultado resultado, String erro, boolean invocacaoReal) {
    }

    private record N2oRun(AdaptadorNitrogenioCiclo.Escopo escopo,
                          AdaptadorNitrogenioCiclo.PreparacaoN2O preparacao,
                          N2OArResultado resultado, String erro, boolean invocacaoReal) {
    }

    Resultado executar(AdaptadorNitrogenioCiclo.Plano plano, ExecucaoAmoniaCiclo.Tentativa amonia,
                       SnapshotIds snapshotIds) {
        return executar(plano, amonia, snapshotIds, null, true);
    }

    Resultado executar(AdaptadorNitrogenioCiclo.Plano plano, ExecucaoAmoniaCiclo.Tentativa amonia,
                       SnapshotIds snapshotIds, com.fasterxml.jackson.databind.JsonNode nitrateAtual, boolean calcularN2o) {
        if (plano == null) {
            MotorExecucao erro = erroNitrate("Ainda faltam dados para preparar os cálculos de nitrogênio. Confira as pendências do Ciclo.");
            return new Resultado(erro, erroN2o("Ainda faltam dados de nitrogênio para calcular N2O. Confira as pendências do Ciclo antes de recalcular."));
        }
        SnapshotIds ids = snapshotIds == null ? SnapshotIds.vazios() : snapshotIds;
        List<NitrateRun> nitrateRuns = nitrateAtual == null ? executarNitrateRuns(plano) : restaurarNitrate(plano, nitrateAtual);
        MotorExecucao nitrate = projetarNitrate(nitrateRuns);
        MotorExecucao n2o;
        if (!calcularN2o) {
            n2o = erroN2o("Avaliação atual preservada, sem nova execução.");
        } else if (nitrateRuns.stream().anyMatch(run -> run.resultado() == null)) {
            n2o = erroN2o("O cálculo de N2O depende de resultados válidos de lixiviação de nitrato em toda a área. Resolva as pendências desse cálculo antes de recalcular.");
        } else if (amonia == null || amonia.resultado() == null) {
            String detalhe = amonia == null || amonia.erro() == null ? "resultado de Amônia indisponível" : amonia.erro();
            n2o = erroN2o("O cálculo de N2O precisa de um resultado válido de Amônia. Confira o motivo: " + detalhe);
        } else {
            n2o = executarN2o(plano, nitrateRuns, amonia, ids);
        }
        return new Resultado(nitrate, n2o);
    }

    private List<NitrateRun> restaurarNitrate(AdaptadorNitrogenioCiclo.Plano plano, com.fasterxml.jackson.databind.JsonNode snapshot) {
        List<NitrateRun> runs = new ArrayList<>();
        for (var escopo : plano.escopos()) {
            com.fasterxml.jackson.databind.JsonNode resultado = null;
            for (var sub : snapshot.path("subexecucoes"))
                if (Objects.equals(sub.path("talhaoId").asText(null), escopo.talhaoId() == null ? null : escopo.talhaoId().toString())) resultado = sub.path("resultado");
            if (resultado == null || resultado.isMissingNode()) throw new IllegalStateException("Snapshot de Nitrate sem o recorte necessário.");
            runs.add(new NitrateRun(escopo, adaptador.prepararNitrate(plano, escopo), json.convertValue(resultado, NitrateLeachingResultado.class), null, false));
        }
        return List.copyOf(runs);
    }

    private List<NitrateRun> executarNitrateRuns(AdaptadorNitrogenioCiclo.Plano plano) {
        List<NitrateRun> runs = new ArrayList<>();
        for (AdaptadorNitrogenioCiclo.Escopo escopo : plano.escopos()) {
            AdaptadorNitrogenioCiclo.PreparacaoNitrate preparacao = null;
            NitrateLeachingResultado resultado = null;
            String erro = null;
            boolean invocacaoReal = false;
            try {
                preparacao = adaptador.prepararNitrate(plano, escopo);
                BigDecimal produtividade = produtividade(escopo);
                invocacaoReal = true;
                resultado = motorNitrate.calcular(preparacao.entrada(), escopo.areaHa(), produtividade);
                if (resultado.nitratoLixiviadoDiretoKgNo3HaAno().signum() < 0
                        || resultado.nitratoTotalTecnicoKgNo3HaAno().signum() < 0)
                    throw new IllegalArgumentException("A lixiviação de nitrato resultou em quantidade negativa e ficou fora dos totais. Confira os dados de água, solo e nitrogênio antes de recalcular.");
            } catch (ApiException | IllegalArgumentException | ArithmeticException ex) {
                resultado = null;
                erro = mensagem(ex);
            }
            runs.add(new NitrateRun(escopo, preparacao, resultado, erro, invocacaoReal));
        }
        return List.copyOf(runs);
    }

    private MotorExecucao projetarNitrate(List<NitrateRun> runs) {
        ArrayNode dependencias = json.createArrayNode();
        List<ObjectNode> subexecucoes = new ArrayList<>();
        ObjectNode primeiraAdaptacao = null;
        String erro = null;
        for (NitrateRun run : runs) {
            if (primeiraAdaptacao == null && run.preparacao() != null) primeiraAdaptacao = run.preparacao().adaptacao();
            if (run.preparacao() != null) dependencias = run.preparacao().dependencias();
            if (erro == null) erro = run.erro();
            subexecucoes.add(subexecucao(run.escopo(), run.preparacao() == null ? null : run.preparacao().adaptacao(), run.resultado(), run.erro()));
        }
        if (runs.isEmpty()) return erroNitrate("Nenhum escopo foi preparado para Nitrate Leaching.");
        if (runs.stream().anyMatch(run -> run.resultado() == null))
            return new MotorExecucao("NITRATE_LEACHING", MotorNitrateLeaching.VERSAO, primeiraAdaptacao,
                    dependencias, List.copyOf(subexecucoes), null,
                    erro == null ? "Não foi possível calcular a lixiviação de nitrato em toda a área necessária. Confira as pendências de cada Talhão ou do Ciclo." : erro,
                    runs.stream().anyMatch(NitrateRun::invocacaoReal));
        NitrateLeachingResultado resultado = agregarNitrate(runs);
        ObjectNode adaptacaoAgregada = adaptacaoAgregada(runs.stream().map(r -> r.preparacao().adaptacao()).toList());
        return new MotorExecucao("NITRATE_LEACHING", MotorNitrateLeaching.VERSAO, adaptacaoAgregada,
                dependencias, List.copyOf(subexecucoes), resultado, null);
    }

    private MotorExecucao executarN2o(AdaptadorNitrogenioCiclo.Plano plano, List<NitrateRun> nitrateRuns,
                                      ExecucaoAmoniaCiclo.Tentativa amonia, SnapshotIds ids) {
        List<N2oRun> runs = new ArrayList<>();
        for (NitrateRun nitrateRun : nitrateRuns) {
            AdaptadorNitrogenioCiclo.PreparacaoN2O preparacao = null;
            N2OArResultado resultado = null;
            String erro = null;
            boolean invocacaoReal = false;
            try {
                AmoniaResultado amoniaEscopo = amoniaDoEscopo(plano, nitrateRun.escopo(), amonia);
                if (amoniaEscopo == null) throw new IllegalArgumentException("resultado de Amônia ausente no mesmo escopo.");
                UUID nitrateSnapshot = id(ids.nitrate(), nitrateRun.escopo());
                UUID amoniaSnapshot = id(ids.amonia(), nitrateRun.escopo());
                preparacao = adaptador.prepararN2O(plano, nitrateRun.escopo(), nitrateRun.resultado(),
                        amoniaEscopo, nitrateSnapshot, amoniaSnapshot);
                invocacaoReal = true;
                resultado = motorN2o.calcular(preparacao.entrada(), nitrateRun.escopo().areaHa(), produtividade(nitrateRun.escopo()));
                if (resultado.n2oTotalKg().signum() < 0)
                    throw new IllegalArgumentException("O cálculo de N2O resultou em quantidade negativa e ficou fora dos totais. Confira as entradas de nitrogênio e os resultados de Amônia e nitrato antes de recalcular.");
            } catch (ApiException | IllegalArgumentException | ArithmeticException ex) {
                resultado = null;
                erro = mensagem(ex);
            }
            runs.add(new N2oRun(nitrateRun.escopo(), preparacao, resultado, erro, invocacaoReal));
        }

        ArrayNode dependencias = json.createArrayNode();
        List<ObjectNode> subexecucoes = new ArrayList<>();
        ObjectNode primeiraAdaptacao = null;
        String erro = null;
        for (N2oRun run : runs) {
            if (primeiraAdaptacao == null && run.preparacao() != null) primeiraAdaptacao = run.preparacao().adaptacao();
            if (run.preparacao() != null) dependencias = run.preparacao().dependencias();
            if (erro == null) erro = run.erro();
            subexecucoes.add(subexecucao(run.escopo(), run.preparacao() == null ? null : run.preparacao().adaptacao(), run.resultado(), run.erro()));
        }
        if (runs.stream().anyMatch(run -> run.resultado() == null))
            return new MotorExecucao("N2O_AR", MotorN2OAr.VERSAO, primeiraAdaptacao,
                    dependencias, List.copyOf(subexecucoes), null,
                    erro == null ? "Não foi possível calcular N2O em toda a área necessária. Confira as pendências de cada Talhão ou do Ciclo." : erro,
                    runs.stream().anyMatch(N2oRun::invocacaoReal));
        N2OArResultado resultado = agregarN2o(runs);
        ObjectNode adaptacaoAgregada = adaptacaoAgregada(runs.stream().map(r -> r.preparacao().adaptacao()).toList());
        return new MotorExecucao("N2O_AR", MotorN2OAr.VERSAO, adaptacaoAgregada,
                dependencias, List.copyOf(subexecucoes), resultado, null);
    }

    private ObjectNode subexecucao(AdaptadorNitrogenioCiclo.Escopo escopo, ObjectNode adaptacao, Object resultado, String erro) {
        var sub = json.createObjectNode().put("talhaoId", escopo.talhaoId() == null ? null : escopo.talhaoId().toString())
                .put("situacao", resultado == null ? "COM_ERRO" : "ATUAL");
        if (resultado == null) sub.put("erro", erro);
        else sub.set("resultado", json.valueToTree(resultado));
        if (adaptacao != null) sub.set("adaptacao", adaptacao.deepCopy());
        return sub;
    }

    private AmoniaResultado amoniaDoEscopo(AdaptadorNitrogenioCiclo.Plano plano,
                                            AdaptadorNitrogenioCiclo.Escopo escopo,
                                            ExecucaoAmoniaCiclo.Tentativa tentativa) {
        List<ExecucaoAmoniaCiclo.Subexecucao> correspondentes = tentativa.subexecucoes().stream()
                .filter(s -> Objects.equals(s.talhaoId(), escopo.talhaoId()))
                .toList();
        if (correspondentes.isEmpty()) {
            return plano.escopos().size() == 1 ? tentativa.resultado() : null;
        }
        if (correspondentes.stream().anyMatch(s -> s.resultado() == null)) return null;
        if (correspondentes.size() == 1) return correspondentes.get(0).resultado();
        BigDecimal area = escopo.areaHa();
        BigDecimal mineral = BigDecimal.ZERO, manure = BigDecimal.ZERO, vin = BigDecimal.ZERO, total = BigDecimal.ZERO;
        LinkedHashSet<String> alertas = new LinkedHashSet<>();
        for (var sub : correspondentes) {
            BigDecimal areaSub = sub.adaptacao().areaHa();
            mineral = mineral.add(sub.resultado().componentes().fertilizantesMineraisKgNh3Ha().multiply(areaSub));
            manure = manure.add(sub.resultado().componentes().manureKgNh3Ha().multiply(areaSub));
            vin = vin.add(sub.resultado().componentes().vinhacaKgNh3Ha().multiply(areaSub));
            total = total.add(sub.resultado().totalKgNh3Talhao());
            alertas.addAll(sub.resultado().alertas());
        }
        BigDecimal totalHa = dividir(total, area);
        BigDecimal porTon = escopo.producaoTon() == null ? null : dividir(total, escopo.producaoTon());
        return new AmoniaResultado(
                correspondentes.get(0).resultado().versaoMotor(),
                new AmoniaComponentes(dividir(mineral, area), dividir(vin, area), dividir(manure, area)),
                totalHa, total, porTon, List.of(), List.copyOf(alertas));
    }

    private ObjectNode adaptacaoAgregada(List<ObjectNode> adaptacoes) {
        if (adaptacoes.size() == 1) return adaptacoes.get(0);
        BigDecimal area = BigDecimal.ZERO, producao = BigDecimal.ZERO;
        ArrayNode aplicacoes = json.createArrayNode(), ambientais = json.createArrayNode();
        for (var adaptacao : adaptacoes) {
            area = area.add(adaptacao.path("areaHa").decimalValue());
            producao = producao.add(adaptacao.path("producaoTon").decimalValue());
            adaptacao.path("origensAplicacoes").forEach(o -> aplicacoes.add(o.deepCopy()));
            adaptacao.path("origensAmbientais").forEach(o -> ambientais.add(o.deepCopy()));
        }
        ObjectNode agregado = adaptacoes.get(0).deepCopy();
        agregado.put("escopo", "CICLO_AGREGADO").putNull("talhaoId").put("areaHa", area)
                .put("producaoTon", producao).put("produtividadeTonHa", producao.divide(area, 12, RoundingMode.HALF_UP))
                .put("entradaDisponivelPorEscopo", true);
        agregado.remove("entrada");
        agregado.remove("queima");
        agregado.set("origensAplicacoes", aplicacoes);
        agregado.set("origensAmbientais", ambientais);
        return agregado;
    }

    private NitrateLeachingResultado agregarNitrate(List<NitrateRun> runs) {
        if (runs.size() == 1) return runs.get(0).resultado();
        BigDecimal area = BigDecimal.ZERO, producao = BigDecimal.ZERO;
        BigDecimal irrigacao = BigDecimal.ZERO, precipitacao = BigDecimal.ZERO, agua = BigDecimal.ZERO,
                argila = BigDecimal.ZERO, raiz = BigDecimal.ZERO, suprimento = BigDecimal.ZERO, corg = BigDecimal.ZERO,
                corgPct = BigDecimal.ZERO, nOrgSolo = BigDecimal.ZERO, absorvido = BigDecimal.ZERO,
                direto = BigDecimal.ZERO, pastejo = BigDecimal.ZERO, fcr = BigDecimal.ZERO, fsom = BigDecimal.ZERO,
                residuos = BigDecimal.ZERO, totalNo3 = BigDecimal.ZERO, lci = BigDecimal.ZERO;
        String origemSuprimento = null, origemFcr = null;
        LinkedHashSet<String> alertas = new LinkedHashSet<>();
        for (NitrateRun run : runs) {
            NitrateLeachingResultado r = run.resultado();
            BigDecimal a = run.escopo().areaHa();
            area = area.add(a);
            producao = producao.add(run.escopo().producaoTon());
            irrigacao = irrigacao.add(r.irrigacaoMmAno().multiply(a));
            precipitacao = precipitacao.add(r.precipitacaoMmAno().multiply(a));
            agua = agua.add(r.aguaAnualMmAno().multiply(a));
            argila = argila.add(r.teorArgilaPercentual().multiply(a));
            raiz = raiz.add(r.profundidadeRaizM().multiply(a));
            suprimento = suprimento.add(r.suprimentoNitrogenioKgNHa().multiply(a));
            corg = corg.add(r.carbonoOrganicoSolo().multiply(a));
            corgPct = corgPct.add(r.carbonoOrganicoPercentual().multiply(a));
            nOrgSolo = nOrgSolo.add(r.nitrogenioOrganicoSoloKgNHa().multiply(a));
            absorvido = absorvido.add(r.nitrogenioAbsorvidoCulturaKgNHa().multiply(a));
            direto = direto.add(r.nitratoLixiviadoDiretoKgNo3HaAno().multiply(a));
            pastejo = pastejo.add(r.nitrogenioPastejoKgNHa().multiply(a));
            fcr = fcr.add(r.nitrogenioResiduosCulturaKgNHa().multiply(a));
            fsom = fsom.add(r.nitrogenioMineralizadoSoloKgNHa().multiply(a));
            residuos = residuos.add(r.nitratoResiduosSoloKgNo3HaAno().multiply(a));
            totalNo3 = totalNo3.add(r.nitratoTotalTecnicoKgNo3TalhaoAno());
            lci = lci.add(r.nitratoLciKgNo3HaAno().multiply(a));
            origemSuprimento = mesmaOrigem(origemSuprimento, r.origemSuprimentoNitrogenio());
            origemFcr = mesmaOrigem(origemFcr, r.origemNitrogenioResiduosCultura());
            alertas.addAll(r.alertas());
        }
        BigDecimal produtividade = dividir(producao, area);
        return new NitrateLeachingResultado(
                MotorNitrateLeaching.VERSAO,
                dividir(irrigacao, area), dividir(precipitacao, area), dividir(agua, area), dividir(argila, area),
                dividir(raiz, area), dividir(suprimento, area), origemSuprimento == null ? "AGREGADO" : origemSuprimento,
                dividir(corg, area), dividir(corgPct, area), dividir(nOrgSolo, area), dividir(absorvido, area),
                dividir(direto, area), dividir(pastejo, area), dividir(fcr, area), origemFcr == null ? "AGREGADO" : origemFcr,
                dividir(fsom, area), runs.get(0).resultado().fracLeach(), dividir(residuos, area),
                dividir(totalNo3, area), dividir(lci, area), escala(totalNo3), dividir(totalNo3, producao),
                escala(area), escala(produtividade), List.of(), List.copyOf(alertas));
    }

    private N2OArResultado agregarN2o(List<N2oRun> runs) {
        if (runs.size() == 1) return runs.get(0).resultado();
        BigDecimal area = BigDecimal.ZERO, producao = BigDecimal.ZERO;
        BigDecimal fsn = BigDecimal.ZERO, fon = BigDecimal.ZERO, fcr = BigDecimal.ZERO, fsom = BigDecimal.ZERO,
                n2oInsumos = BigDecimal.ZERO, n2oSolo = BigDecimal.ZERO, n2oPastejo = BigDecimal.ZERO,
                n2oDireto = BigDecimal.ZERO, pastejoIndireto = BigDecimal.ZERO, n2oDeposicao = BigDecimal.ZERO,
                n2oLixiviacao = BigDecimal.ZERO, n2oIndireto = BigDecimal.ZERO, n2oTotal = BigDecimal.ZERO;
        BigDecimal fatorSolo = null;
        String origemFcr = null;
        LinkedHashSet<String> alertas = new LinkedHashSet<>();
        for (N2oRun run : runs) {
            area = area.add(run.escopo().areaHa());
            producao = producao.add(run.escopo().producaoTon());
            N2OArResultado r = run.resultado();
            fsn = fsn.add(nz(r.nitrogenioFertilizantesMineraisKgN()));
            fon = fon.add(nz(r.nitrogenioFontesOrganicasKgN()));
            fcr = fcr.add(nz(r.nitrogenioResiduosCulturaKgN()));
            fsom = fsom.add(nz(r.nitrogenioMineralizadoSoloKgN()));
            n2oInsumos = n2oInsumos.add(nz(r.n2oNInsumosKg()));
            n2oSolo = n2oSolo.add(nz(r.n2oNSolosOrganicosKg()));
            n2oPastejo = n2oPastejo.add(nz(r.n2oNPastejoKg()));
            n2oDireto = n2oDireto.add(nz(r.n2oDiretoKg()));
            pastejoIndireto = pastejoIndireto.add(nz(r.nitrogenioPastejoIndiretoKgN()));
            n2oDeposicao = n2oDeposicao.add(nz(r.n2oNDeposicaoAtmosfericaKg()));
            n2oLixiviacao = n2oLixiviacao.add(nz(r.n2oNLixiviacaoEscoamentoKg()));
            n2oIndireto = n2oIndireto.add(nz(r.n2oIndiretoKg()));
            n2oTotal = n2oTotal.add(nz(r.n2oTotalKg()));
            fatorSolo = mesmoFator(fatorSolo, r.fatorEmissaoSoloOrganico());
            origemFcr = mesmaOrigem(origemFcr, r.origemNitrogenioResiduosCultura());
            alertas.addAll(r.alertas());
        }
        // As massas já foram publicadas por escopo. Frações FracGASF/GASM
        // dependem do denominador de cada escopo e não têm soma canônica;
        // mantê-las nulas evita fabricar uma nova base para o diagnóstico.
        alertas.add("As frações de volatilização dos fertilizantes e do esterco podem variar entre áreas. Consulte os detalhes por Talhão; não há uma fração única para o total.");
        return new N2OArResultado(
                MotorN2OAr.VERSAO, escala(fsn), escala(fon), escala(fcr),
                origemFcr == null ? "AGREGADO" : origemFcr, escala(fsom), escala(n2oInsumos), escala(n2oSolo),
                fatorSolo == null ? null : escala(fatorSolo), escala(n2oPastejo), escala(n2oDireto), null, null,
                escala(pastejoIndireto), escala(n2oDeposicao), escala(n2oLixiviacao), escala(n2oIndireto),
                escala(n2oTotal), dividir(n2oTotal, area), dividir(n2oTotal, producao), escala(area),
                escala(dividir(producao, area)), List.of(), List.copyOf(alertas));
    }

    private BigDecimal mesmoFator(BigDecimal atual, BigDecimal novo) {
        if (atual == null) return novo;
        return novo != null && atual.compareTo(novo) == 0 ? atual : null;
    }

    private UUID id(Map<String, UUID> ids, AdaptadorNitrogenioCiclo.Escopo escopo) {
        if (ids == null || ids.isEmpty()) return null;
        UUID porEscopo = ids.get(chave(escopo));
        return porEscopo == null ? ids.get("*") : porEscopo;
    }

    private String chave(AdaptadorNitrogenioCiclo.Escopo escopo) {
        return escopo.talhaoId() == null ? "CONSOLIDADO" : escopo.talhaoId().toString();
    }

    private BigDecimal produtividade(AdaptadorNitrogenioCiclo.Escopo escopo) {
        if (escopo.producaoTon() == null || escopo.producaoTon().signum() <= 0)
            throw new IllegalArgumentException("Produção real positiva é obrigatória para Nitrogênio.");
        return escopo.producaoTon().divide(escopo.areaHa(), 12, RoundingMode.HALF_UP);
    }

    private MotorExecucao erroNitrate(String mensagem) {
        return new MotorExecucao("NITRATE_LEACHING", MotorNitrateLeaching.VERSAO, null,
                json.createArrayNode(), List.of(), null, mensagem, false);
    }

    private MotorExecucao erroN2o(String mensagem) {
        return new MotorExecucao("N2O_AR", MotorN2OAr.VERSAO, null,
                json.createArrayNode(), List.of(), null, mensagem, false);
    }

    private String mensagem(RuntimeException ex) {
        return MensagemCalculo.de(ex);
    }

    private BigDecimal nz(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO : valor;
    }

    private BigDecimal dividir(BigDecimal numerador, BigDecimal denominador) {
        return numerador.divide(denominador, 6, RoundingMode.HALF_UP);
    }

    private BigDecimal escala(BigDecimal valor) {
        return valor.setScale(6, RoundingMode.HALF_UP);
    }

    private String mesmaOrigem(String atual, String nova) {
        if (atual == null) return nova;
        return Objects.equals(atual, nova) ? atual : "AGREGADO";
    }
}
