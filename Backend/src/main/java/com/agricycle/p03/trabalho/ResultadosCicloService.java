package com.agricycle.p03.trabalho;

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
public class ResultadosCicloService {
    private static final String GRAFO = AtualidadeResultados.VERSAO_GRAFO;
    private final AtualidadeResultados atualidade;
    private static final List<String> MOTORES = List.of("AMONIA", "NITRATE_LEACHING", "NO2", "N2O_AR", "BIOMASSA_QUEIMADA", "CARBON_UPTAKE", "CO2_FOSSIL", "LUC_BRLUC", "FOSFORO_AGUA", "METAIS_PESADOS", "OPERACOES_AGRICOLAS", "PESTICIDAS_PESTLCI");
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
    public ResultadosCicloService(JdbcTemplate jdbc, ObjectMapper json, ComandosTrabalho comandos, CiclosService ciclos,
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
                throw new ApiException(HttpStatus.CONFLICT, "Ciclo ou Revisão mudou. Confira os dados antes de concluir.");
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
                throw new ApiException(HttpStatus.CONFLICT, "Todos os motores aplicáveis já estão atuais. Não há resultados para recalcular.");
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
                amonia = new ExecucaoAmoniaCiclo.Tentativa(null, erro.getMessage(), List.of());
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
                    carbon = executorCarbono.erro("CARBON_UPTAKE", com.agricycle.p03.emissoes.carbonouptake.MotorCarbonUptake.VERSAO, null, erro.getMessage());
                }
            }
            AdaptadorCo2FossilCiclo.Plano planoCo2 = null;
            ExecucaoCarbonoCiclo.MotorExecucao co2 = null;
            if (executar.contains("CO2_FOSSIL")) try {
                planoCo2 = adaptadorCo2.planejar(ciclo.documento(), revisao);
                if (planoCo2 != null) co2 = executorCarbono.executarCo2(planoCo2);
            } catch (ApiException | IllegalArgumentException erro) {
                co2 = executorCarbono.erro("CO2_FOSSIL", com.agricycle.p03.emissoes.co2fossil.MotorCo2Fossil.VERSAO, null, erro.getMessage());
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
                    luc = executorCarbono.erro("LUC_BRLUC", com.agricycle.p03.emissoes.lucbrluc.MotorLucBrluc.VERSAO, null, erro.getMessage());
                }
            }
            AdaptadorBiomassaQueimadaCiclo.Plano planoBiomassa = null;
            ExecucaoBiomassaQueimadaCiclo.MotorExecucao biomassa = executorBiomassa.executar(null);
            if (executar.contains("BIOMASSA_QUEIMADA")) try {
                planoBiomassa = adaptadorBiomassa.planejar(ciclo.documento(), revisao);
                biomassa = executorBiomassa.executar(planoBiomassa);
            } catch (ApiException | IllegalArgumentException erro) {
                biomassa = new ExecucaoBiomassaQueimadaCiclo.MotorExecucao("BIOMASSA_QUEIMADA", MotorBiomassaQueimada.VERSAO,
                        null, json.createArrayNode(), List.of(), null, erro.getMessage(), false);
            }
            AdaptadorErosaoCiclo.Plano contextoErosao = null;
            ExecucaoMotorCiclo fosforo = ExecucaoMotorCiclo.pendente("FOSFORO_AGUA", AtualidadeResultados.versaoMotor("FOSFORO_AGUA"), "Avaliação preservada.");
            try {
                contextoErosao = adaptadorErosao.planejar(ciclo.documento(), revisao);
                if (executar.contains("FOSFORO_AGUA")) fosforo = executorFosforo.executar(adaptadorErosao.paraFosforo(contextoErosao));
            } catch (ApiException | IllegalArgumentException erro) {
                fosforo = ExecucaoMotorCiclo.pendente("FOSFORO_AGUA", com.agricycle.p03.emissoes.fosforoagua.MotorFosforoAgua.VERSAO, erro.getMessage());
            }
            ExecucaoMotorCiclo metais = ExecucaoMotorCiclo.pendente("METAIS_PESADOS", AtualidadeResultados.versaoMotor("METAIS_PESADOS"), "Avaliação preservada.");
            if (executar.contains("METAIS_PESADOS")) try {
                metais = executorMetais.executar(adaptadorMetais.planejar(ciclo.documento(), revisao, contextoErosao));
            } catch (ApiException | IllegalArgumentException erro) {
                metais = ExecucaoMotorCiclo.pendente("METAIS_PESADOS", com.agricycle.p03.emissoes.metaispesados.MotorMetaisPesados.VERSAO, erro.getMessage());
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
                    erroOperacoes = erro.getMessage();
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
            jdbc.update("insert into lotes_calculo (id, ciclo_id, revisao_id, documento_versao, ciclo_versao, dados) values (?, ?, ?, ?, ?, ?)", loteId, cicloId, revisao.id(), documentoVersao, ciclo.versao() + 1, escrever(lote));
            List<UUID> snapshots = new ArrayList<>();
            if (executar.contains("AMONIA")) {
                if (planoAmonia != null) {
                    salvarSnapshot(projector.snapshot(amoniaId, loteId, usuario.id(), instante, ciclo, revisao, planoAmonia.consolidado(), amonia.resultado(), amonia.erro(), amonia.subexecucoes()));
                    snapshots.add(amoniaId);
                    if (amonia.resultado() != null) salvarContribuicao(projector.contribuicao(amoniaId, ciclo, revisao, planoAmonia.consolidado(), amonia.resultado().totalKgNh3Talhao()));
                }
                salvarAvaliacao(loteId, "AMONIA", planoAmonia != null, amonia.resultado() != null, amonia.erro(), planoAmonia == null ? null : amoniaId, json.createArrayNode());
            }
            var depAmonia = dependenciaAmonia(planoAmonia == null ? null : amoniaId, amonia);
            if (executar.contains("NO2")) {
                if (no2 != null) registrarMotor(no2Id, loteId, usuario.id(), instante, ciclo, revisao, "NO2", no2.versaoMotor(), no2.adaptacao(), no2.resultado(), no2.erro(), no2.invocacaoReal(), completarDependencias(no2.dependencias(), depAmonia), no2.subexecucoes(), snapshots);
                else salvarAvaliacao(loteId, "NO2", false, false, "NO₂ depende de Amônia válida no mesmo escopo. " + Objects.toString(amonia.erro(), ""), null, depAmonia);
            }
            if (executar.contains("NITRATE_LEACHING")) {
                registrarNitrogenio(nitrateId, loteId, usuario.id(), instante, ciclo, revisao, nitrogenio.nitrate(), snapshots, json.createArrayNode());
            }
            var depsN2o = depAmonia.deepCopy();
            var depNitrate = depsN2o.addObject().put("motor", "NITRATE_LEACHING").put("versaoMotor", MotorNitrateLeaching.VERSAO)
                    .put("campo", "resultado.nitratoTotalTecnicoKgNo3TalhaoAno").put("unidade", "kg NO3/ano").put("baseTemporal", "ANUAL")
                    .put("situacao", nitrogenio.nitrate().resultado() != null ? "ATUAL" : "BLOQUEADO");
            if (nitrogenio.nitrate().invocacaoReal()) depNitrate.put("snapshotId", nitrateId.toString());
            if (executar.contains("N2O_AR")) {
                registrarNitrogenio(n2oId, loteId, usuario.id(), instante, ciclo, revisao, nitrogenio.n2o(), snapshots, depsN2o);
            }
            if (executar.contains("CARBON_UPTAKE")) {
                if (carbon != null) registrarMotor(carbonId, loteId, usuario.id(), instante, ciclo, revisao, carbon.motor(), carbon.versaoMotor(), carbon.adaptacao(), carbon.resultado(), carbon.erro(), carbon.invocacaoReal(), json.createArrayNode(), carbon.subexecucoes(), snapshots);
                else if (carbonDeclarado) salvarAvaliacao(loteId, "CARBON_UPTAKE", "NAO_APLICAVEL", false, false, "Não há contexto de Carbon Uptake aplicável neste Documento.", null, json.createArrayNode());
                else salvarAvaliacao(loteId, "CARBON_UPTAKE", false, false, "Informe o contexto de produção fresca e sua fonte.", null, json.createArrayNode());
            }
            if (executar.contains("CO2_FOSSIL")) {
                if (co2 != null) registrarMotor(co2Id, loteId, usuario.id(), instante, ciclo, revisao, co2.motor(), co2.versaoMotor(), co2.adaptacao(), co2.resultado(), co2.erro(), co2.invocacaoReal(), json.createArrayNode(), co2.subexecucoes(), snapshots);
                else if (adaptadorCo2.ausenciaDeclarada(ciclo.documento(), revisao)) salvarAvaliacao(loteId, "CO2_FOSSIL", "NAO_APLICAVEL", false, false, "As aplicações de CO2 fóssil foram declaradas como não ocorridas.", null, json.createArrayNode());
                else salvarAvaliacao(loteId, "CO2_FOSSIL", false, false, "Informe uma fonte de CO2 fóssil ou declare sua ausência.", null, json.createArrayNode());
            }
            if (executar.contains("LUC_BRLUC")) {
                if (luc != null) registrarMotor(lucId, loteId, usuario.id(), instante, ciclo, revisao, luc.motor(), luc.versaoMotor(), luc.adaptacao(), luc.resultado(), luc.erro(), luc.invocacaoReal(), json.createArrayNode(), luc.subexecucoes(), snapshots);
                else salvarAvaliacao(loteId, "LUC_BRLUC", false, false, "Informe uma taxa externa BRLUC ou declare o dado pendente.", null, json.createArrayNode());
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
                    registrarMotor(biomassaId, loteId, usuario.id(), instante, ciclo, revisao, biomassa.motor(), biomassa.versaoMotor(), biomassa.adaptacao(), biomassa.resultado(), biomassa.erro(), true, json.createArrayNode(), biomassa.subexecucoes(), snapshots);
                } else if (planoBiomassa != null && planoBiomassa.declaradaNaoOcorrencia()) {
                    salvarAvaliacao(loteId, "BIOMASSA_QUEIMADA", "NAO_APLICAVEL", false, false, "A ocorrência de queima foi declarada como não ocorrida.", null, json.createArrayNode());
                } else {
                    salvarAvaliacao(loteId, "BIOMASSA_QUEIMADA", false, false, biomassa.erro() == null ? "Informe uma ocorrência canônica de queima para calcular Biomassa queimada." : biomassa.erro(), null, json.createArrayNode());
                }
            }
            if (executar.contains("FOSFORO_AGUA")) {
                registrarMotor(UUID.randomUUID(), loteId, usuario.id(), instante, ciclo, revisao, fosforo.motor(), fosforo.versaoMotor(), fosforo.adaptacao(), fosforo.resultado(), fosforo.erro(), fosforo.invocacaoReal(), json.createArrayNode(), fosforo.subexecucoes(), snapshots);
            }
            if (executar.contains("METAIS_PESADOS")) {
                registrarMotor(UUID.randomUUID(), loteId, usuario.id(), instante, ciclo, revisao, metais.motor(), metais.versaoMotor(), metais.adaptacao(), metais.resultado(), metais.erro(), metais.invocacaoReal(), json.createArrayNode(), metais.subexecucoes(), snapshots);
            }
            if (executar.contains("OPERACOES_AGRICOLAS")) {
                if (planoOperacoes != null)
                    registrarMotor(operacoesId, loteId, usuario.id(), instante, ciclo, revisao, "OPERACOES_AGRICOLAS", MotorOperacoesAgricolas.VERSAO,
                            planoOperacoes.adaptacao(), operacoes, erroOperacoes, operacoesInvocadas, json.createArrayNode(), List.of(), snapshots);
                else if (operacoesDeclaradas)
                    salvarAvaliacao(loteId, "OPERACOES_AGRICOLAS", false, false,
                            erroOperacoes == null ? "Operações agrícolas não puderam ser adaptadas." : erroOperacoes,
                            null, json.createArrayNode());
                else
                    salvarAvaliacao(loteId, "OPERACOES_AGRICOLAS", "NAO_APLICAVEL", false, false,
                            "O Documento não declarou operações agrícolas.", null, json.createArrayNode());
            }
            if (executar.contains("PESTICIDAS_PESTLCI")) {
                if (pestLci != null) registrarMotor(UUID.randomUUID(), loteId, usuario.id(), instante, ciclo, revisao,
                        pestLci.motor(), pestLci.versaoMotor(), pestLci.adaptacao(), pestLci.resultado(), pestLci.erro(), pestLci.invocacaoReal(),
                        json.createArrayNode(), List.of(), snapshots);
                else salvarAvaliacao(loteId, ExecucaoPestLciCiclo.MOTOR, "NAO_APLICAVEL", false, false,
                        "Não há aplicações de defensivos declaradas.", null, json.createArrayNode());
            }
            for (String motor : MOTORES) {
                ObjectNode avaliacao;
                if (!executar.contains(motor)) {
                    avaliacao = anteriores.get(motor).deepCopy();
                    jdbc.update("insert into avaliacoes_aplicabilidade (lote_id, motor, dados) values (?, ?, ?)", loteId, motor, escrever(avaliacao));
                } else {
                    avaliacao = (ObjectNode) jdbc.queryForObject("select dados from avaliacoes_aplicabilidade where lote_id = ? and motor = ?", (rs, n) -> ler(rs.getString(1)), loteId, motor);
                }
                avaliacao.set("assinatura", atualidade.assinatura(motor, documentoAtual, revisao.contexto()));
                jdbc.update("update avaliacoes_aplicabilidade set dados = ? where lote_id = ? and motor = ?", escrever(avaliacao), loteId, motor);
            }
            Map<String, JsonNode> parcelasAtuais = new HashMap<>();
            jdbc.query("select motor, dados from avaliacoes_aplicabilidade where lote_id = ?", rs -> {
                var id = snapshotId(ler(rs.getString(2)));
                if (id != null) parcelasAtuais.put(rs.getString(1), snapshot(id));
            }, loteId);
            var composicoes = composicoesAtuais(ciclo, parcelasAtuais);
            if (composicoes != null) lote.set("composicoesLegadas", composicoes);
            jdbc.update("update lotes_calculo set dados = ? where id = ?", escrever(lote), loteId);
            var concluido = ciclos.concluir(usuario, ciclo, revisao);
            comandos.auditar(cicloId, acao, usuario.id(), ciclo.versao(), concluido.versao(), Map.of("loteId", loteId, "snapshotIds", snapshots));
            return new Conclusao(concluido, lote);
        });
    }

    private <T> T resultado(JsonNode snapshot, Class<T> tipo) {
        return snapshot != null && "ATUAL".equals(snapshot.path("situacao").asText()) && snapshot.hasNonNull("resultado")
                ? json.convertValue(snapshot.path("resultado"), tipo) : null;
    }
    private ObjectNode composicoesAtuais(CiclosService.Ciclo ciclo, Map<String, JsonNode> parcelas) {
        var biomassa = parcelas.get("BIOMASSA_QUEIMADA");
        if (biomassa == null) return null;
        var no2 = parcelas.get("NO2"); var n2o = parcelas.get("N2O_AR");
        return projector.composicoesLegadas(ciclo, resultado(no2, No2Resultado.class), idDoSnapshot(no2),
                resultado(n2o, N2OArResultado.class), idDoSnapshot(n2o), resultado(biomassa, BiomassaQueimadaResultado.class),
                idDoSnapshot(biomassa), (ObjectNode) biomassa.path("adaptacao"));
    }
    private UUID idDoSnapshot(JsonNode snapshot) { return snapshot == null ? null : UUID.fromString(snapshot.path("id").asText()); }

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
        lote.putObject("versoesMotores").put("AMONIA", MotorAmoniaBr.VERSAO).put("NO2", MotorNo2.VERSAO).put("NITRATE_LEACHING", MotorNitrateLeaching.VERSAO).put("N2O_AR", MotorN2OAr.VERSAO)
                .put("BIOMASSA_QUEIMADA", MotorBiomassaQueimada.VERSAO)
                .put("CARBON_UPTAKE", com.agricycle.p03.emissoes.carbonouptake.MotorCarbonUptake.VERSAO)
                .put("CO2_FOSSIL", com.agricycle.p03.emissoes.co2fossil.MotorCo2Fossil.VERSAO)
                .put("LUC_BRLUC", com.agricycle.p03.emissoes.lucbrluc.MotorLucBrluc.VERSAO)
                .put("FOSFORO_AGUA", com.agricycle.p03.emissoes.fosforoagua.MotorFosforoAgua.VERSAO)
                .put("METAIS_PESADOS", com.agricycle.p03.emissoes.metaispesados.MotorMetaisPesados.VERSAO)
                .put("OPERACOES_AGRICOLAS", MotorOperacoesAgricolas.VERSAO);
        lote.putObject("versoesAdaptadores").put("AMONIA", AdaptadorAmoniaCiclo.VERSAO).put("NO2", AdaptadorNo2Ciclo.VERSAO).put("NITRATE_LEACHING", AdaptadorNitrogenioCiclo.VERSAO).put("N2O_AR", AdaptadorNitrogenioCiclo.VERSAO)
                .put("BIOMASSA_QUEIMADA", AdaptadorBiomassaQueimadaCiclo.VERSAO)
                .put("CARBON_UPTAKE", AdaptadorCarbonUptakeCiclo.VERSAO).put("CO2_FOSSIL", AdaptadorCo2FossilCiclo.VERSAO).put("LUC_BRLUC", AdaptadorLucBrlucCiclo.VERSAO).put("FOSFORO_AGUA", AdaptadorErosaoCiclo.VERSAO).put("METAIS_PESADOS", AdaptadorMetaisCiclo.VERSAO)
                .put("OPERACOES_AGRICOLAS", AdaptadorOperacoesCiclo.VERSAO);
        var dependencias = lote.putObject("dependencias");
        MOTORES.forEach(motor -> dependencias.set(motor, json.valueToTree(AtualidadeResultados.DEPENDENCIAS.getOrDefault(motor, List.of()))));
        lote.set("consumidoresVersionados", json.valueToTree(AtualidadeResultados.DEPENDENCIAS));
        lote.putObject("projecoesVersionadas").put("versao", "composicoes-legadas-v2")
                .set("dependencias", json.valueToTree(Map.of("D798", List.of("NO2", "BIOMASSA_QUEIMADA"), "D797", List.of("N2O_AR", "BIOMASSA_QUEIMADA"))));
        var catalogos = lote.putObject("versoesCatalogos").put("fatoresRegionais", revisao.contexto().path("versaoRegional").asText());
        ((ObjectNode) lote.path("versoesMotores")).put(ExecucaoPestLciCiclo.MOTOR, ExecucaoPestLciCiclo.VERSAO);
        ((ObjectNode) lote.path("versoesAdaptadores")).put(ExecucaoPestLciCiclo.MOTOR, ExecucaoPestLciCiclo.VERSAO);
        dependencias.putArray(ExecucaoPestLciCiclo.MOTOR);
        revisao.contexto().path("catalogos").fields().forEachRemaining(c -> catalogos.put(c.getKey(), c.getValue().path("versao").asText()));
        return lote;
    }
    private void registrarNitrogenio(UUID id, UUID loteId, UUID autorId, Instant instante, CiclosService.Ciclo ciclo,
            InventariosService.Revisao revisao, ExecucaoNitrogenioCiclo.MotorExecucao motor, List<UUID> snapshots, ArrayNode dependencias) {
        registrarMotor(id, loteId, autorId, instante, ciclo, revisao, motor.motor(), motor.versaoMotor(), motor.adaptacao(), motor.resultado(), motor.erro(), motor.invocacaoReal(), completarDependencias(motor.dependencias(), dependencias), motor.subexecucoes(), snapshots);
    }
    private void registrarMotor(UUID id, UUID loteId, UUID autorId, Instant instante, CiclosService.Ciclo ciclo,
            InventariosService.Revisao revisao, String motor, String versao, ObjectNode adaptacao, Object resultado,
            String erro, boolean invocado, ArrayNode dependencias, List<ObjectNode> subexecucoes, List<UUID> snapshots) {
        if (invocado) {
            if (adaptacao != null) adaptacao.set("dependencias", dependencias.deepCopy());
            salvarSnapshot(projector.snapshotMotor(id, loteId, autorId, instante, ciclo, revisao, motor, versao, adaptacao, resultado, erro, dependencias, subexecucoes));
            snapshots.add(id);
            if (resultado != null && erro == null) {
                if (ExecucaoPestLciCiclo.MOTOR.equals(motor))
                    projector.contribuicoesPestLci(id, ciclo, revisao, (JsonNode) resultado).forEach(this::salvarContribuicao);
                else if ("METAIS_PESADOS".equals(motor))
                    projector.contribuicoesMetais(id, ciclo, revisao, versao, (JsonNode) resultado).forEach(this::salvarContribuicao);
                else if (resultado instanceof BiomassaQueimadaResultado biomassa)
                    projector.contribuicoesBiomassa(id, ciclo, revisao, motor, versao, biomassa).forEach(this::salvarContribuicao);
                else if ("OPERACOES_AGRICOLAS".equals(motor) && resultado instanceof OperacoesAgricolasResultado operacoes)
                    projector.contribuicoesOperacoes(id, ciclo, revisao, versao, operacoes, adaptacao).forEach(this::salvarContribuicao);
                else salvarContribuicao(projector.contribuicaoMotor(id, ciclo, revisao, motor, versao, resultado, subexecucoes));
            }
        }
        salvarAvaliacao(loteId, motor, invocado, resultado != null && erro == null, erro, invocado ? id : null, dependencias);
    }
    private void salvarSnapshot(ObjectNode snapshot) {
        jdbc.update("insert into snapshots_motor (id, lote_id, motor, dados) values (?, ?, ?, ?)", UUID.fromString(snapshot.path("id").asText()), UUID.fromString(snapshot.path("loteId").asText()), snapshot.path("motor").asText(), escrever(snapshot));
    }
    private void salvarContribuicao(ObjectNode contribuicao) {
        jdbc.update("insert into contribuicoes_resultado (id, snapshot_id, dados) values (?, ?, ?)", UUID.fromString(contribuicao.path("id").asText()), UUID.fromString(contribuicao.path("snapshotId").asText()), escrever(contribuicao));
    }
    private void salvarAvaliacao(UUID loteId, String motor, boolean invocado, boolean sucesso, String erro, UUID snapshotId, ArrayNode dependencias) {
        salvarAvaliacao(loteId, motor, invocado ? "EXECUTADO" : "BLOQUEADO_POR_DEPENDENCIA", invocado, sucesso, erro, snapshotId, dependencias);
    }
    private void salvarAvaliacao(UUID loteId, String motor, String decisao, boolean invocado, boolean sucesso, String erro, UUID snapshotId, ArrayNode dependencias) {
        String situacao = "NAO_APLICAVEL".equals(decisao) ? "NAO_APLICAVEL" : invocado ? sucesso ? "ATUAL" : "COM_ERRO" : "PENDENTE";
        var avaliacao = json.createObjectNode().put("motor", motor).put("decisao", decisao)
                .put("situacao", situacao).put("versaoRegra", GRAFO)
                .put("motivo", sucesso ? "Cálculo concluído com as entradas e dependências desta versão do Ciclo." : Objects.toString(erro, "Dados necessários indisponíveis."))
                .put("orientacao", "Confira os dados e as fontes indicados para este cálculo.");
        if (snapshotId != null) avaliacao.put("snapshotId", snapshotId.toString());
        avaliacao.set("dependencias", dependencias);
        jdbc.update("insert into avaliacoes_aplicabilidade (lote_id, motor, dados) values (?, ?, ?)", loteId, motor, escrever(avaliacao));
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

    @Transactional
    public List<JsonNode> historico(UsuarioAutenticado usuario, UUID cicloId) {
        ciclos.revisaoDoCiclo(usuario, cicloId, false);
        return jdbc.query("select dados from lotes_calculo where ciclo_id = ? order by ciclo_versao", (rs, n) -> {
            ObjectNode lote = (ObjectNode) ler(rs.getString(1)); UUID id = UUID.fromString(lote.path("id").asText());
            lote.set("snapshots", json.valueToTree(jdbc.query("select dados from snapshots_motor where lote_id = ? order by motor", (s, i) -> ler(s.getString(1)), id)));
            lote.set("avaliacoes", json.valueToTree(jdbc.query("select dados from avaliacoes_aplicabilidade where lote_id = ? order by motor", (s, i) -> ler(s.getString(1)), id)));
            return lote;
        }, cicloId);
    }
    @Transactional
    public Previa previa(UsuarioAutenticado usuario, UUID revisaoId) {
        return previa(usuario, revisaoId, null, null, null);
    }
    @Transactional
    public Previa previa(UsuarioAutenticado usuario, UUID revisaoId, UUID filtroCiclo, String filtroMotor, String filtroProduto) {
        var revisao = ciclos.autorizarRevisao(usuario, revisaoId, false);
        List<ResumoCiclo> resumo = jdbc.query("select c.id, c.numero, c.estado, d.documento from ciclos c join documentos_ciclo d on d.ciclo_id = c.id and d.versao = c.documento_versao where c.revisao_id = ? order by c.numero",
                (rs, n) -> new ResumoCiclo(rs.getObject("id", UUID.class), rs.getInt("numero"), ler(rs.getString("documento")).path("nome").asText(), rs.getString("estado")), revisaoId);
        List<JsonNode> motores = new ArrayList<>(), contribuicoes = new ArrayList<>(), declaracoes = new ArrayList<>(), historicoExcluido = new ArrayList<>();
        List<String> capacidadesNaoIntegradas = new ArrayList<>(NAO_INTEGRADAS);
        for (var ciclo : resumo) {
            if ("DESCARTADO".equals(ciclo.estado())) continue;
            List<JsonNode> lotes = jdbc.query("select l.dados from lotes_calculo l join ciclos c on c.id = l.ciclo_id where c.id = ? and c.estado = 'CONCLUIDO' order by l.ciclo_versao desc fetch first 1 row only", (rs, n) -> ler(rs.getString(1)), ciclo.id());
            boolean anteriorAoPestLci = !lotes.isEmpty() && !lotes.get(0).path("versoesMotores").has(ExecucaoPestLciCiclo.MOTOR);
            String capacidadeAnterior = "PestLCI não avaliado em conclusões anteriores";
            if (anteriorAoPestLci && !capacidadesNaoIntegradas.contains(capacidadeAnterior)) capacidadesNaoIntegradas.add(capacidadeAnterior);
            Map<String, JsonNode> snapshots = new HashMap<>(), avaliacoes = new HashMap<>();
            Map<String, JsonNode> ultimosSucessos = new LinkedHashMap<>();
            jdbc.query("select s.dados from snapshots_motor s join lotes_calculo l on l.id = s.lote_id where l.ciclo_id = ? order by l.ciclo_versao desc", rs -> {
                var s = ler(rs.getString(1));
                if ("ATUAL".equals(s.path("situacao").asText())) ultimosSucessos.putIfAbsent(s.path("motor").asText(), s);
            }, ciclo.id());
            if (!lotes.isEmpty()) {
                UUID loteId = UUID.fromString(lotes.get(0).path("id").asText());
                var documento = json.valueToTree(ciclos.obter(usuario, ciclo.id()).documento());
                boolean declaracoesAtuais = !"RASCUNHO".equals(revisao.estado()) || !lotes.get(0).has("assinaturaDeclaracoes")
                        || lotes.get(0).path("assinaturaDeclaracoes").equals(atualidade.assinaturaDeclaracoes(documento, revisao.contexto()));
                lotes.get(0).path("declaracoesAmbientais").forEach(original -> {
                    ObjectNode d = original.deepCopy();
                    if (!declaracoesAtuais) { d.remove("contribuicao"); d.put("situacao", "DESATUALIZADO").put("bloqueiaPublicacao", true); }
                    if (d.has("contribuicao")) contribuicoes.add(d.path("contribuicao")); else declaracoes.add(d);
                });
                jdbc.query("select dados from avaliacoes_aplicabilidade where lote_id = ?", rs -> { JsonNode a = ler(rs.getString(1)); avaliacoes.put(a.path("motor").asText(), a); }, loteId);
                for (var entry : avaliacoes.entrySet()) {
                    var avaliacao = entry.getValue();
                    var idSnapshot = snapshotId(avaliacao);
                    JsonNode s = idSnapshot == null ? null : snapshot(idSnapshot);
                    boolean atual = !"RASCUNHO".equals(revisao.estado()) || atualidade.corresponde(avaliacao, entry.getKey(), documento, revisao.contexto());
                    // Lotes anteriores ao grafo seletivo seguem válidos apenas com documento e contexto idênticos.
                    if ("RASCUNHO".equals(revisao.estado()) && !avaliacao.has("assinatura") && s != null) atual = documento.equals(s.path("documento")) && revisao.contexto().equals(s.path("contextoRevisao"));
                    if (!atual) { ((ObjectNode) avaliacao).put("situacao", "DESATUALIZADO").put("motivo", "Entradas, contexto ou versão obrigatória mudaram. Recalcule o Ciclo."); continue; }
                    if (s != null) {
                        snapshots.put(entry.getKey(), s);
                        if ("ATUAL".equals(avaliacao.path("situacao").asText())) contribuicoes.addAll(jdbc.query("select dados from contribuicoes_resultado where snapshot_id = ?", (c, n) -> ler(c.getString(1)), idSnapshot));
                    }
                }
            }
            for (String nome : MOTORES) {
                // A leitura respeita o grafo congelado; não cria avaliação retroativa no lote histórico.
                if (anteriorAoPestLci && ExecucaoPestLciCiclo.MOTOR.equals(nome)) continue;
                var motor = json.createObjectNode().put("cicloId", ciclo.id().toString()).put("cicloNumero", ciclo.numero()).put("cicloNome", ciclo.nome()).put("motor", nome);
                JsonNode snapshot = snapshots.get(nome), avaliacao = avaliacoes.get(nome);
                if (avaliacao != null) {
                    motor.put("situacao", avaliacao.path("situacao").asText(snapshot == null ? "PENDENTE" : snapshot.path("situacao").asText()));
                    motor.set("motivo", avaliacao.path("motivo")); motor.set("orientacao", avaliacao.path("orientacao"));
                    motor.set("dependencias", avaliacao.path("dependencias")); motor.set("avaliacao", avaliacao);
                } else motor.put("situacao", snapshot == null ? "PENDENTE" : snapshot.path("situacao").asText())
                        .put("motivo", "RASCUNHO".equals(ciclo.estado()) ? "O Ciclo está em rascunho; seus resultados não entram na prévia." : "Não há avaliação deste motor na versão atual do Ciclo.")
                        .put("orientacao", "RASCUNHO".equals(ciclo.estado()) ? "Conclua o preenchimento e confirme a conclusão do Ciclo." : "Confira o histórico de resultados do Ciclo.");
                if (snapshot != null) {
                    motor.set("snapshotAtual", snapshot);
                    if ("BIOMASSA_QUEIMADA".equals(nome)) {
                        var composicoes = "RASCUNHO".equals(revisao.estado()) ? composicoesAtuais(ciclos.obter(usuario, ciclo.id()), snapshots)
                                : lotes.get(0).path("composicoesLegadas").isMissingNode() ? snapshot.path("adaptacao").path("composicoesLegadas") : lotes.get(0).path("composicoesLegadas");
                        motor.set("composicoesLegadas", composicoes);
                    }
                }
                JsonNode ultimoSucesso = ultimosSucessos.get(nome);
                if (ultimoSucesso != null && !ultimoSucesso.path("id").equals(motor.path("snapshotAtual").path("id"))) {
                    motor.set("ultimoSucessoConhecido", ultimoSucesso);
                    if (snapshot == null && avaliacao == null) motor.put("situacao", "DESATUALIZADO");
                    historicoExcluido.add(json.createObjectNode().put("cicloId", ciclo.id().toString()).put("motor", nome)
                            .put("motivo", "O último sucesso não corresponde à versão ou ao contexto corrente do Ciclo.").set("snapshot", ultimoSucesso));
                }
                motores.add(motor);
            }
        }
        contribuicoes.sort(Comparator.comparing((JsonNode c) -> c.path("motor").asText()).thenComparing(c -> c.path("cicloId").asText())
                .thenComparing(c -> c.path("codigoFluxo").asText()).thenComparing(c -> c.path("id").asText()));
        List<String> bloqueios = new ArrayList<>();
        if (!capacidadesNaoIntegradas.isEmpty()) bloqueios.add("CAPACIDADES_NAO_INTEGRADAS");
        if (declaracoes.stream().anyMatch(d -> d.path("bloqueiaPublicacao").asBoolean())) bloqueios.add("MAPEAMENTO_RESIDUOS_PENDENTE");
        if (motores.stream().anyMatch(m -> "COM_ERRO".equals(m.path("situacao").asText()))) bloqueios.add("MOTOR_COM_ERRO");
        if (motores.stream().anyMatch(m -> Set.of("PENDENTE", "BLOQUEADO").contains(m.path("situacao").asText()))) bloqueios.add("MOTORES_PENDENTES");
        if (motores.stream().anyMatch(m -> "MAPEAMENTO_DIESEL_BX_PENDENTE".equals(m.path("snapshotAtual").path("adaptacao").path("mapeamentoDieselBx").path("codigoBloqueio").asText())))
            bloqueios.add("MAPEAMENTO_DIESEL_BX_PENDENTE");
        if (contribuicoes.stream().noneMatch(ConsolidacaoPrevia::validada)) bloqueios.add("SEM_CONTRIBUICOES_NUMERICAS");
        if (contribuicoes.stream().anyMatch(c -> !ConsolidacaoPrevia.validada(c))) bloqueios.add("CONTRIBUICOES_NAO_VALIDADAS");
        if (motores.stream().anyMatch(m -> "DESATUALIZADO".equals(m.path("situacao").asText()))) bloqueios.add("MOTORES_DESATUALIZADOS");
        if (motores.stream().anyMatch(m -> ExecucaoPestLciCiclo.BLOQUEIO.equals(m.path("snapshotAtual").path("adaptacao").path("codigoBloqueio").asText())))
            bloqueios.add(ExecucaoPestLciCiclo.BLOQUEIO);
        if (resumo.stream().anyMatch(c -> "RASCUNHO".equals(c.estado()))) bloqueios.add("CICLOS_EM_RASCUNHO");
        var perfilLegado = json.createObjectNode();
        var fluxos = perfilLegado.putArray("fluxos");
        contribuicoes.stream().filter(c -> "RESIDUO_SOLIDO".equals(c.path("tipo").asText())).forEach(c ->
                fluxos.addObject().put("codigoFluxo", c.path("codigoFluxo").asText()).put("nome", c.path("substancia").asText()));
        perfilLegado.put("quantidadeFluxos", fluxos.size());
        var bloqueiosLegados = perfilLegado.putArray("bloqueios");
        if (fluxos.size() > 5) bloqueiosLegados.add("LIMITE_RESIDUOS_LEGADO_EXCEDIDO");
        Set<String> ciclosSelecionados = new HashSet<>();
        for (var ciclo : resumo) {
            if (filtroCiclo != null && !filtroCiclo.equals(ciclo.id())) continue;
            if (filtroProduto != null && !filtroProduto.isBlank() && !filtroProduto.equals(ciclos.obter(usuario, ciclo.id()).documento().culturaCodigo())) continue;
            ciclosSelecionados.add(ciclo.id().toString());
        }
        contribuicoes.removeIf(c -> !ciclosSelecionados.contains(c.path("cicloId").asText()) || !motorSelecionado(filtroMotor, c.path("motor").asText()));
        motores.removeIf(m -> !ciclosSelecionados.contains(m.path("cicloId").asText()) || !motorSelecionado(filtroMotor, m.path("motor").asText()));
        declaracoes.removeIf(d -> !ciclosSelecionados.contains(d.path("cicloId").asText()) || !motorSelecionado(filtroMotor, ""));
        historicoExcluido.removeIf(h -> !ciclosSelecionados.contains(h.path("cicloId").asText()) || !motorSelecionado(filtroMotor, h.path("motor").asText()));
        var validas = contribuicoes.stream().filter(ConsolidacaoPrevia::validada).toList();
        var provisorias = contribuicoes.stream().filter(c -> "PROVISORIO".equals(c.path("mapeamento").asText())).toList();
        var excluidas = contribuicoes.stream().filter(c -> !ConsolidacaoPrevia.validada(c) && !"PROVISORIO".equals(c.path("mapeamento").asText())).toList();
        var contagens = json.createObjectNode();
        for (String estado : List.of("CONCLUIDO", "RASCUNHO", "DESCARTADO")) contagens.put("ciclos" + estado, resumo.stream().filter(c -> ciclosSelecionados.contains(c.id().toString()) && estado.equals(c.estado())).count());
        contagens.put("ciclosIncluidos", validas.stream().map(c -> c.path("cicloId").asText()).distinct().count());
        for (String estado : List.of("ATUAL", "PENDENTE", "COM_ERRO", "DESATUALIZADO", "NAO_APLICAVEL", "BLOQUEADO")) contagens.put("motores" + estado, motores.stream().filter(m -> estado.equals(m.path("situacao").asText())).count());
        contagens.put("motoresIncluidos", validas.stream().filter(c -> c.has("snapshotId")).map(c -> c.path("snapshotId").asText()).distinct().count());
        contagens.put("mapeamentosAusentes", excluidas.size()).put("mapeamentosProvisorios", provisorias.size());
        return new Previa(revisaoId, revisao.versao(), resumo, motores, contribuicoes, capacidadesNaoIntegradas, bloqueios, declaracoes, perfilLegado,
                revisao, contagens, new ConsolidacaoPrevia(json).consolidar(validas), provisorias, excluidas, historicoExcluido,
                validas.isEmpty() ? List.of("SEM_CONTRIBUICOES_NUMERICAS") : List.of());
    }
    private boolean motorSelecionado(String filtro, String motor) { return filtro == null || filtro.isBlank() || filtro.equals(motor) || ("DECLARACOES".equals(filtro) && motor.isBlank()); }
    private String escrever(Object objeto) { try { return json.writeValueAsString(objeto); } catch (java.io.IOException e) { throw new IllegalStateException("Resultado não serializável", e); } }
    private JsonNode ler(String valor) { try { return json.readTree(valor); } catch (java.io.IOException e) { throw new IllegalStateException("Resultado persistido ilegível", e); } }
    public record Conclusao(CiclosService.Ciclo ciclo, JsonNode lote) { }
    public record ResumoCiclo(UUID id, int numero, String nome, String estado) { }
    public record Previa(UUID revisaoId, long revisaoVersao, List<ResumoCiclo> resumoCiclos, List<JsonNode> motores, List<JsonNode> contribuicoes, List<String> capacidadesNaoIntegradas, List<String> bloqueiosPublicacao, List<JsonNode> declaracoesSemProjecao, JsonNode projecaoLegadaResiduos, InventariosService.Revisao revisao, JsonNode contagens, List<JsonNode> subtotalValidado,
            List<JsonNode> estimativaProvisoria, List<JsonNode> contribuicoesExcluidas, List<JsonNode> historicoResultadosExcluidos, List<String> orientacoes) { }
}
