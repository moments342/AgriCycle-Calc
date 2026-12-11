package com.agricycle.p03.trabalho;

import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.emissoes.amonia.FertilizanteMineralEntrada;
import com.agricycle.p03.emissoes.amonia.VinhacaEntrada;
import com.agricycle.p03.emissoes.no2.EntradaNo2Request;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Adapta as mesmas aplicações usadas por Amônia para o contrato de NO2.
 * O adaptador não aceita N derivado do TAN: para esterco, a composição de N
 * total precisa estar registrada em percentualN no Documento.
 */
@Component
class AdaptadorNo2Ciclo {
    static final String VERSAO = "ciclo-no2-v1";

    private final ObjectMapper json;
    private final AdaptadorNitrogenioCiclo adaptadorNitrogenio;

    AdaptadorNo2Ciclo(ObjectMapper json, AdaptadorNitrogenioCiclo adaptadorNitrogenio) {
        this.json = json;
        this.adaptadorNitrogenio = adaptadorNitrogenio;
    }

    record Escopo(UUID talhaoId, BigDecimal areaHa, BigDecimal producaoTon,
                  List<AdaptadorAmoniaCiclo.Adaptacao> adaptacoes, AmoniaResultado amonia,
                  Map<UUID, DocumentoAgricola.Entrada> entradas) {
    }

    record Preparacao(EntradaNo2Request entrada, ObjectNode adaptacao, ArrayNode origens, ArrayNode dependencias) {
    }

    boolean aplicavel(DocumentoAgricola documento) {
        // O motor NO2 consome as aplicações canônicas e Amônia. Contexto de
        // chuva/solo é requisito de outros motores e não deve desligar NO2
        // em documentos legados que já são calculáveis por Amônia.
        return documento != null;
    }

    List<Escopo> escopos(AdaptadorAmoniaCiclo.Plano plano, ExecucaoAmoniaCiclo.Tentativa tentativa,
                         DocumentoAgricola documento) {
        Map<UUID, DocumentoAgricola.Entrada> entradasDocumento = entradas(documento);
        Map<UUID, List<AdaptadorAmoniaCiclo.RecortePreparado>> porTalhao = new LinkedHashMap<>();
        for (var recorte : plano.recortes()) {
            UUID chave = recorte.talhaoId();
            porTalhao.computeIfAbsent(chave, ignorado -> new ArrayList<>()).add(recorte);
        }
        List<Escopo> escopos = new ArrayList<>();
        for (var grupo : porTalhao.entrySet()) {
            validarEscopo(grupo.getValue());
            List<AdaptadorAmoniaCiclo.Adaptacao> adaptacoes = grupo.getValue().stream()
                    .map(AdaptadorAmoniaCiclo.RecortePreparado::adaptacao).toList();
            List<ExecucaoAmoniaCiclo.Subexecucao> execucoes = tentativa.subexecucoes().stream()
                    .filter(execucao -> corresponde(execucao, grupo.getValue()))
                    .toList();
            if (execucoes.size() != adaptacoes.size() || execucoes.stream().anyMatch(e -> e.resultado() == null)) {
                escopos.add(new Escopo(grupo.getKey(), adaptacoes.get(0).areaHa(), adaptacoes.get(0).producaoTon(),
                        List.copyOf(adaptacoes), null, entradasDocumento));
                continue;
            }
            escopos.add(new Escopo(grupo.getKey(), adaptacoes.get(0).areaHa(), adaptacoes.get(0).producaoTon(),
                    List.copyOf(adaptacoes), agregarAmonia(execucoes, adaptacoes.get(0).areaHa()), entradasDocumento));
        }
        return List.copyOf(escopos);
    }

    private void validarEscopo(List<AdaptadorAmoniaCiclo.RecortePreparado> recortes) {
        if (recortes.isEmpty()) throw new IllegalArgumentException("Escopo de NO2 sem recortes.");
        var primeiro = recortes.get(0).adaptacao();
        for (var recorte : recortes) {
            var adaptacao = recorte.adaptacao();
            if (adaptacao.areaHa() == null || adaptacao.areaHa().compareTo(primeiro.areaHa()) != 0)
                throw new IllegalArgumentException("A mesma área tem valores diferentes nas etapas. Confira a área do Ciclo e dos Talhões antes de calcular NO2.");
            if (primeiro.producaoTon() != null && adaptacao.producaoTon() != null
                    && adaptacao.producaoTon().compareTo(primeiro.producaoTon()) != 0)
                throw new IllegalArgumentException("A produção da mesma área está diferente entre as etapas. Confira a produção do Ciclo e dos Talhões antes de calcular NO2.");
        }
    }

