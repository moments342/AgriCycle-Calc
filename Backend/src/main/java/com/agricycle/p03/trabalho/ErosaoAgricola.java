package com.agricycle.p03.trabalho;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;

/** Uma única fonte editável de erosão por Ciclo, compartilhada por fósforo e metais. */
@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
public record ErosaoAgricola(ModoFonte modo, Dados consolidada, List<Recorte> recortes) {
    public record Recorte(UUID talhaoId, Dados dados) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Dados(Medida soloErodidoMedidoKgHaAno, Medida kErodibilidade, Medida lsDeclividade,
                        Medida c1FatorCultura, Medida c2FatorPreparoSolo, Medida fatorPraticaConservacionista,
                        Medida rErosividade, Medida teorFosforoTopsoilKgPKgSolo, Medida fatorEnriquecimentoFosforo,
                        Medida fracaoSoloErodidoChegaRio, Medida fatorAcumulacaoMetais, Medida fatorErosaoMetais,
                        Map<String, String> origens, Boolean fatoresRegionaisConfirmados, PersonalizacaoFatores personalizacao, List<String> camposNecessarios,
                        Map<String, Medida> dadosNecessarios) {
        public Dados(Medida solo, Medida k, Medida ls, Medida c1, Medida c2, Medida pratica, Medida r,
                     Medida teor, Medida enriquecimento, Medida rio, Medida acumulacao, Medida erosao,
                     Map<String, String> origens, Boolean confirmados) {
            this(solo, k, ls, c1, c2, pratica, r, teor, enriquecimento, rio, acumulacao, erosao, origens, confirmados, null, null, null);
        }
        boolean usa(String campo, Medida medida) {
            if (personalizacao == null || personalizacao.camposConvertidos() != null && !personalizacao.camposConvertidos().contains(campo)) return medida != null;
            return personalizacao.ativo() && personalizacao.campos().contains(campo);
        }
    }
    static final List<String> CAMPOS = List.of("soloErodidoMedidoKgHaAno", "kErodibilidade", "lsDeclividade", "c1FatorCultura", "c2FatorPreparoSolo", "fatorPraticaConservacionista", "rErosividade", "teorFosforoTopsoilKgPKgSolo", "fatorEnriquecimentoFosforo", "fracaoSoloErodidoChegaRio", "fatorAcumulacaoMetais", "fatorErosaoMetais");

    static Dados automaticos() { return new Dados(null, null, null, null, null, null, null, null, null, null, null, null, null, null); }

    static void migrar(com.fasterxml.jackson.databind.JsonNode erosao) {
        if (erosao.path("consolidada").isObject()) migrarDados((com.fasterxml.jackson.databind.node.ObjectNode) erosao.path("consolidada"));
        erosao.path("recortes").forEach(r -> { if (r.path("dados").isObject()) migrarDados((com.fasterxml.jackson.databind.node.ObjectNode) r.path("dados")); });
    }
    private static void migrarDados(com.fasterxml.jackson.databind.node.ObjectNode dados) {
        boolean vazioIniciado = dados.isEmpty();
        boolean tinhaControle = dados.hasNonNull("personalizacao");
        var controle = tinhaControle ? (com.fasterxml.jackson.databind.node.ObjectNode) dados.path("personalizacao") : dados.putObject("personalizacao").put("ativo", false);
        var selecionados = new java.util.LinkedHashSet<String>(); controle.path("campos").forEach(c -> selecionados.add(c.asText()));
        var convertidos = new java.util.LinkedHashSet<String>(); controle.path("camposConvertidos").forEach(c -> convertidos.add(c.asText()));
        boolean marcadorImplicito = tinhaControle && !controle.hasNonNull("camposConvertidos");
        for (String campo : CAMPOS) {
            if (!marcadorImplicito && !convertidos.contains(campo) && (dados.has(campo) || vazioIniciado && FatoresErosao.MEDICAO.equals(campo))) selecionados.add(campo);
            convertidos.add(campo);
        }
        if (!tinhaControle && !selecionados.isEmpty()) controle.put("ativo", true);
        var campos = controle.putArray("campos"); selecionados.forEach(campos::add);
        var marcadores = controle.putArray("camposConvertidos"); convertidos.forEach(marcadores::add);
        if (!dados.hasNonNull("dadosNecessarios")) {
            var necessarios = dados.putObject("dadosNecessarios");
            // O contrato anterior compartilhava o número com o ajuste. Preserva as duas leituras existentes.
            dados.path("camposNecessarios").forEach(c -> {
                if (FatoresErosao.CAMPOS.stream().anyMatch(campo -> campo.regional() != null && campo.nome().equals(c.asText())) && dados.has(c.asText()))
                    necessarios.set(c.asText(), dados.path(c.asText()).deepCopy());
            });
        }
    }

