package com.agricycle.p03.trabalho;

import com.agricycle.p03.emissoes.amonia.AmoniaResultado;
import com.agricycle.p03.emissoes.nitrateleaching.NitrateLeachingResultado;
import com.agricycle.p03.emissoes.no2.No2Resultado;
import com.agricycle.p03.emissoes.n2oar.N2OArResultado;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import static com.agricycle.p03.trabalho.MotorCiclo.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Exercita a interface da família: decisões externas, desfechos e referências observáveis. */
class ModuloNitrogenioCicloTest {
    private final ObjectMapper json = new ObjectMapper();
    private final ModuloAmoniaCiclo amonia = mock(ModuloAmoniaCiclo.class);
    private final AdaptadorNitrogenioCiclo adaptador = mock(AdaptadorNitrogenioCiclo.class);
    private final ExecucaoNitrogenioCiclo executor = mock(ExecucaoNitrogenioCiclo.class);
    private final AdaptadorNo2Ciclo adaptadorNo2 = mock(AdaptadorNo2Ciclo.class);
    private final ExecucaoNo2Ciclo executorNo2 = mock(ExecucaoNo2Ciclo.class);
    private final ModuloNitrogenioCiclo familia = new ModuloNitrogenioCiclo(amonia, adaptador, executor,
            adaptadorNo2, executorNo2, json);
    private final DocumentoAgricola documento = mock(DocumentoAgricola.class);
    private final InventariosService.Revisao revisao = mock(InventariosService.Revisao.class);

    @Test
    void preservacaoIntegralNaoExecutaMotoresENaoProduzNovosDesfechos() {
        var escolhas = escolhas(Set.of());
        var no2 = (SelecaoNitrogenio.Preservar) escolhas.get(NO2);
        var n2o = (SelecaoNitrogenio.Preservar) escolhas.get(N2O_AR);
        var entrega = familia.executar(documento, revisao, new SelecaoNitrogenio(escolhas));

        assertThat(entrega.desfechos()).isEmpty();
        assertThat(entrega.temTentativa()).isFalse();
        assertThat(entrega.no2().snapshotId()).isEqualTo(no2.snapshotId());
        assertThat(entrega.no2().resultado().emissaoNo2KgTalhao()).isEqualByComparingTo("12.5");
        assertThat(entrega.n2o().snapshotId()).isEqualTo(n2o.snapshotId());
        assertThat(entrega.n2o().resultado().n2oTotalKg()).isEqualByComparingTo("7.5");
        verifyNoInteractions(amonia, adaptador, executor, adaptadorNo2, executorNo2);
    }