    /** Mantém a entrada agrícola completa para obter N total do esterco. */
    private Map<UUID, DocumentoAgricola.Entrada> entradas(DocumentoAgricola documento) {
        Map<UUID, DocumentoAgricola.Entrada> entradas = new LinkedHashMap<>();
        if (documento == null || documento.etapas() == null) return entradas;
        for (DocumentoAgricola.Etapa etapa : documento.etapas()) {
            adicionar(entradas, etapa.entradas());
            if (etapa.recortes() != null) for (DocumentoAgricola.RecorteEtapa recorte : etapa.recortes()) adicionar(entradas, recorte.entradas());
        }
        return Map.copyOf(entradas);
    }

    private void adicionar(Map<UUID, DocumentoAgricola.Entrada> destino, List<DocumentoAgricola.Entrada> entradas) {
        if (entradas != null) for (DocumentoAgricola.Entrada entrada : entradas) if (entrada != null && entrada.id() != null) destino.put(entrada.id(), entrada);
    }

    Preparacao preparar(Escopo escopo) {
        BigDecimal mineral = BigDecimal.ZERO;
        BigDecimal manure = BigDecimal.ZERO;
        BigDecimal vinTotal = BigDecimal.ZERO;
        BigDecimal vinVolume = BigDecimal.ZERO;
        BigDecimal vinTeor = null;
        int vinCount = 0;
        Map<String, BigDecimal> organicos = new LinkedHashMap<>();
        ArrayNode origens = json.createArrayNode();
        for (var adaptacao : escopo.adaptacoes()) {
            int mineralIndex = 0;
            int vinIndex = 0;
            for (FertilizanteMineralEntrada entrada : adaptacao.entrada().fertilizantesMinerais()) {
                var origem = origemAplicacao(adaptacao.aplicacoes(), "MINERAL", mineralIndex++);
                var canonica = normalizar(adaptacao, origem, escopo);
                BigDecimal doseKgHa = canonica.doseKgHa();
                BigDecimal percentual = canonica.percentualN();
                BigDecimal nitrogenio = canonica.nitrogenioTotalKgNHa();
                mineral = mineral.add(nitrogenio);
                origens.add(origemMineral(canonica, doseKgHa, percentual, origem));
            }
            for (VinhacaEntrada entrada : adaptacao.entrada().vinhacas()) {
                var origem = origemAplicacao(adaptacao.aplicacoes(), "VINHACA", vinIndex++);
                var canonica = normalizar(adaptacao, origem, escopo);
                BigDecimal volume = canonica.volumeM3Ha();
                BigDecimal teor = volume == null || volume.signum() == 0 ? null
                        : canonica.nitrogenioTotalKgNHa().divide(volume, 12, RoundingMode.HALF_UP);
                vinVolume = vinVolume.add(volume);
                vinTotal = vinTotal.add(canonica.nitrogenioTotalKgNHa());
                vinCount++;
                if (vinTeor == null) vinTeor = teor;
                else if (teor == null || vinTeor == null || vinTeor.compareTo(teor) != 0) vinTeor = null;
                origens.add(origemVinhaca(canonica, volume, teor, origem));
            }
            if (adaptacao.aplicacoes() != null) {
                for (var origem : adaptacao.aplicacoes()) {
                    if ("VINHACA".equals(origem.tipo()) || "MINERAL".equals(origem.tipo())) continue;
                    if (!"ESTERCO".equals(origem.tipo()) && !AdaptadorAmoniaCiclo.ORIGEM_N_TOTAL.equals(origem.tipo())) {
                        origens.add(json.valueToTree(origem));
                        continue;
                    }
                    var canonica = normalizar(adaptacao, origem, escopo);
                    BigDecimal n = canonica.nitrogenioTotalKgNHa();
                    organicos.merge(canonica.mapeamento(), n, BigDecimal::add);
                    if (canonica.tipoEntrada() == DocumentoAgricola.TipoEntrada.TORTA_FILTRO)
                        origens.add(json.valueToTree(canonica));
                    else {
                        manure = manure.add(n);
                        origens.add(origemManure(canonica, n, origem));
                    }
                }
            }
        }
        EntradaNo2Request entrada = new EntradaNo2Request(
                escala(mineral),
                escala(organicos.get("cattleLiquidManureKgNHa")),
                escala(organicos.get("cattleSlurryKgNHa")),
                escala(organicos.get("cattleStapleManureKgNHa")),
                escala(organicos.get("cattleLooseHousingManureKgNHa")),
                escala(organicos.get("layingHenLitterKgNHa")),
                escala(organicos.get("broilerLitterKgNHa")),
                escala(organicos.get("layingHenManureKgNHa")),
                escala(organicos.get("pigLiquidManureKgNHa")),
                escala(organicos.get("pigSolidManureKgNHa")),
                escala(organicos.get("pulletLitterKgNHa")),
                escala(organicos.get("filterCakeKgNHa")),
                vinCount == 1 ? null : escala(vinTotal),
                vinCount == 1 ? escala(vinVolume) : null,
                vinCount == 1 ? escala(vinTeor) : null,
                escalar(escopo.amonia() == null ? null : escopo.amonia().componentes().fertilizantesMineraisKgNh3Ha()),
                escalar(escopo.amonia() == null ? null : escopo.amonia().componentes().manureKgNh3Ha()),
                escalar(escopo.amonia() == null ? null : escopo.amonia().componentes().vinhacaKgNh3Ha())
        );
        ObjectNode adaptacao = json.createObjectNode()
                .put("areaHa", escopo.areaHa())
                .put("producaoTon", escopo.producaoTon())
                .put("versaoAdaptador", VERSAO);
        adaptacao.set("entrada", json.valueToTree(entrada));
        adaptacao.set("origensAplicacoes", origens);
        ArrayNode dependencias = json.createArrayNode();
        if (escopo.amonia() != null) {
            dependencias.addObject()
                    .put("motor", "AMONIA")
                    .put("versaoMotor", escopo.amonia().versaoMotor())
                    .put("unidade", "kg NH3/ha")
                    .put("escopo", escopo.talhaoId() == null ? "CONSOLIDADO" : "TALHAO")
                    .put("campos", "componentes.fertilizantesMineraisKgNh3Ha,componentes.manureKgNh3Ha,componentes.vinhacaKgNh3Ha");
        }
        adaptacao.set("dependencias", dependencias);
        return new Preparacao(entrada, adaptacao, origens, dependencias);
    }

