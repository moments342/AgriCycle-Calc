package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.MensagemCalculo;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.emissoes.amonia.MotorAmoniaBr;
import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaResultado;
import com.agricycle.p03.emissoes.biomassaqueimada.MotorBiomassaQueimada;
import com.agricycle.p03.emissoes.no2.*;
import com.agricycle.p03.emissoes.nitrateleaching.*;
import com.agricycle.p03.emissoes.n2oar.*;
import com.agricycle.p03.emissoes.operacoesagricolas.MotorOperacoesAgricolas;
import com.agricycle.p03.emissoes.operacoesagricolas.OperacoesAgricolasResultado;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

@Service
public class LoteCalculo {
    private static final String GRAFO = MotorCiclo.VERSAO_GRAFO;
    private final AtualidadeResultados atualidade;
    private static final List<String> MOTORES = MotorCiclo.codigos();
    private static final List<String> NAO_INTEGRADAS = List.of();
    private final ExecucaoPestLciCiclo executorPestLci;
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final ComandosTrabalho comandos;
    private final CiclosService ciclos;
    private final AdaptadorAmoniaCiclo adaptador;
    private final ExecucaoAmoniaCiclo executor;
    private final ResultadosCicloProjector projector;
    private final AdaptadorNo2Ciclo adaptadorNo2;
    private final ExecucaoNo2Ciclo executorNo2;
    private final AdaptadorNitrogenioCiclo adaptadorNitrogenio;
    private final ExecucaoNitrogenioCiclo executorNitrogenio;
    private final AdaptadorCarbonUptakeCiclo adaptadorCarbon;
    private final AdaptadorCo2FossilCiclo adaptadorCo2;
    private final AdaptadorLucBrlucCiclo adaptadorLuc;
    private final ExecucaoCarbonoCiclo executorCarbono;
    private final AdaptadorBiomassaQueimadaCiclo adaptadorBiomassa;
    private final ExecucaoBiomassaQueimadaCiclo executorBiomassa;
    private final AdaptadorMetaisCiclo adaptadorMetais;
    private final ExecucaoMetaisCiclo executorMetais;
    private final AdaptadorOperacoesCiclo adaptadorOperacoes;
    private final MotorOperacoesAgricolas motorOperacoes;
    private final AdaptadorErosaoCiclo adaptadorErosao;
    private final ExecucaoFosforoCiclo executorFosforo;
    public LoteCalculo(JdbcTemplate jdbc, ObjectMapper json, ComandosTrabalho comandos, CiclosService ciclos,
            AdaptadorAmoniaCiclo adaptador, ExecucaoAmoniaCiclo executor, ResultadosCicloProjector projector,
            AdaptadorNo2Ciclo adaptadorNo2, ExecucaoNo2Ciclo executorNo2, AdaptadorNitrogenioCiclo adaptadorNitrogenio, ExecucaoNitrogenioCiclo executorNitrogenio,
            AdaptadorCarbonUptakeCiclo adaptadorCarbon, AdaptadorCo2FossilCiclo adaptadorCo2,
            AdaptadorLucBrlucCiclo adaptadorLuc, ExecucaoCarbonoCiclo executorCarbono,
            AdaptadorBiomassaQueimadaCiclo adaptadorBiomassa, ExecucaoBiomassaQueimadaCiclo executorBiomassa, AdaptadorErosaoCiclo adaptadorErosao, ExecucaoFosforoCiclo executorFosforo, AdaptadorMetaisCiclo adaptadorMetais, ExecucaoMetaisCiclo executorMetais, AdaptadorOperacoesCiclo adaptadorOperacoes, MotorOperacoesAgricolas motorOperacoes, ExecucaoPestLciCiclo executorPestLci, AtualidadeResultados atualidade) {
        this.atualidade = atualidade;
        this.executorPestLci = executorPestLci;
        this.adaptadorMetais = adaptadorMetais; this.executorMetais = executorMetais;
        this.adaptadorErosao = adaptadorErosao; this.executorFosforo = executorFosforo;
        this.jdbc = jdbc; this.json = json; this.comandos = comandos; this.ciclos = ciclos; this.adaptador = adaptador;
        this.executor = executor; this.projector = projector; this.adaptadorNo2 = adaptadorNo2; this.executorNo2 = executorNo2;
        this.adaptadorNitrogenio = adaptadorNitrogenio; this.executorNitrogenio = executorNitrogenio;
        this.adaptadorCarbon = adaptadorCarbon; this.adaptadorCo2 = adaptadorCo2; this.adaptadorLuc = adaptadorLuc;
        this.executorCarbono = executorCarbono; this.adaptadorBiomassa = adaptadorBiomassa; this.executorBiomassa = executorBiomassa;
        this.adaptadorOperacoes = adaptadorOperacoes; this.motorOperacoes = motorOperacoes;
    }

