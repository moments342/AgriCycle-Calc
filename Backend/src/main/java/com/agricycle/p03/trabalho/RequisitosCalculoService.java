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
    private final AtualidadeResultados atualidade;

    public RequisitosCalculoService(JdbcTemplate jdbc, ObjectMapper json, InventariosService inventarios,
            RequisitosAmoniaCiclo amonia, RequisitosNitrogenioCiclo nitrogenio, AtualidadeResultados atualidade) {
        this.jdbc = jdbc; this.json = json; this.inventarios = inventarios; this.amonia = amonia; this.atualidade = atualidade;
        this.nitrogenio = nitrogenio;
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
        Map<String, JsonNode> anteriores = new HashMap<>();
        jdbc.query("select a.dados from avaliacoes_aplicabilidade a where a.lote_id = (select l.id from lotes_calculo l where l.ciclo_id = ? order by l.ciclo_versao desc fetch first 1 row only)",
                rs -> { var a = ler(rs.getString(1)); anteriores.put(a.path("motor").asText(), a); }, id);
        List<Calculo> calculos = new ArrayList<>();
        Map<String, String> resultados = new HashMap<>();
        for (var motor : MotorCiclo.values()) {
            var anterior = anteriores.get(motor.name());
            String resultado = anterior == null ? "NAO_CALCULADO" : anterior.path("situacao").asText();
            if (anterior != null && "RASCUNHO".equals(revisao.estado())
                    && (!"CONCLUIDO".equals(salvo.estado()) || !atualidade.corresponde(anterior, motor.name(), salvo.documento(), revisao.contexto()))) resultado = "DESATUALIZADO";
            resultados.put(motor.name(), resultado);
        }
        var documento = !historico && !legado ? json.convertValue(salvo.documento(), DocumentoAgricola.class) : null;
        var familia = documento == null ? Map.<MotorCiclo, RequisitosNitrogenioCiclo.Avaliacao>of() : nitrogenio.avaliar(documento, revisao, resultados, anteriores);
        for (var motor : MotorCiclo.values()) {
            String resultado = resultados.get(motor.name());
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
            String finalidade = switch (motor) {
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
                consulta.somenteLeitura() || historico || legado, historico ? "Histórico preservado" : legado ? "Documento legado; nenhuma migração foi realizada." : "", List.copyOf(calculos));
    }

    private JsonNode ler(String valor) { try { return json.readTree(valor); } catch (java.io.IOException e) { throw new IllegalStateException("Documento persistido ilegível", e); } }
    private record Salvo(UUID revisaoId, long versao, String estado, JsonNode documento) { }
}