    private boolean corresponde(ExecucaoAmoniaCiclo.Subexecucao execucao,
                                List<AdaptadorAmoniaCiclo.RecortePreparado> recortes) {
        return recortes.stream().anyMatch(recorte -> java.util.Objects.equals(recorte.etapaId(), execucao.etapaId())
                && java.util.Objects.equals(recorte.talhaoId(), execucao.talhaoId()));
    }

    private AmoniaResultado agregarAmonia(List<ExecucaoAmoniaCiclo.Subexecucao> execucoes, BigDecimal area) {
        if (execucoes.size() == 1) return execucoes.get(0).resultado();
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal mineral = BigDecimal.ZERO;
        BigDecimal manure = BigDecimal.ZERO;
        BigDecimal vin = BigDecimal.ZERO;
        LinkedHashSet<String> alertas = new LinkedHashSet<>();
        for (var execucao : execucoes) {
            var resultado = execucao.resultado();
            BigDecimal areaExecucao = execucao.adaptacao().areaHa();
            total = total.add(resultado.totalKgNh3Talhao());
            mineral = mineral.add(resultado.componentes().fertilizantesMineraisKgNh3Ha().multiply(areaExecucao));
            manure = manure.add(resultado.componentes().manureKgNh3Ha().multiply(areaExecucao));
            vin = vin.add(resultado.componentes().vinhacaKgNh3Ha().multiply(areaExecucao));
            alertas.addAll(resultado.alertas());
        }
        return new AmoniaResultado(
                execucoes.get(0).resultado().versaoMotor(),
                new com.agricycle.p03.emissoes.amonia.AmoniaComponentes(
                        dividir(mineral, area), dividir(vin, area), dividir(manure, area)),
                dividir(total, area), total, null, List.of(), List.copyOf(alertas));
    }

    private ObjectNode origemMineral(AdaptadorNitrogenioCiclo.Aplicacao canonica, BigDecimal dose, BigDecimal percentual,
                                     AdaptadorAmoniaCiclo.OrigemAplicacao origem) {
        ObjectNode resultado = origem == null ? json.createObjectNode() : json.valueToTree(origem);
        String fonte = resultado.path("fonte").asText("");
        resultado.put("produto", canonica.produto()).put("tipo", "MINERAL")
                .put("doseKgHa", dose).put("percentualN", percentual).put("unidadeN", "kg N/ha")
                .put("fonte", fonte.isBlank() ? canonica.fonteN() : fonte)
                .put("fonteComposicao", canonica.fonteComposicao())
                .put("conversao", canonica.mapeamento());
        resultado.putObject("valores").put("doseKgHa", dose).put("percentualN", percentual)
                .put("nitrogenioKgNHa", canonica.nitrogenioTotalKgNHa());
        return resultado;
    }