    @Test
    void recalculoParcialLigaIdsReservadosEHistoricosSemRecriarResultadosPreservados() {
        var escolhas = escolhas(Set.of(NITRATE_LEACHING, N2O_AR));
        prepararAmonia(true);
        prepararNitrogenio(resultado(NITRATE_LEACHING, true, null), resultado(N2O_AR, true, null));
        var selecao = new SelecaoNitrogenio(escolhas);
        var entrega = familia.executar(documento, revisao, selecao);

        assertThat(entrega.desfechos()).extracting(EntregaNitrogenio.Desfecho::motor)
                .containsExactly(NITRATE_LEACHING, N2O_AR);
        var n2o = (EntregaNitrogenio.TentativaCalculada) entrega.desfechos().get(1);
        assertThat(n2o.snapshotId()).isEqualTo(escolhas.get(N2O_AR).snapshotId());
        assertThat(n2o.dependencias().get(0).path("snapshotId").asText()).isEqualTo(escolhas.get(AMONIA).snapshotId().toString());
        assertThat(n2o.dependencias().get(1).path("snapshotId").asText()).isEqualTo(escolhas.get(NITRATE_LEACHING).snapshotId().toString());
        assertThat(entrega.no2().snapshotId()).isEqualTo(escolhas.get(NO2).snapshotId());
        assertThat(entrega.n2o().snapshotId()).isEqualTo(escolhas.get(N2O_AR).snapshotId());
        assertThat(entrega.n2o().resultado().n2oTotalKg()).isEqualByComparingTo("7.5");
        verifyNoInteractions(executorNo2);

        // A projeção pode completar suas cópias sem modificar a entrega científica.
        n2o.dependencias().removeAll();
        n2o.adaptacao().put("alteracaoExterna", true);
        assertThat(n2o.dependencias()).hasSize(2);
        assertThat(n2o.adaptacao().has("alteracaoExterna")).isFalse();
        assertThatThrownBy(() -> entrega.desfechos().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void amoniaBloqueadaPreservaTentativaDeNitratoSemFabricarSnapshotsDependentes() {
        prepararAmonia(false);
        prepararNitrogenio(resultado(NITRATE_LEACHING, true, null), resultado(N2O_AR, false, "Amônia indisponível"));
        var selecao = new SelecaoNitrogenio(escolhas(Set.copyOf(SelecaoNitrogenio.MOTORES)));
        var entrega = familia.executar(documento, revisao, selecao);

        assertThat(entrega.desfechos()).hasSize(4);
        assertThat(entrega.desfechos().stream().filter(d -> d instanceof EntregaNitrogenio.TentativaCalculada))
                .extracting(EntregaNitrogenio.Desfecho::motor).containsExactly(NITRATE_LEACHING);
        assertThat(entrega.desfechos().stream().filter(d -> d instanceof EntregaNitrogenio.SemTentativa))
                .extracting(EntregaNitrogenio.Desfecho::motor).containsExactly(AMONIA, NO2, N2O_AR);
        assertThat(entrega.no2().snapshotId()).isNull();
        assertThat(entrega.n2o().snapshotId()).isNull();
        assertThat(entrega.temTentativa()).isTrue();
        verifyNoInteractions(executorNo2);
    }

    @Test
    void tentativaComErroConservaSuaReferenciaSemRecuperarSucessoAntigo() {
        var escolhas = escolhas(Set.of(NO2));
        prepararAmonia(true);
        when(adaptadorNo2.aplicavel(documento)).thenReturn(true);
        when(executorNo2.executar(any(), any(), eq(documento))).thenReturn(new ExecucaoNo2Ciclo.MotorExecucao(
                "NO2", NO2.versaoMotor(), json.createObjectNode(), json.createArrayNode(), List.of(), null, "Erro no recorte", true));
        var entrega = familia.executar(documento, revisao, new SelecaoNitrogenio(escolhas));

        assertThat(entrega.desfechos()).singleElement().isInstanceOf(EntregaNitrogenio.TentativaCalculada.class);
        assertThat(entrega.no2().snapshotId()).isEqualTo(escolhas.get(NO2).snapshotId());
        assertThat(entrega.no2().resultado()).isNull();
        assertThat(entrega.n2o().resultado().n2oTotalKg()).isEqualByComparingTo("7.5");
        verifyNoInteractions(adaptador, executor);
    }

    @Test
    void ausenciaDeSnapshotPreservadoNaoAutorizaExecutarFornecedor() {
        var escolhas = escolhas(Set.of(N2O_AR));
        escolhas.put(AMONIA, new SelecaoNitrogenio.Preservar(null, null));
        escolhas.put(NITRATE_LEACHING, new SelecaoNitrogenio.Preservar(null, null));
        var entrega = familia.executar(documento, revisao, new SelecaoNitrogenio(escolhas));

        assertThat(entrega.desfechos()).singleElement().isInstanceOf(EntregaNitrogenio.SemTentativa.class);
        assertThat(entrega.n2o().snapshotId()).isNull();
        assertThat(entrega.n2o().resultado()).isNull();
        assertThat(entrega.temTentativa()).isFalse();
        verifyNoInteractions(amonia, adaptador, executor, adaptadorNo2, executorNo2);
    }

    @Test
    void selecaoMaterializadaIsolaOsDadosRecebidosDeAlteracoesPosteriores() {
        var escolhas = escolhas(Set.of());
        UUID id = UUID.randomUUID();
        var original = snapshot(NO2);
        var preservado = new SelecaoNitrogenio.Preservar(id, original);
        escolhas.put(NO2, preservado);
        var selecao = new SelecaoNitrogenio(escolhas);
        original.withObject("/resultado").put("emissaoNo2KgTalhao", 999);
        ((ObjectNode) preservado.snapshot()).remove("resultado");
        escolhas.clear();

        var entrega = familia.executar(documento, revisao, selecao);
        assertThat(entrega.no2().snapshotId()).isEqualTo(id);
        assertThat(entrega.no2().resultado().emissaoNo2KgTalhao()).isEqualByComparingTo("12.5");
    }

    @Test
    void falhaInesperadaPropagaParaRollbackDoLote() {
        var falha = new IllegalStateException("Snapshot estruturalmente ilegível");
        when(amonia.executar(eq(documento), eq(revisao), nullable(JsonNode.class))).thenThrow(falha);
        assertThatThrownBy(() -> familia.executar(documento, revisao,
                new SelecaoNitrogenio(escolhas(Set.copyOf(SelecaoNitrogenio.MOTORES))))).isSameAs(falha);
        verifyNoInteractions(executor, executorNo2);
    }

    private EnumMap<MotorCiclo, SelecaoNitrogenio.Decisao> escolhas(Set<MotorCiclo> executar) {
        var resultado = new EnumMap<MotorCiclo, SelecaoNitrogenio.Decisao>(MotorCiclo.class);
        for (var motor : SelecaoNitrogenio.MOTORES) {
            UUID id = UUID.randomUUID();
            resultado.put(motor, executar.contains(motor) ? new SelecaoNitrogenio.Calcular(id)
                    : new SelecaoNitrogenio.Preservar(id, snapshot(motor)));
        }
        return resultado;
    }

    private ObjectNode snapshot(MotorCiclo motor) {
        var snapshot = json.createObjectNode().put("situacao", "ATUAL");
        var resultado = snapshot.putObject("resultado").put("versaoMotor", motor.versaoMotor());
        if (motor == NO2) resultado.put("emissaoNo2KgTalhao", "12.5");
        if (motor == N2O_AR) resultado.put("n2oTotalKg", "7.5");
        return snapshot;
    }

    private void prepararAmonia(boolean valida) {
        var resultado = valida ? json.convertValue(snapshot(AMONIA).path("resultado"), AmoniaResultado.class) : null;
        when(amonia.executar(eq(documento), eq(revisao), nullable(JsonNode.class))).thenReturn(
                new ModuloAmoniaCiclo.Preparacao(valida ? new AdaptadorAmoniaCiclo.Plano(null, List.of()) : null,
                        new ExecucaoAmoniaCiclo.Tentativa(resultado, valida ? null : "Falta clima", List.of())));
    }

    private void prepararNitrogenio(ExecucaoNitrogenioCiclo.MotorExecucao nitrate, ExecucaoNitrogenioCiclo.MotorExecucao n2o) {
        when(executor.executar(nullable(AdaptadorNitrogenioCiclo.Plano.class), any(), any(), nullable(JsonNode.class), anyBoolean()))
                .thenReturn(new ExecucaoNitrogenioCiclo.Resultado(nitrate, n2o));
    }

    private ExecucaoNitrogenioCiclo.MotorExecucao resultado(MotorCiclo motor, boolean invocado, String erro) {
        Object resultado = erro != null ? null : motor == N2O_AR
                ? json.convertValue(snapshot(motor).path("resultado"), N2OArResultado.class)
                : json.convertValue(snapshot(motor).path("resultado"), NitrateLeachingResultado.class);
        return new ExecucaoNitrogenioCiclo.MotorExecucao(motor.name(), motor.versaoMotor(), json.createObjectNode(),
                json.createArrayNode(), List.of(), resultado, erro, invocado);
    }
}