    boolean temPersonalizacao() { return consolidada != null && consolidada.personalizacao() != null || recortes.stream().anyMatch(r -> r.dados() != null && r.dados().personalizacao() != null); }
    boolean temDadosNecessarios() { return consolidada != null && consolidada.dadosNecessarios() != null || recortes.stream().anyMatch(r -> r.dados() != null && r.dados().dadosNecessarios() != null); }

    boolean perdeControle(ErosaoAgricola proxima) {
        if (proxima == null) return temDadosNecessarios();
        if (modo != proxima.modo()) return false;
        if (modo == ModoFonte.CONSOLIDADA) return perdeu(consolidada, proxima.consolidada());
        return recortes.stream().anyMatch(r -> proxima.recortes().stream().anyMatch(n -> r.talhaoId().equals(n.talhaoId()) && perdeu(r.dados(), n.dados())));
    }
    private static boolean perdeu(Dados antes, Dados depois) {
        if (antes != null && antes.dadosNecessarios() != null && (depois == null || depois.dadosNecessarios() == null
                || !depois.dadosNecessarios().keySet().containsAll(antes.dadosNecessarios().keySet()))) return true;
        return antes != null && antes.personalizacao() != null && depois != null && (depois.personalizacao() == null
                || depois.personalizacao().camposConvertidos() == null
                || antes.personalizacao().camposConvertidos() != null && !depois.personalizacao().camposConvertidos().containsAll(antes.personalizacao().camposConvertidos()));
    }

    void validarEstrutura() {
        exigir(modo != null && recortes != null && recortes.size() <= 1000, "Confira a forma de informar a erosão e os Talhões selecionados. O limite é de 1000 Talhões.");
        exigir(modo == ModoFonte.CONSOLIDADA ? recortes.isEmpty() : consolidada == null,
                "Escolha uma única forma de informar a erosão: para o Ciclo inteiro ou separadamente por Talhão.");
        if (consolidada != null) validarDados(consolidada);
        Set<UUID> ids = new java.util.HashSet<>();
        for (var recorte : recortes) {
            exigir(recorte != null && recorte.talhaoId() != null && ids.add(recorte.talhaoId()), "Selecione o Talhão de cada registro de erosão, sem repetir o mesmo Talhão.");
            if (recorte.dados() != null) validarDados(recorte.dados());
        }
    }

    private static void validarDados(Dados dados) {
        if (dados.personalizacao() != null) dados.personalizacao().validar(Set.copyOf(CAMPOS));
        if (dados.camposNecessarios() != null) exigir(!dados.camposNecessarios().contains(null) && Set.copyOf(CAMPOS).containsAll(dados.camposNecessarios())
                && new java.util.HashSet<>(dados.camposNecessarios()).size() == dados.camposNecessarios().size(), "Confira os dados necessários de erosão, sem repetir campos.");
        if (dados.dadosNecessarios() != null) {
            var regionais = FatoresErosao.CAMPOS.stream().filter(c -> c.regional() != null).map(FatoresErosao.Campo::nome).collect(java.util.stream.Collectors.toSet());
            exigir(regionais.containsAll(dados.dadosNecessarios().keySet()), "Confira os dados necessários dos fatores regionais de erosão.");
            dados.dadosNecessarios().forEach((campo, medida) -> medidaOpcional(medida, Set.of(FatoresErosao.campo(campo).unidade())));
        }
        medidaOpcional(dados.soloErodidoMedidoKgHaAno(), Set.of("kg solo/ha/ano"));
        medidaOpcional(dados.kErodibilidade(), Set.of("t h/MJ/mm"));
        medidaOpcional(dados.rErosividade(), Set.of("MJ mm/ha/h/ano"));
        medidaOpcional(dados.teorFosforoTopsoilKgPKgSolo(), Set.of("kg P/kg solo"));
        for (var medida : new Medida[]{dados.lsDeclividade(), dados.c1FatorCultura(), dados.c2FatorPreparoSolo(),
                dados.fatorPraticaConservacionista(), dados.fatorEnriquecimentoFosforo(), dados.fracaoSoloErodidoChegaRio(),
                dados.fatorAcumulacaoMetais(), dados.fatorErosaoMetais()}) medidaOpcional(medida, Set.of("fracao"));
        if (dados.origens() != null) {
            exigir(dados.origens().size() <= 12 && !dados.origens().containsValue(null), "Confira as fontes dos dados de erosão. Preencha somente os campos disponíveis, até o limite de 12 fontes.");
            dados.origens().forEach((campo, fonte) -> { texto(campo, 80); texto(fonte, 400); });
        }
    }
}