    private ObjectNode origemVinhaca(AdaptadorNitrogenioCiclo.Aplicacao canonica, BigDecimal volume, BigDecimal teor,
                                     AdaptadorAmoniaCiclo.OrigemAplicacao origem) {
        ObjectNode resultado = origem == null ? json.createObjectNode() : json.valueToTree(origem);
        String fonte = resultado.path("fonte").asText("");
        resultado.put("tipo", "VINHACA").put("produto", canonica.produto()).put("volumeM3Ha", volume)
                .put("nitrogenioTotalKgNM3", teor).put("unidadeN", "kg N/ha")
                .put("fonte", fonte.isBlank() ? canonica.fonteN() : fonte)
                .put("fonteTeorN", canonica.fonteComposicao()).put("conversao", canonica.mapeamento());
        resultado.putObject("valores").put("volumeM3Ha", volume).put("nitrogenioTotalKgNM3", teor)
                .put("nitrogenioKgNHa", canonica.nitrogenioTotalKgNHa());
        return resultado;
    }

    private ObjectNode origemManure(AdaptadorNitrogenioCiclo.Aplicacao canonica, BigDecimal nitrogenio,
                                    AdaptadorAmoniaCiclo.OrigemAplicacao origem) {
        ObjectNode resultado = origem == null ? json.createObjectNode() : json.valueToTree(origem);
        resultado.put("tipo", "ESTERCO").put("produto", canonica.produto()).put("grupoAnimal", canonica.grupoAnimal().name())
                .put("tipoManure", canonica.tipoManure().name()).put("nitrogenioTotalKgNHa", nitrogenio)
                .put("unidadeN", "kg N/ha").put("fonte", canonica.fonteN())
                .put("fonteComposicao", canonica.fonteComposicao()).put("conversao", canonica.mapeamento());
        // A origem do mesmo lançamento em Amônia descreve TAN; não a carregue
        // para a entrada de NO2, que exige N total da composição do Documento.
        resultado.remove("origemComposicao");
        resultado.remove("origemTeorN");
        resultado.remove("unidadeTeorN");
        resultado.putObject("valores").put("nitrogenioTotalKgNHa", nitrogenio)
                .put("unidade", "kg N/ha").put("grupoAnimal", canonica.grupoAnimal().name())
                .put("tipoManure", canonica.tipoManure().name());
        return resultado;
    }

    private AdaptadorAmoniaCiclo.OrigemAplicacao origemAplicacao(
            List<AdaptadorAmoniaCiclo.OrigemAplicacao> aplicacoes, String tipo, int indice) {
        if (aplicacoes == null || indice < 0) return null;
        return aplicacoes.stream().filter(item -> tipo.equals(item.tipo())).skip(indice).findFirst().orElse(null);
    }

    private AdaptadorNitrogenioCiclo.Aplicacao normalizar(AdaptadorAmoniaCiclo.Adaptacao adaptacao,
                                                          AdaptadorAmoniaCiclo.OrigemAplicacao origem,
                                                          Escopo escopo) {
        if (origem == null || origem.entradaId() == null)
            throw new IllegalArgumentException("Não encontramos a aplicação agrícola necessária para calcular NO2. Confira as aplicações do Ciclo antes de recalcular.");
        DocumentoAgricola.Entrada entrada = escopo.entradas().get(origem.entradaId());
        if (entrada == null)
            throw new IllegalArgumentException("Não encontramos a aplicação agrícola usada no cálculo de NO₂. Confira as aplicações e atualize o resultado de Amônia.");
        return adaptadorNitrogenio.normalizar(entrada, origem.etapaId(), adaptacao.catalogo());
    }

    private BigDecimal escala(BigDecimal valor) {
        return valor == null ? null : valor.setScale(6, RoundingMode.HALF_UP);
    }

    private BigDecimal escalar(BigDecimal valor) {
        return escala(valor);
    }

    private BigDecimal dividir(BigDecimal numerador, BigDecimal denominador) {
        return numerador.divide(denominador, 6, RoundingMode.HALF_UP);
    }
}