    @Transactional
    public Conclusao concluir(UsuarioAutenticado usuario, UUID cicloId, ResultadosCicloController.Concluir comando) {
        return calcular(usuario, cicloId, comando, false);
    }
    @Transactional
    public Conclusao recalcular(UsuarioAutenticado usuario, UUID cicloId, ResultadosCicloController.Concluir comando) {
        return calcular(usuario, cicloId, comando, true);
    }
    private Conclusao calcular(UsuarioAutenticado usuario, UUID cicloId, ResultadosCicloController.Concluir comando, boolean recalculo) {
        String acao = recalculo ? "RECALCULAR_CICLO" : "CONCLUIR_CICLO";
        return comandos.executar(usuario, comando.chaveIdempotente(), acao + "/" + cicloId, comando, Conclusao.class, () -> {
            var revisao = ciclos.revisaoDoCiclo(usuario, cicloId, true);
            var ciclo = ciclos.obter(usuario, cicloId);
            if (!(recalculo ? "CONCLUIDO" : "RASCUNHO").equals(ciclo.estado()) || ciclo.versao() != comando.versaoEsperada() || revisao.versao() != comando.revisaoVersaoEsperada())
                throw new ApiException(HttpStatus.CONFLICT, "O Ciclo ou a Revisão mudou desde que você abriu esta tela. Confira os dados mais recentes antes de concluir novamente.");
            if (!ciclo.pendencias().isEmpty()) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, ciclo.pendencias().get(0).mensagem());
            var anteriores = ultimasAvaliacoes(cicloId);
            var documentoAtual = json.valueToTree(ciclo.documento());
            Set<String> afetados = new LinkedHashSet<>();
            for (String motor : MOTORES) {
                var anterior = anteriores.get(motor);
                if (anterior == null || !Set.of("ATUAL", "NAO_APLICAVEL").contains(anterior.path("situacao").asText())
                        || !atualidade.corresponde(anterior, motor, documentoAtual, revisao.contexto())) afetados.add(motor);
            }
            var executar = atualidade.fecharDependentes(afetados);
            if (recalculo && executar.isEmpty())
                throw new ApiException(HttpStatus.CONFLICT, "Todos os cálculos aplicáveis já estão atualizados. Você pode consultar a prévia; não há resultados para recalcular agora.");
            UUID loteId = UUID.randomUUID(), amoniaId = UUID.randomUUID(), nitrateId = UUID.randomUUID();
            UUID no2Id = UUID.randomUUID(), n2oId = UUID.randomUUID();
            UUID biomassaId = UUID.randomUUID(), carbonId = UUID.randomUUID(), co2Id = UUID.randomUUID(), lucId = UUID.randomUUID();
            UUID operacoesId = UUID.randomUUID();
            if (!executar.contains("AMONIA")) amoniaId = snapshotId(anteriores.get("AMONIA"));
            if (!executar.contains("NITRATE_LEACHING")) nitrateId = snapshotId(anteriores.get("NITRATE_LEACHING"));
            Instant instante = Instant.now();
            AdaptadorAmoniaCiclo.Plano planoAmonia = null;
            ExecucaoAmoniaCiclo.Tentativa amonia;
            try {
                planoAmonia = adaptador.planejar(ciclo.documento(), revisao);
                amonia = executar.contains("AMONIA") ? executor.executar(planoAmonia) : restaurarAmonia(snapshot(amoniaId), planoAmonia);
            } catch (ApiException erro) {
                if (erro.getStatus() != HttpStatus.UNPROCESSABLE_ENTITY) throw erro;
                amonia = new ExecucaoAmoniaCiclo.Tentativa(null, MensagemCalculo.de(erro), List.of());
            }
            AdaptadorNitrogenioCiclo.Plano planoNitrogenio = null;
            ExecucaoNitrogenioCiclo.Resultado nitrogenio;
            try {
                planoNitrogenio = adaptadorNitrogenio.planejar(ciclo.documento(), revisao);
                nitrogenio = executorNitrogenio.executar(planoNitrogenio, amonia,
                        new ExecucaoNitrogenioCiclo.SnapshotIds(Map.of("*", nitrateId), Map.of("*", amoniaId)),
                        executar.contains("NITRATE_LEACHING") ? null : snapshot(nitrateId), executar.contains("N2O_AR"));
            } catch (ApiException erro) {
                if (erro.getStatus() != HttpStatus.UNPROCESSABLE_ENTITY) throw erro;
                nitrogenio = executorNitrogenio.executar(null, amonia,
                        new ExecucaoNitrogenioCiclo.SnapshotIds(Map.of("*", nitrateId), Map.of("*", amoniaId)),
                        executar.contains("NITRATE_LEACHING") ? null : snapshot(nitrateId), executar.contains("N2O_AR"));
            }
            ExecucaoNo2Ciclo.MotorExecucao no2 = null;
            if (executar.contains("NO2") && planoAmonia != null && amonia.resultado() != null && adaptadorNo2.aplicavel(ciclo.documento()))
                no2 = executorNo2.executar(planoAmonia, amonia, ciclo.documento());
            AdaptadorCarbonUptakeCiclo.Plano planoCarbon = null;
            ExecucaoCarbonoCiclo.MotorExecucao carbon = null;
            boolean carbonDeclarado = ciclo.documento().contextoAmbiental() != null;
            if (executar.contains("CARBON_UPTAKE") && carbonDeclarado) {
                try {
                    planoCarbon = adaptadorCarbon.planejar(ciclo.documento(), revisao);
                    if (planoCarbon != null) carbon = executorCarbono.executarCarbon(planoCarbon);
                } catch (ApiException | IllegalArgumentException erro) {
                    carbon = executorCarbono.erro("CARBON_UPTAKE", com.agricycle.p03.emissoes.carbonouptake.MotorCarbonUptake.VERSAO, null, MensagemCalculo.de(erro));
                }
            }
            AdaptadorCo2FossilCiclo.Plano planoCo2 = null;
            ExecucaoCarbonoCiclo.MotorExecucao co2 = null;
            if (executar.contains("CO2_FOSSIL")) try {
                planoCo2 = adaptadorCo2.planejar(ciclo.documento(), revisao);
                if (planoCo2 != null) co2 = executorCarbono.executarCo2(planoCo2);
            } catch (ApiException | IllegalArgumentException erro) {
                co2 = executorCarbono.erro("CO2_FOSSIL", com.agricycle.p03.emissoes.co2fossil.MotorCo2Fossil.VERSAO, null, MensagemCalculo.de(erro));
            }
            AdaptadorLucBrlucCiclo.Plano planoLuc = null;
            ExecucaoCarbonoCiclo.MotorExecucao luc = null;
            boolean lucDeclarado = ciclo.documento().contextoCarbono() != null
                    && ciclo.documento().contextoCarbono().lucBrluc() != null;
            if (executar.contains("LUC_BRLUC") && lucDeclarado) {
                try {
                    planoLuc = adaptadorLuc.planejar(ciclo.documento(), revisao);
                    if (planoLuc != null) luc = executorCarbono.executarLuc(planoLuc);
                } catch (ApiException | IllegalArgumentException erro) {
                    luc = executorCarbono.erro("LUC_BRLUC", com.agricycle.p03.emissoes.lucbrluc.MotorLucBrluc.VERSAO, null, MensagemCalculo.de(erro));
                }
            }
            AdaptadorBiomassaQueimadaCiclo.Plano planoBiomassa = null;
            ExecucaoBiomassaQueimadaCiclo.MotorExecucao biomassa = executorBiomassa.executar(null);
            if (executar.contains("BIOMASSA_QUEIMADA")) try {
                planoBiomassa = adaptadorBiomassa.planejar(ciclo.documento(), revisao);
                biomassa = executorBiomassa.executar(planoBiomassa);
            } catch (ApiException | IllegalArgumentException erro) {
                biomassa = new ExecucaoBiomassaQueimadaCiclo.MotorExecucao("BIOMASSA_QUEIMADA", MotorBiomassaQueimada.VERSAO,
                        null, json.createArrayNode(), List.of(), null, MensagemCalculo.de(erro), false);
            }
            AdaptadorErosaoCiclo.Plano contextoErosao = null;
            ExecucaoMotorCiclo fosforo = ExecucaoMotorCiclo.pendente("FOSFORO_AGUA", MotorCiclo.FOSFORO_AGUA.versaoMotor(), "Avaliação preservada.");
            try {
                contextoErosao = adaptadorErosao.planejar(ciclo.documento(), revisao);
                if (executar.contains("FOSFORO_AGUA")) fosforo = executorFosforo.executar(adaptadorErosao.paraFosforo(contextoErosao));
            } catch (ApiException | IllegalArgumentException erro) {
                fosforo = ExecucaoMotorCiclo.pendente("FOSFORO_AGUA", com.agricycle.p03.emissoes.fosforoagua.MotorFosforoAgua.VERSAO, MensagemCalculo.de(erro));
            }
            ExecucaoMotorCiclo metais = ExecucaoMotorCiclo.pendente("METAIS_PESADOS", MotorCiclo.METAIS_PESADOS.versaoMotor(), "Avaliação preservada.");
            if (executar.contains("METAIS_PESADOS")) try {
                metais = executorMetais.executar(adaptadorMetais.planejar(ciclo.documento(), revisao, contextoErosao));
            } catch (ApiException | IllegalArgumentException erro) {
                metais = ExecucaoMotorCiclo.pendente("METAIS_PESADOS", com.agricycle.p03.emissoes.metaispesados.MotorMetaisPesados.VERSAO, MensagemCalculo.de(erro));
            }
            boolean operacoesDeclaradas = ciclo.documento().operacoes() != null;
            AdaptadorOperacoesCiclo.Plano planoOperacoes = null;
            OperacoesAgricolasResultado operacoes = null;
            String erroOperacoes = null;
            boolean operacoesInvocadas = false;
            if (executar.contains("OPERACOES_AGRICOLAS") && operacoesDeclaradas) {
                try {
                    planoOperacoes = adaptadorOperacoes.planejar(ciclo.documento());
                    if (planoOperacoes != null) {
                        operacoesInvocadas = true;
                        operacoes = motorOperacoes.calcular(planoOperacoes.entrada(), planoOperacoes.produtividadeTonHa());
                        var diagnostico = diagnosticoOperacoes(operacoes);
                        if (diagnostico != null) {
                            erroOperacoes = diagnostico.mensagem();
                            planoOperacoes.adaptacao().putObject("diagnosticoResultado")
                                    .put("codigo", diagnostico.codigo()).put("mensagem", diagnostico.mensagem());
                        } else adaptadorOperacoes.registrarMapeamentoDieselBx(planoOperacoes, operacoes);
                    }
                } catch (ApiException | IllegalArgumentException | ArithmeticException erro) {
                    erroOperacoes = MensagemCalculo.de(erro);
                }
            }
            var pestLci = executar.contains(ExecucaoPestLciCiclo.MOTOR) ? executorPestLci.executar(ciclo.documento(), revisao) : null;
            if (anteriores.isEmpty() && pestLci == null && planoAmonia == null && !metais.invocacaoReal() && !fosforo.invocacaoReal() && !nitrogenio.nitrate().invocacaoReal() && !nitrogenio.n2o().invocacaoReal()
                    && planoCarbon == null && planoCo2 == null && planoLuc == null && !biomassa.invocacaoReal() && !operacoesInvocadas
                    && (ciclo.documento().residuosSolidos() == null || ciclo.documento().residuosSolidos().isEmpty()))
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        operacoesDeclaradas && erroOperacoes != null ? erroOperacoes
                        : ciclo.documento().erosao() != null ? fosforo.erro()
                        : ciclo.documento().metais() != null ? metais.erro()
                        : amonia.erro() == null ? nitrogenio.nitrate().erro() : amonia.erro());
            long documentoVersao = jdbc.queryForObject("select documento_versao from ciclos where id = ?", Long.class, cicloId);
            var lote = novoLote(loteId, ciclo, revisao, usuario, comando, documentoVersao, instante);
            lote.set("declaracoesAmbientais", ProjecaoResiduos.registrar(json, ciclo, revisao));
            lote.set("assinaturaDeclaracoes", atualidade.assinaturaDeclaracoes(documentoAtual, revisao.contexto()));
            var registro = new RegistroLote(loteId, ciclo, revisao, usuario.id(), instante, lote);
            if (executar.contains("AMONIA")) {
                if (planoAmonia != null) {
                    registro.salvarSnapshot(projector.snapshot(amoniaId, loteId, usuario.id(), instante, ciclo, revisao, planoAmonia.consolidado(), amonia.resultado(), amonia.erro(), amonia.subexecucoes()));
                    if (amonia.resultado() != null) registro.salvarContribuicao(projector.contribuicao(amoniaId, ciclo, revisao, planoAmonia.consolidado(), amonia.resultado().totalKgNh3Talhao()));
                }
                registro.salvarAvaliacao("AMONIA", planoAmonia != null, amonia.resultado() != null, amonia.erro(), planoAmonia == null ? null : amoniaId, json.createArrayNode());
            }
            var depAmonia = dependenciaAmonia(planoAmonia == null ? null : amoniaId, amonia);
            if (executar.contains("NO2")) {
                if (no2 != null) registro.registrarMotor(no2Id, "NO2", no2.versaoMotor(), no2.adaptacao(), no2.resultado(), no2.erro(), no2.invocacaoReal(), completarDependencias(no2.dependencias(), depAmonia), no2.subexecucoes());
                else registro.salvarAvaliacao("NO2", false, false, "NO₂ depende de Amônia válida no mesmo escopo. " + Objects.toString(amonia.erro(), ""), null, depAmonia);
            }
            if (executar.contains("NITRATE_LEACHING")) {
                registro.registrarNitrogenio(nitrateId, nitrogenio.nitrate(), json.createArrayNode());
            }
            var depsN2o = depAmonia.deepCopy();
            var depNitrate = depsN2o.addObject().put("motor", "NITRATE_LEACHING").put("versaoMotor", MotorNitrateLeaching.VERSAO)
                    .put("campo", "resultado.nitratoTotalTecnicoKgNo3TalhaoAno").put("unidade", "kg NO3/ano").put("baseTemporal", "ANUAL")
                    .put("situacao", nitrogenio.nitrate().resultado() != null ? "ATUAL" : "BLOQUEADO");
            if (nitrogenio.nitrate().invocacaoReal()) depNitrate.put("snapshotId", nitrateId.toString());
            if (executar.contains("N2O_AR")) {
                registro.registrarNitrogenio(n2oId, nitrogenio.n2o(), depsN2o);
            }
            if (executar.contains("CARBON_UPTAKE")) {
                if (carbon != null) registro.registrarMotor(carbonId, carbon.motor(), carbon.versaoMotor(), carbon.adaptacao(), carbon.resultado(), carbon.erro(), carbon.invocacaoReal(), json.createArrayNode(), carbon.subexecucoes());
                else if (carbonDeclarado) registro.salvarAvaliacao("CARBON_UPTAKE", "NAO_APLICAVEL", false, false, "Os dados deste Ciclo não indicam uma produção aplicável ao cálculo de remoção de carbono.", null, json.createArrayNode());
                else registro.salvarAvaliacao("CARBON_UPTAKE", false, false, "Informe o contexto de produção fresca e sua fonte.", null, json.createArrayNode());
            }
            if (executar.contains("CO2_FOSSIL")) {
                if (co2 != null) registro.registrarMotor(co2Id, co2.motor(), co2.versaoMotor(), co2.adaptacao(), co2.resultado(), co2.erro(), co2.invocacaoReal(), json.createArrayNode(), co2.subexecucoes());
                else if (adaptadorCo2.ausenciaDeclarada(ciclo.documento(), revisao)) registro.salvarAvaliacao("CO2_FOSSIL", "NAO_APLICAVEL", false, false, "As aplicações de CO2 fóssil foram declaradas como não ocorridas.", null, json.createArrayNode());
                else registro.salvarAvaliacao("CO2_FOSSIL", false, false, "Informe uma fonte de CO2 fóssil ou declare sua ausência.", null, json.createArrayNode());
            }
            if (executar.contains("LUC_BRLUC")) {
                if (luc != null) registro.registrarMotor(lucId, luc.motor(), luc.versaoMotor(), luc.adaptacao(), luc.resultado(), luc.erro(), luc.invocacaoReal(), json.createArrayNode(), luc.subexecucoes());
                else registro.salvarAvaliacao("LUC_BRLUC", false, false, "Informe uma taxa externa BRLUC ou declare o dado pendente.", null, json.createArrayNode());
            }
            if (executar.contains("BIOMASSA_QUEIMADA")) {
                if (biomassa.invocacaoReal()) {
                    if (biomassa.adaptacao() != null)
                        biomassa.adaptacao().set("composicoesLegadas", projector.composicoesLegadas(
                                ciclo, executar.contains("NO2") ? no2 == null ? null : no2.resultado() : resultado(snapshot(snapshotId(anteriores.get("NO2"))), No2Resultado.class),
                                executar.contains("NO2") ? no2 != null && no2.invocacaoReal() ? no2Id : null : snapshotId(anteriores.get("NO2")),
                                executar.contains("N2O_AR") ? nitrogenio.n2o().resultado() : resultado(snapshot(snapshotId(anteriores.get("N2O_AR"))), N2OArResultado.class),
                                executar.contains("N2O_AR") ? nitrogenio.n2o().invocacaoReal() ? n2oId : null : snapshotId(anteriores.get("N2O_AR")),
                                biomassa.resultado(), biomassaId, biomassa.adaptacao()));
                    registro.registrarMotor(biomassaId, biomassa.motor(), biomassa.versaoMotor(), biomassa.adaptacao(), biomassa.resultado(), biomassa.erro(), true, json.createArrayNode(), biomassa.subexecucoes());
                } else if (planoBiomassa != null && planoBiomassa.declaradaNaoOcorrencia()) {
                    registro.salvarAvaliacao("BIOMASSA_QUEIMADA", "NAO_APLICAVEL", false, false, "A ocorrência de queima foi declarada como não ocorrida.", null, json.createArrayNode());
                } else {
                    registro.salvarAvaliacao("BIOMASSA_QUEIMADA", false, false, biomassa.erro() == null ? "Preencha a ocorrência em Queima de biomassa para permitir o cálculo." : biomassa.erro(), null, json.createArrayNode());
                }
            }
            if (executar.contains("FOSFORO_AGUA")) {
                registro.registrarMotor(UUID.randomUUID(), fosforo.motor(), fosforo.versaoMotor(), fosforo.adaptacao(), fosforo.resultado(), fosforo.erro(), fosforo.invocacaoReal(), json.createArrayNode(), fosforo.subexecucoes());
            }
            if (executar.contains("METAIS_PESADOS")) {
                registro.registrarMotor(UUID.randomUUID(), metais.motor(), metais.versaoMotor(), metais.adaptacao(), metais.resultado(), metais.erro(), metais.invocacaoReal(), json.createArrayNode(), metais.subexecucoes());
            }
            if (executar.contains("OPERACOES_AGRICOLAS")) {
                if (planoOperacoes != null)
                    registro.registrarMotor(operacoesId, "OPERACOES_AGRICOLAS", MotorOperacoesAgricolas.VERSAO,
                            planoOperacoes.adaptacao(), operacoes, erroOperacoes, operacoesInvocadas, json.createArrayNode(), List.of());
                else if (operacoesDeclaradas)
                    registro.salvarAvaliacao("OPERACOES_AGRICOLAS", false, false,
                            erroOperacoes == null ? "Não foi possível preparar as operações para o cálculo. Confira os consumos, as unidades e a alocação em Operações e combustíveis." : erroOperacoes,
                            null, json.createArrayNode());
                else
                    registro.salvarAvaliacao("OPERACOES_AGRICOLAS", "NAO_APLICAVEL", false, false,
                            "Não foram informadas operações agrícolas neste Ciclo.", null, json.createArrayNode());
            }
            if (executar.contains("PESTICIDAS_PESTLCI")) {
                if (pestLci != null) registro.registrarMotor(UUID.randomUUID(),
                        pestLci.motor(), pestLci.versaoMotor(), pestLci.adaptacao(), pestLci.resultado(), pestLci.erro(), pestLci.invocacaoReal(),
                        json.createArrayNode(), List.of());
                else registro.salvarAvaliacao(ExecucaoPestLciCiclo.MOTOR, "NAO_APLICAVEL", false, false,
                        "Não há aplicações de defensivos declaradas.", null, json.createArrayNode());
            }
            registro.persistir(anteriores, executar, documentoAtual);
            var concluido = ciclos.concluir(usuario, ciclo, revisao);
            comandos.auditar(cicloId, acao, usuario.id(), ciclo.versao(), concluido.versao(), Map.of("loteId", loteId, "snapshotIds", List.copyOf(registro.snapshots.keySet())));
            return new Conclusao(concluido, lote);
        });
    }

    private <T> T resultado(JsonNode snapshot, Class<T> tipo) {
        return snapshot != null && "ATUAL".equals(snapshot.path("situacao").asText()) && snapshot.hasNonNull("resultado")
                ? json.convertValue(snapshot.path("resultado"), tipo) : null;
    }
    private Map<String, JsonNode> ultimasAvaliacoes(UUID cicloId) {
        var lotes = jdbc.query("select id from lotes_calculo where ciclo_id = ? order by ciclo_versao desc fetch first 1 row only", (rs, n) -> rs.getObject(1, UUID.class), cicloId);
        Map<String, JsonNode> avaliacoes = new LinkedHashMap<>();
        if (!lotes.isEmpty()) jdbc.query("select motor, dados from avaliacoes_aplicabilidade where lote_id = ?", rs -> { avaliacoes.put(rs.getString(1), ler(rs.getString(2))); }, lotes.get(0));
        return avaliacoes;
    }
    private UUID snapshotId(JsonNode avaliacao) {
        return avaliacao != null && avaliacao.hasNonNull("snapshotId") ? UUID.fromString(avaliacao.path("snapshotId").asText()) : null;
    }
    private JsonNode snapshot(UUID id) {
        return id == null ? null : jdbc.queryForObject("select dados from snapshots_motor where id = ?", (rs, n) -> ler(rs.getString(1)), id);
    }
    private ExecucaoAmoniaCiclo.Tentativa restaurarAmonia(JsonNode snapshot, AdaptadorAmoniaCiclo.Plano plano) {
        List<ExecucaoAmoniaCiclo.Subexecucao> subexecucoes = new ArrayList<>();
        for (int i = 0; i < plano.recortes().size(); i++) {
            var recorte = plano.recortes().get(i);
            var resultado = json.convertValue(snapshot.path("subexecucoes").get(i).path("resultado"), com.agricycle.p03.emissoes.amonia.AmoniaResultado.class);
            subexecucoes.add(new ExecucaoAmoniaCiclo.Subexecucao(recorte.etapaId(), recorte.talhaoId(), recorte.adaptacao(), "ATUAL", resultado, null));
        }
        return new ExecucaoAmoniaCiclo.Tentativa(json.convertValue(snapshot.path("resultado"), com.agricycle.p03.emissoes.amonia.AmoniaResultado.class), null, List.copyOf(subexecucoes));
    }

    private DiagnosticoOperacoes diagnosticoOperacoes(OperacoesAgricolasResultado resultado) {
        if (resultado == null) return null;
        if (negativo(resultado.dieselKgHa()) || negativo(resultado.biodieselKgHa())
                || resultado.consumos().stream().anyMatch(consumo -> negativo(consumo.dieselKgHa()) || negativo(consumo.biodieselKgHa()))
                || resultado.emissoes().stream().anyMatch(emissao -> negativo(emissao.emissaoKgHa())))
            return new DiagnosticoOperacoes("FATOR_ALOCACAO_NEGATIVO",
                    "O fator de alocação calculado gerou consumo ou emissão negativa; a contribuição canônica foi excluída.");
        return null;
    }

    private boolean negativo(java.math.BigDecimal valor) {
        return valor != null && valor.signum() < 0;
    }

    private record DiagnosticoOperacoes(String codigo, String mensagem) { }

    private ObjectNode novoLote(UUID id, CiclosService.Ciclo ciclo, InventariosService.Revisao revisao, UsuarioAutenticado usuario,
            ResultadosCicloController.Concluir comando, long documentoVersao, Instant instante) {
        var lote = json.createObjectNode().put("id", id.toString()).put("cicloId", ciclo.id().toString()).put("revisaoId", revisao.id().toString())
                .put("cicloVersao", ciclo.versao() + 1).put("revisaoVersaoEsperada", revisao.versao()).put("documentoVersao", documentoVersao)
                .put("versaoGrafo", GRAFO).put("autorId", usuario.id().toString()).put("chaveIdempotente", comando.chaveIdempotente().toString())
                .put("iniciadoEm", instante.toString()).put("finalizadoEm", Instant.now().toString());
        lote.set("capacidadesNaoIntegradas", json.valueToTree(NAO_INTEGRADAS));
        var versoesMotores = lote.putObject("versoesMotores");
        var versoesAdaptadores = lote.putObject("versoesAdaptadores");
        var dependencias = lote.putObject("dependencias");
        for (var motor : MotorCiclo.values()) {
            versoesMotores.put(motor.name(), motor.versaoMotor());
            versoesAdaptadores.put(motor.name(), motor.versaoAdaptador());
            dependencias.set(motor.name(), json.valueToTree(motor.dependencias()));
        }
        lote.set("consumidoresVersionados", json.valueToTree(MotorCiclo.grafo()));
        lote.putObject("projecoesVersionadas").put("versao", "composicoes-legadas-v2")
                .set("dependencias", json.valueToTree(Map.of("D798", List.of("NO2", "BIOMASSA_QUEIMADA"), "D797", List.of("N2O_AR", "BIOMASSA_QUEIMADA"))));
        var catalogos = lote.putObject("versoesCatalogos").put("fatoresRegionais", revisao.contexto().path("versaoRegional").asText());

        revisao.contexto().path("catalogos").fields().forEachRemaining(c -> catalogos.put(c.getKey(), c.getValue().path("versao").asText()));
        return lote;
    }
    private ArrayNode dependenciaAmonia(UUID id, ExecucaoAmoniaCiclo.Tentativa amonia) {
        var dependencias = json.createArrayNode();
        var dependencia = dependencias.addObject().put("motor", "AMONIA").put("versaoMotor", MotorAmoniaBr.VERSAO)
                .put("campos", "resultado.componentes.fertilizantesMineraisKgNh3Ha,resultado.componentes.manureKgNh3Ha,resultado.componentes.vinhacaKgNh3Ha")
                .put("unidade", "kg NH3/ha").put("situacao", amonia.resultado() != null ? "ATUAL" : "BLOQUEADO");
        if (id != null) dependencia.put("snapshotId", id.toString());
        return dependencias;
    }
    private ArrayNode completarDependencias(ArrayNode especificas, ArrayNode atuais) {
        var resultado = especificas == null ? json.createArrayNode() : especificas.deepCopy();
        for (JsonNode atual : atuais) {
            ObjectNode destino = null;
            for (JsonNode item : resultado) if (item.path("motor").equals(atual.path("motor"))) { destino = (ObjectNode) item; break; }
            if (destino == null) resultado.add(atual.deepCopy());
            else { if (atual.has("snapshotId")) destino.set("snapshotId", atual.path("snapshotId")); destino.set("situacao", atual.path("situacao")); }
        }
        return resultado;
    }

    private String escrever(Object objeto) { try { return json.writeValueAsString(objeto); } catch (java.io.IOException e) { throw new IllegalStateException("Resultado não serializável", e); } }
    private JsonNode ler(String valor) { try { return json.readTree(valor); } catch (java.io.IOException e) { throw new IllegalStateException("Resultado persistido ilegível", e); } }
    /** Estado exclusivo de uma requisição; nenhum resultado parcial escapa para persistência. */
    private final class RegistroLote {
        private final UUID loteId;
        private final CiclosService.Ciclo ciclo;
        private final InventariosService.Revisao revisao;
        private final UUID autorId;
        private final Instant instante;
        private final ObjectNode lote;
        private final Map<UUID, ObjectNode> snapshots = new LinkedHashMap<>();
        private final List<ObjectNode> contribuicoes = new ArrayList<>();
        private final Map<String, ObjectNode> avaliacoes = new LinkedHashMap<>();

        private RegistroLote(UUID loteId, CiclosService.Ciclo ciclo, InventariosService.Revisao revisao,
                             UUID autorId, Instant instante, ObjectNode lote) {
            this.loteId = loteId;
            this.ciclo = ciclo;
            this.revisao = revisao;
            this.autorId = autorId;
            this.instante = instante;
            this.lote = lote;
        }

        private void persistir(Map<String, JsonNode> anteriores, Set<String> executar, JsonNode documento) {
            Map<String, JsonNode> parcelas = new HashMap<>();
            for (String motor : MOTORES) {
                if (!executar.contains(motor)) avaliacoes.put(motor, anteriores.get(motor).deepCopy());
                var avaliacao = avaliacoes.get(motor);
                if (avaliacao == null) throw new IllegalStateException("Lote sem desfecho para " + motor);
                avaliacao.set("assinatura", atualidade.assinatura(motor, documento, revisao.contexto()));
                var id = snapshotId(avaliacao);
                if (id != null) parcelas.put(motor, snapshots.containsKey(id) ? snapshots.get(id) : snapshot(id));
            }
            var composicoes = projector.composicoesAtuais(ciclo, parcelas);
            if (composicoes != null) lote.set("composicoesLegadas", composicoes);
            jdbc.update("insert into lotes_calculo (id, ciclo_id, revisao_id, documento_versao, ciclo_versao, dados) values (?, ?, ?, ?, ?, ?)",
                    loteId, ciclo.id(), revisao.id(), lote.path("documentoVersao").asLong(), ciclo.versao() + 1, escrever(lote));
            for (var snapshot : snapshots.values())
                jdbc.update("insert into snapshots_motor (id, lote_id, motor, dados) values (?, ?, ?, ?)",
                        UUID.fromString(snapshot.path("id").asText()), loteId, snapshot.path("motor").asText(), escrever(snapshot));
            for (var contribuicao : contribuicoes)
                jdbc.update("insert into contribuicoes_resultado (id, snapshot_id, dados) values (?, ?, ?)",
                        UUID.fromString(contribuicao.path("id").asText()), UUID.fromString(contribuicao.path("snapshotId").asText()), escrever(contribuicao));
            avaliacoes.forEach((motor, avaliacao) -> jdbc.update(
                    "insert into avaliacoes_aplicabilidade (lote_id, motor, dados) values (?, ?, ?)", loteId, motor, escrever(avaliacao)));
        }

        private void registrarNitrogenio(UUID id, ExecucaoNitrogenioCiclo.MotorExecucao motor, ArrayNode dependencias) {
            registrarMotor(id, motor.motor(), motor.versaoMotor(), motor.adaptacao(), motor.resultado(), motor.erro(), motor.invocacaoReal(), completarDependencias(motor.dependencias(), dependencias), motor.subexecucoes());
        }
        private void registrarMotor(UUID id, String motor, String versao, ObjectNode adaptacao, Object resultado,
                String erro, boolean invocado, ArrayNode dependencias, List<ObjectNode> subexecucoes) {
            if (invocado) {
                if (adaptacao != null) adaptacao.set("dependencias", dependencias.deepCopy());
                salvarSnapshot(projector.snapshotMotor(id, loteId, autorId, instante, ciclo, revisao, motor, versao, adaptacao, resultado, erro, dependencias, subexecucoes));
                if (resultado != null && erro == null) {
                    projector.contribuicoes(id, ciclo, revisao, motor, versao, adaptacao, resultado, subexecucoes)
                            .forEach(this::salvarContribuicao);
                }
            }
            salvarAvaliacao(motor, invocado, resultado != null && erro == null, erro, invocado ? id : null, dependencias);
        }
        private void salvarSnapshot(ObjectNode snapshot) {
            snapshots.put(UUID.fromString(snapshot.path("id").asText()), snapshot);
        }
        private void salvarContribuicao(ObjectNode contribuicao) {
            contribuicoes.add(contribuicao);
        }
        private void salvarAvaliacao(String motor, boolean invocado, boolean sucesso, String erro, UUID snapshotId, ArrayNode dependencias) {
            salvarAvaliacao(motor, invocado ? "EXECUTADO" : "BLOQUEADO_POR_DEPENDENCIA", invocado, sucesso, erro, snapshotId, dependencias);
        }
        private void salvarAvaliacao(String motor, String decisao, boolean invocado, boolean sucesso, String erro, UUID snapshotId, ArrayNode dependencias) {
            String situacao = "NAO_APLICAVEL".equals(decisao) ? "NAO_APLICAVEL" : invocado ? sucesso ? "ATUAL" : "COM_ERRO" : "PENDENTE";
            var avaliacao = json.createObjectNode().put("motor", motor).put("decisao", decisao)
                    .put("situacao", situacao).put("versaoRegra", GRAFO)
                    .put("motivo", sucesso ? "Cálculo concluído com as entradas e dependências desta versão do Ciclo." : Objects.toString(erro, "Ainda faltam dados para este cálculo. Confira as pendências e as fontes indicadas."))
                    .put("orientacao", "Confira os dados e as fontes indicados para este cálculo.");
            if (snapshotId != null) avaliacao.put("snapshotId", snapshotId.toString());
            avaliacao.set("dependencias", dependencias);
            if (avaliacoes.putIfAbsent(motor, avaliacao) != null)
                throw new IllegalStateException("Mais de um desfecho para o motor " + motor);
        }
    }

    public record Conclusao(CiclosService.Ciclo ciclo, JsonNode lote) { }
}
