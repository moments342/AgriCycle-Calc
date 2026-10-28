package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.MensagemCalculo;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.emissoes.biomassaqueimada.BiomassaQueimadaResultado;
import com.agricycle.p03.emissoes.biomassaqueimada.MotorBiomassaQueimada;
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
    private final LeituraResultadosCiclo leitura;
    private static final List<String> MOTORES = MotorCiclo.codigos();
    private static final List<String> NAO_INTEGRADAS = List.of();
    private final ExecucaoPestLciCiclo executorPestLci;
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final ComandosTrabalho comandos;
    private final CiclosService ciclos;
    private final ResultadosCicloProjector projector;
    private final ModuloNitrogenioCiclo moduloNitrogenio;
    private final ModuloCarbonoCiclo moduloCarbono;
    private final ModuloQueimaCiclo moduloQueima;
    private final ModuloFosforoMetaisCiclo moduloFosforoMetais;
    public LoteCalculo(JdbcTemplate jdbc, ObjectMapper json, ComandosTrabalho comandos, CiclosService ciclos,
            ResultadosCicloProjector projector,
            ModuloNitrogenioCiclo moduloNitrogenio,
            ModuloCarbonoCiclo moduloCarbono,
            ModuloQueimaCiclo moduloQueima, ModuloFosforoMetaisCiclo moduloFosforoMetais, ExecucaoPestLciCiclo executorPestLci, AtualidadeResultados atualidade, LeituraResultadosCiclo leitura) {
        this.atualidade = atualidade;
        this.leitura = leitura;
        this.executorPestLci = executorPestLci;
        this.moduloFosforoMetais = moduloFosforoMetais;
        this.jdbc = jdbc; this.json = json; this.comandos = comandos; this.ciclos = ciclos;
        this.projector = projector; this.moduloNitrogenio = moduloNitrogenio;
        this.moduloCarbono = moduloCarbono; this.moduloQueima = moduloQueima;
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
            var documentoAtual = json.valueToTree(ciclo.documento());
            var anteriores = leitura.paraReuso(cicloId, documentoAtual, revisao.contexto());
            var executar = atualidade.fecharDependentes(anteriores.motoresAfetados());
            if (recalculo && executar.isEmpty())
                throw new ApiException(HttpStatus.CONFLICT, "Todos os cálculos aplicáveis já estão atualizados. Você pode consultar a prévia; não há resultados para recalcular agora.");
            UUID loteId = UUID.randomUUID();
            UUID biomassaId = UUID.randomUUID(), carbonId = UUID.randomUUID(), co2Id = UUID.randomUUID(), lucId = UUID.randomUUID();
            Instant instante = Instant.now();
            var familia = moduloNitrogenio.executar(ciclo.documento(), revisao, selecionarNitrogenio(executar, anteriores));
            var carbono = moduloCarbono.executar(ciclo.documento(), revisao, executar);
            var planoCarbon = carbono.planoCarbon(); var carbon = carbono.carbon();
            var planoCo2 = carbono.planoCo2(); var co2 = carbono.co2();
            var planoLuc = carbono.planoLuc(); var luc = carbono.luc();
            boolean lucDeclarado = carbono.lucDeclarado();
            var queima = moduloQueima.executar(ciclo.documento(), revisao, executar.contains("BIOMASSA_QUEIMADA"));
            var planoBiomassa = queima.plano();
            var biomassa = queima.tentativa();
            var fosforoMetais = moduloFosforoMetais.executar(ciclo.documento(), revisao, executar);
            var fosforo = fosforoMetais.fosforo();
            var metais = fosforoMetais.metais();
            var pestLci = executar.contains(ExecucaoPestLciCiclo.MOTOR) ? executorPestLci.executar(ciclo.documento(), revisao) : null;
            if (anteriores.semAvaliacoes() && pestLci == null && !familia.temTentativa() && !metais.invocacaoReal() && !fosforo.invocacaoReal()
                    && planoCarbon == null && planoCo2 == null && planoLuc == null && !biomassa.invocacaoReal())
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        ciclo.documento().erosao() != null ? fosforo.erro()
                        : ciclo.documento().metais() != null ? metais.erro()
                        : familia.motivoSemTentativa());
            long documentoVersao = jdbc.queryForObject("select documento_versao from ciclos where id = ?", Long.class, cicloId);
            var lote = novoLote(loteId, ciclo, revisao, usuario, comando, documentoVersao, instante);
            lote.set("declaracoesAmbientais", json.createArrayNode());
            lote.set("assinaturaDeclaracoes", atualidade.assinaturaDeclaracoes(documentoAtual, revisao.contexto()));
            var registro = new RegistroLote(loteId, ciclo, revisao, usuario.id(), instante, lote);
            familia.desfechos().forEach(registro::registrarNitrogenio);
            if (executar.contains("CARBON_UPTAKE")) {
                if (carbon != null) registro.registrarMotor(carbonId, carbon.motor(), carbon.versaoMotor(), carbon.adaptacao(), carbon.resultado(), carbon.erro(), carbon.invocacaoReal(), json.createArrayNode(), carbon.subexecucoes());
                else registro.salvarAvaliacao("CARBON_UPTAKE", "NAO_APLICAVEL", false, false, "Os dados deste Ciclo não indicam uma produção aplicável ao cálculo de remoção de carbono.", null, json.createArrayNode());
            }
            if (executar.contains("CO2_FOSSIL")) {
                if (co2 != null) registro.registrarMotor(co2Id, co2.motor(), co2.versaoMotor(), co2.adaptacao(), co2.resultado(), co2.erro(), co2.invocacaoReal(), json.createArrayNode(), co2.subexecucoes());
                else if (moduloCarbono.ausenciaDeclarada(ciclo.documento(), revisao)) registro.salvarAvaliacao("CO2_FOSSIL", "NAO_APLICAVEL", false, false, "As aplicações de CO2 fóssil foram declaradas como não ocorridas.", null, json.createArrayNode());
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
                                ciclo, familia.no2().resultado(), familia.no2().snapshotId(),
                                familia.n2o().resultado(), familia.n2o().snapshotId(),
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

    private SelecaoNitrogenio selecionarNitrogenio(Set<String> executar, LeituraResultadosCiclo.Reuso anteriores) {
        var selecao = new EnumMap<MotorCiclo, SelecaoNitrogenio.Decisao>(MotorCiclo.class);
        for (var motor : SelecaoNitrogenio.MOTORES) {
            selecao.put(motor, executar.contains(motor.name()) ? new SelecaoNitrogenio.Calcular(UUID.randomUUID())
                    : new SelecaoNitrogenio.Preservar(anteriores.snapshotId(motor.name()), anteriores.snapshot(motor.name())));
        }
        return new SelecaoNitrogenio(selecao);
    }
    private UUID snapshotId(JsonNode avaliacao) {
        return avaliacao != null && avaliacao.hasNonNull("snapshotId") ? UUID.fromString(avaliacao.path("snapshotId").asText()) : null;
    }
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
        for (var motor : MotorCiclo.ativos()) {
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

    private String escrever(Object objeto) { try { return json.writeValueAsString(objeto); } catch (java.io.IOException e) { throw new IllegalStateException("Resultado não serializável", e); } }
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

        private void persistir(LeituraResultadosCiclo.Reuso anteriores, Set<String> executar, JsonNode documento) {
            Map<String, JsonNode> parcelas = new HashMap<>();
            for (String motor : MOTORES) {
                if (!executar.contains(motor)) avaliacoes.put(motor, anteriores.avaliacao(motor).deepCopy());
                var avaliacao = avaliacoes.get(motor);
                if (avaliacao == null) throw new IllegalStateException("Lote sem desfecho para " + motor);
                avaliacao.set("assinatura", atualidade.assinatura(motor, documento, revisao.contexto()));
                var id = snapshotId(avaliacao);
                if (id != null) parcelas.put(motor, snapshots.containsKey(id) ? snapshots.get(id) : anteriores.snapshot(motor));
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

        private void registrarNitrogenio(EntregaNitrogenio.Desfecho desfecho) {
            switch (desfecho) {
                case EntregaNitrogenio.TentativaAmonia tentativa -> {
                    salvarSnapshot(projector.snapshot(tentativa.snapshotId(), loteId, autorId, instante, ciclo, revisao,
                            tentativa.adaptacao(), tentativa.resultado(), tentativa.erro(), tentativa.subexecucoes()));
                    if (tentativa.resultado() != null) salvarContribuicao(projector.contribuicao(tentativa.snapshotId(),
                            ciclo, revisao, tentativa.adaptacao(), tentativa.resultado().totalKgNh3Talhao()));
                    salvarAvaliacao(tentativa.motor().name(), true, tentativa.resultado() != null, tentativa.erro(),
                            tentativa.snapshotId(), tentativa.dependencias());
                }
                case EntregaNitrogenio.TentativaCalculada tentativa -> registrarMotor(tentativa.snapshotId(),
                        tentativa.motor().name(), tentativa.versaoMotor(), tentativa.adaptacao(), tentativa.resultado(),
                        tentativa.erro(), true, tentativa.dependencias(), tentativa.subexecucoes());
                case EntregaNitrogenio.SemTentativa bloqueio -> salvarAvaliacao(bloqueio.motor().name(),
                        false, false, bloqueio.erro(), null, bloqueio.dependencias());
            }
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
