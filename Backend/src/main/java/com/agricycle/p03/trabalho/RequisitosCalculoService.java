package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static com.agricycle.p03.trabalho.RequisitosCalculo.*;

@Service
public class RequisitosCalculoService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final InventariosService inventarios;
    private final RequisitosAmoniaCiclo amonia;
    private final RequisitosNitrogenioCiclo nitrogenio;
    private final RequisitosOperacoesCiclo operacoes;
    private final RequisitosFosforoMetaisCiclo fosforoMetais;
    private final RequisitosCarbonoCiclo carbono;
    private final RequisitosQueimaCiclo queima;
    private final RequisitosPestLciCiclo pestLci;
    private final RequisitosResiduosCiclo residuos;
    private final LeituraResultadosCiclo leitura;

    public RequisitosCalculoService(JdbcTemplate jdbc, ObjectMapper json, InventariosService inventarios,
            RequisitosAmoniaCiclo amonia, RequisitosNitrogenioCiclo nitrogenio, RequisitosCarbonoCiclo carbono,
            LeituraResultadosCiclo leitura, RequisitosQueimaCiclo queima, RequisitosOperacoesCiclo operacoes,
            RequisitosFosforoMetaisCiclo fosforoMetais, RequisitosPestLciCiclo pestLci, RequisitosResiduosCiclo residuos) {
        this.jdbc = jdbc; this.json = json; this.inventarios = inventarios; this.amonia = amonia; this.leitura = leitura;
        this.residuos = residuos; this.pestLci = pestLci; this.fosforoMetais = fosforoMetais;
        this.operacoes = operacoes; this.nitrogenio = nitrogenio; this.carbono = carbono; this.queima = queima;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public RequisitosCalculo consultar(UsuarioAutenticado usuario, UUID id) {
        var encontrados = jdbc.query("select c.revisao_id, c.versao, c.estado, d.documento from ciclos c join documentos_ciclo d on d.ciclo_id = c.id and d.versao = c.documento_versao where c.id = ?",
                (rs, n) -> new Salvo(rs.getObject(1, UUID.class), rs.getLong(2), rs.getString(3), ler(rs.getString(4))), id);
        if (encontrados.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "Não encontramos este Ciclo.");
        var salvo = encontrados.get(0);
        var consulta = inventarios.revisaoParaDiagnostico(usuario, salvo.revisaoId());
        var revisao = consulta.revisao();
        int schema = salvo.documento().path("schemaVersao").asInt();
        boolean historico = !"RASCUNHO".equals(revisao.estado()) || !"RASCUNHO".equals(salvo.estado());
        boolean legado = schema < 10;
        var leituraAtual = leitura.paraOrientacao(id, salvo.estado(), salvo.documento(), revisao);
        List<Calculo> calculos = new ArrayList<>();
        var documento = !historico && !legado ? json.convertValue(salvo.documento(), DocumentoAgricola.class) : null;
        var familia = documento == null ? Map.<MotorCiclo, RequisitosNitrogenioCiclo.Avaliacao>of() : nitrogenio.avaliar(documento, revisao, leituraAtual.situacoes(), leituraAtual.avaliacoes());
        var familiaCarbono = documento == null ? Map.<MotorCiclo, RequisitosCarbonoCiclo.Avaliacao>of() : carbono.avaliar(documento, revisao);
        var requisitosFosforoMetais = documento == null ? Map.<MotorCiclo, RequisitosFosforoMetaisCiclo.Avaliacao>of() : fosforoMetais.avaliar(documento, revisao);
        for (var motor : MotorCiclo.values()) {
            String resultado = leituraAtual.situacoes().get(motor.name());
            String cobertura = historico ? "HISTORICO_PRESERVADO" : legado ? "LEGADO" : "NAO_DISPONIVEL";
            String aplicabilidade = "NAO_AVALIADA", dados = "NAO_AVALIADOS";
            String motivo = historico ? "Consulte o resultado registrado; o histórico não recebe requisitos novos."
                    : legado ? "Documento de uma versão anterior. Confira a atualização explícita disponível na lista de Ciclos."
                    : "A orientação detalhada deste cálculo ainda não está disponível. O cálculo continua funcionando na conclusão.";
            List<Requisito> requisitos = List.of();
            if (motor == MotorCiclo.AMONIA && !historico && !legado) {
                var avaliacao = amonia.avaliar(documento, revisao);
                cobertura = "DISPONIVEL"; aplicabilidade = avaliacao.aplicabilidade(); motivo = avaliacao.motivo();
                dados = avaliacao.suficiente() ? "SUFICIENTES" : "PENDENTES"; requisitos = avaliacao.requisitos();
            }
            if (familia.containsKey(motor)) {
                var avaliacao = familia.get(motor);
                cobertura = "DISPONIVEL"; aplicabilidade = avaliacao.aplicabilidade(); motivo = avaliacao.motivo();
                dados = avaliacao.suficiente() ? "SUFICIENTES" : "PENDENTES"; requisitos = avaliacao.requisitos();
            }
            if (familiaCarbono.containsKey(motor)) {
                var avaliacao = familiaCarbono.get(motor);
                cobertura = "DISPONIVEL"; aplicabilidade = avaliacao.aplicabilidade(); motivo = avaliacao.motivo();
                dados = avaliacao.suficiente() ? "SUFICIENTES" : "PENDENTES"; requisitos = avaliacao.requisitos();
            }
            if (motor == MotorCiclo.BIOMASSA_QUEIMADA && documento != null) {
                var avaliacao = queima.avaliar(documento, revisao);
                cobertura = "DISPONIVEL"; aplicabilidade = avaliacao.aplicabilidade(); motivo = avaliacao.motivo();
                dados = avaliacao.suficiente() ? "SUFICIENTES" : "PENDENTES"; requisitos = avaliacao.requisitos();
            }
            if (motor == MotorCiclo.OPERACOES_AGRICOLAS && documento != null) {
                var avaliacao = operacoes.avaliar(documento);
                cobertura = "DISPONIVEL"; aplicabilidade = avaliacao.aplicabilidade(); motivo = avaliacao.motivo();
                dados = avaliacao.suficiente() ? "SUFICIENTES" : "PENDENTES"; requisitos = avaliacao.requisitos();
            }
            if (motor == MotorCiclo.PESTICIDAS_PESTLCI && documento != null) {
                var avaliacao = pestLci.avaliar(documento, revisao);
                cobertura = "DISPONIVEL"; aplicabilidade = avaliacao.aplicabilidade(); motivo = avaliacao.motivo();
                dados = avaliacao.suficiente() ? "SUFICIENTES" : "PENDENTES"; requisitos = avaliacao.requisitos();
            }
            if (requisitosFosforoMetais.containsKey(motor)) {
                var avaliacao = requisitosFosforoMetais.get(motor);
                cobertura = "DISPONIVEL"; aplicabilidade = avaliacao.aplicabilidade(); motivo = avaliacao.motivo();
                dados = avaliacao.suficiente() ? "SUFICIENTES" : "PENDENTES"; requisitos = avaliacao.requisitos();
            }
            String finalidade = switch (motor) {
                case FOSFORO_AGUA -> "Fósforo anual transportado pela erosão até a água superficial.";
                case METAIS_PESADOS -> "Cd, Cu, Pb, Cr, Hg e As: erosão para água e balanço de entradas e colheita no solo.";
                case OPERACOES_AGRICOLAS -> "Consumos de diesel e biodiesel e emissões das operações, preservando Tier, alocação e produção do Ciclo.";
                case BIOMASSA_QUEIMADA -> "Emissões por ocorrência de queima, com área e resíduo compartilhados com o nitrogênio.";
                case CARBON_UPTAKE -> "Remoção de carbono pela produção fresca colhida.";
                case CO2_FOSSIL -> "Emissões de CO₂ das fontes fósseis das mesmas aplicações de insumos.";
                case LUC_BRLUC -> "Emissões anuais de mudança de uso da terra a partir da taxa externa BRLUC.";
                case PESTICIDAS_PESTLCI -> "Destinos dos resultados externos PestLCI informados manualmente para cada aplicação.";
                case AMONIA -> "Emissões de NH₃ das aplicações minerais, de esterco e de vinhaça.";
                case NITRATE_LEACHING -> "Perdas anuais de nitrato pela água e pelo manejo do solo.";
                case NO2 -> "Emissões de NO₂ das aplicações, descontando o N volatilizado como Amônia.";
                case N2O_AR -> "Emissões diretas e indiretas anuais de N₂O do solo e das aplicações.";
                default -> "";
            };
            calculos.add(new Calculo(motor.name(), motor.nome(), finalidade,
                    cobertura, aplicabilidade, dados, resultado, motivo, motor.dependencias(), consumidores(motor), requisitos));
        }
        return new RequisitosCalculo(id, revisao.id(), salvo.versao(), revisao.versao(), schema, VERSAO,
                consulta.somenteLeitura() || historico || legado, historico ? "Histórico preservado" : legado ? "Documento legado; nenhuma migração foi realizada." : "", List.copyOf(calculos), List.of(documento == null
                        ? new OrientacaoDeclaracao("RESIDUOS_SOLIDOS", "Resíduos declarados", historico ? "HISTORICO_PRESERVADO" : "LEGADO", "NAO_AVALIADOS", "NAO_AVALIADA",
                                "Consulte as declarações registradas na prévia. Histórico e documentos legados não recebem requisitos novos nesta consulta.", List.of())
                        : residuos.avaliar(documento, revisao)));
    }

    private JsonNode ler(String valor) { try { return json.readTree(valor); } catch (java.io.IOException e) { throw new IllegalStateException("Documento persistido ilegível", e); } }
    private record Salvo(UUID revisaoId, long versao, String estado, JsonNode documento) { }
}
