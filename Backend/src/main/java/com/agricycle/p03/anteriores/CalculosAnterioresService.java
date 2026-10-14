package com.agricycle.p03.anteriores;

import com.agricycle.p03.comum.MensagemCalculo;

import com.agricycle.p03.comum.ApiException;
import com.agricycle.p03.comum.StatusRegistro;
import com.agricycle.p03.emissoes.*;
import com.agricycle.p03.emissoes.amonia.EntradaAmoniaRequest;
import com.agricycle.p03.emissoes.co2fossil.EntradaCo2FossilRequest;
import com.agricycle.p03.seguranca.UsuarioAutenticado;
import com.agricycle.p03.usuarios.StatusUsuario;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

/** Consulta bruta dos snapshots e novas execuções isoladas, sem converter cadastros em Ciclos. */
@Service
public class CalculosAnterioresService {
    private final CadastroEmissaoRepository cadastros;
    private final ResultadoEmissaoRepository resultados;
    private final CatalogoCalculosEmissao motores;
    private final ObjectMapper mapper;
    private final JdbcTemplate jdbc;

    public CalculosAnterioresService(CadastroEmissaoRepository cadastros, ResultadoEmissaoRepository resultados,
                                    CatalogoCalculosEmissao motores, ObjectMapper mapper, JdbcTemplate jdbc) {
        this.cadastros = cadastros; this.resultados = resultados; this.motores = motores; this.mapper = mapper; this.jdbc = jdbc;
    }

    public record Contexto(@NotNull @Positive BigDecimal areaHa, @NotNull @Positive BigDecimal producaoTon,
                           @NotBlank @Size(max=200) String cultura, @NotNull LocalDate dataInicial,
                           @NotNull LocalDate dataFinal, @Size(max=2000) String fonte) {}
    public record Comando(@NotNull @PositiveOrZero Integer versaoEsperada, @NotBlank @Size(max=100) String chaveIdempotente,
                          @NotBlank @Size(max=2000) String motivo, @NotNull @Valid Contexto contexto, @NotNull JsonNode entrada,
                          @NotNull TipoCalculoEmissao tipoEsperado, boolean aplicacoesConferidas) {
        @com.fasterxml.jackson.annotation.JsonAnySetter
        public void rejeitarCampo(String campo, JsonNode valor) {
            throw new IllegalArgumentException("Este dado não é usado no tipo de cálculo selecionado. Confira o formulário: " + campo);
        }
    }
    public record Resumo(String id, String fazendaNome, String talhaoNome, LocalDate dataReferencia,
                         String tipoCalculo, String estado, String status, String origemIdentificacao,
                         boolean podeExecutar, String orientacao) {}
    public record Detalhe(Resumo registro, JsonNode entradaSalva, List<JsonNode> historico, int versao) {}

    @Transactional(readOnly=true)
    public List<Resumo> listar(UsuarioAutenticado usuario) {
        var visiveis = usuario.administrador() ? cadastros.findAll() : cadastros.findAllByUsuarioIdOrderByDataReferenciaDesc(usuario.id());
        return visiveis.stream()
                .sorted(Comparator.comparing(CadastroEmissao::getDataReferencia).reversed().thenComparing(CadastroEmissao::getId))
                .map(c -> resumo(usuario, c, resultados.findAllByCadastroIdOrderByCriadoEmAscIdAsc(c.getId()))).toList();
    }

    @Transactional
    public Detalhe consultar(UsuarioAutenticado usuario, UUID id) {
        var detalhe = detalhe(usuario, buscar(usuario, id));
        if (usuario.administrador()) auditar(usuario, id, "CONSULTAR_CALCULO_ANTERIOR", detalhe.versao(), detalhe.versao());
        return detalhe;
    }

    private Detalhe detalhe(UsuarioAutenticado usuario, CadastroEmissao cadastro) {
        var snapshots = resultados.findAllByCadastroIdOrderByCriadoEmAscIdAsc(cadastro.getId());
        List<JsonNode> historico = new ArrayList<>();
        for (var r : snapshots) {
            var contexto = mapper.createObjectNode();
            contexto.put("fazenda", r.getFazendaNomeSnapshot()).put("talhao", r.getTalhaoNomeSnapshot())
                    .put("cultura", r.getCulturaNomeSnapshot()).put("areaHa", r.getHectaresTalhaoSnapshot())
                    .put("produtividadeTonHa", r.getProdutividadeTonHaSnapshot());
            var item = mapper.createObjectNode();
            item.put("id", r.getId().toString()).put("origem", "P0.3 · resultado histórico")
                    .put("tipoCalculo", r.getTipoCalculo().name()).put("criadoEm", r.getCriadoEm().toString())
                    .put("dataReferencia", r.getDataReferencia().toString()).put("versaoMotor", r.getVersaoMotor())
                    .put("ativoNoLegado", r.isAtivo());
            item.set("contexto", contexto); item.set("entrada", ler(r.getEntradaSnapshot()));
            item.set("resultado", ler(r.getResultadoJson())); historico.add(item);
        }
        var novos = jdbc.query("select documento_json from execucoes_calculos_anteriores where cadastro_id = ? order by numero",
                (rs, n) -> ler(rs.getString(1)), cadastro.getId());
        historico.addAll(novos);
        return new Detalhe(resumo(usuario, cadastro, snapshots), decimaisComoTexto(ler(cadastro.getEntradaJson())), historico.stream().map(this::decimaisComoTexto).toList(), novos.size());
    }

    @Transactional
    public Detalhe executar(UsuarioAutenticado usuario, UUID id, Comando comando) {
        jdbc.queryForList("select id from cadastros_emissao where id = ? for update", id);
        var cadastro = buscar(usuario, id);
        if (!podeEditar(usuario, cadastro)) throw new ApiException(HttpStatus.FORBIDDEN, "Este registro está disponível somente para consulta. Use um Ciclo para registrar os dados atuais quando precisar de um novo cálculo.");
        if (!compativel(cadastro)) throw new ApiException(HttpStatus.CONFLICT, orientacao(cadastro.getTipoCalculo()));
        if (comando.tipoEsperado() != cadastro.getTipoCalculo()) throw new ApiException(HttpStatus.CONFLICT, "O tipo deste cálculo foi alterado. Volte à lista e reabra o registro antes de continuar.");
        if (cadastro.getTipoCalculo() == TipoCalculoEmissao.AMONIA_BR && !comando.aplicacoesConferidas())
            throw new ApiException(HttpStatus.BAD_REQUEST, "Confirme as aplicações, inclusive a ausência de uso nas listas vazias.");
        var repetidos = jdbc.queryForList("select comando_json from execucoes_calculos_anteriores where cadastro_id = ? and chave_idempotente = ?", String.class, id, comando.chaveIdempotente());
        if (!repetidos.isEmpty()) {
            if (!ler(repetidos.getFirst()).equals(ler(json(comando)))) throw new ApiException(HttpStatus.CONFLICT, "Esta tentativa já foi enviada com outros dados. Confira o resultado salvo e reabra o registro antes de iniciar outra execução.");
            return detalhe(usuario, cadastro);
        }
        var anterior = detalhe(usuario, cadastro);
        if (comando.versaoEsperada() != anterior.versao()) throw new ApiException(HttpStatus.CONFLICT, "Outra execução foi salva desde que você abriu o registro. Confira o resultado mais recente antes de continuar.");
        if (cadastro.getTipoCalculo() == TipoCalculoEmissao.AMONIA_BR && !anterior.historico().isEmpty()
                && anterior.historico().getLast().at("/entrada/versaoPersonalizacao").asText().equals("1")
                && !comando.entrada().path("versaoPersonalizacao").asText().equals("1"))
            throw new ApiException(HttpStatus.CONFLICT, "Este registro possui escolhas de personalização. Reabra a nova execução para preservá-las antes de salvar.");
        if (cadastro.getTipoCalculo() == TipoCalculoEmissao.AMONIA_BR && !anterior.historico().isEmpty()) {
            var anteriores = anterior.historico().getLast().at("/entrada/vinhacas");
            var recebidas = comando.entrada().path("vinhacas");
            for (int i = 0; i < Math.min(anteriores.size(), recebidas.size()); i++)
                if (anteriores.get(i).path("personalizacao").isObject() && !recebidas.get(i).path("personalizacao").isObject())
                    throw new ApiException(HttpStatus.CONFLICT, "Reabra a nova execução para preservar as escolhas de personalização da vinhaça.");
        }
        if (comando.contexto().dataFinal().isBefore(comando.contexto().dataInicial())) throw new ApiException(HttpStatus.BAD_REQUEST, "O fim do período está antes do início. Confira as duas datas antes de continuar.");
        var preparacao = entradaCompativel(cadastro.getTipoCalculo(), comando.entrada());
        Object entrada = preparacao.efetiva();
        Object resultado;
        try {
            var contexto = comando.contexto();
            resultado = motores.calcular(cadastro.getTipoCalculo(), entrada, new CatalogoCalculosEmissao.ContextoCalculo(
                    contexto.areaHa(), contexto.producaoTon().divide(contexto.areaHa(), 18, RoundingMode.HALF_UP), null));
        } catch (IllegalArgumentException e) { throw new ApiException(HttpStatus.BAD_REQUEST, MensagemCalculo.de(e)); }
        var documento = mapper.createObjectNode();
        var novoId = UUID.randomUUID();
        documento.put("id", novoId.toString()).put("origem", "Nova execução avulsa · não integra Inventário")
                .put("tipoCalculo", cadastro.getTipoCalculo().name()).put("criadoEm", java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC).toString())
                .put("motivo", comando.motivo()).put("autorId", usuario.id().toString()).put("numero", anterior.versao()+1);
        documento.set("contexto", mapper.valueToTree(comando.contexto())); documento.set("entrada", preparacao.guardada());
        JsonNode resultadoSalvo = mapper.valueToTree(resultado);
        if (preparacao.guardada().has("versaoPersonalizacao")) {
            JsonNode entradaEfetiva = mapper.valueToTree(entrada);
            documento.set("entradaEfetiva", entradaEfetiva);
            var assinatura = documento.putObject("assinaturaEfetiva").put("versao", "avulso-vinhaca-v1");
            assinatura.set("versaoMotor", resultadoSalvo.path("versaoMotor"));
            var fatores = assinatura.putArray("vinhacas");
            int index = 0;
            for (var detalhe : resultadoSalvo.path("detalhes")) if ("vinhaca".equals(detalhe.path("componente").asText())) {
                var teor = detalhe.at("/valores/nitrogenioTotalKgNM3").decimalValue().stripTrailingZeros().toPlainString();
                fatores.addObject().put("aplicacao", index).put("valor", teor).put("unidade", "kg N/m³")
                        .put("origem", entradaEfetiva.path("vinhacas").get(index).path("nitrogenioTotalKgNM3").isNull() ? "PADRAO_METODOLOGICO" : "AJUSTE_APLICACAO");
                index++;
            }
        }
        documento.set("resultado", resultadoSalvo);
        // A primeira execução também conserva a entrada de rascunho que pode nunca ter gerado snapshot.
        documento.set("entradaAnterior", anterior.entradaSalva());
        documento.set("identificacao", mapper.valueToTree(anterior.registro()));
        jdbc.update("insert into execucoes_calculos_anteriores(id,cadastro_id,numero,chave_idempotente,comando_json,documento_json) values (?,?,?,?,?,?)",
                novoId, id, anterior.versao()+1, comando.chaveIdempotente(), json(comando), documento.toString());
        auditar(usuario, id, "EXECUTAR_CALCULO_ANTERIOR", anterior.versao(), anterior.versao()+1);
        return detalhe(usuario, cadastro);
    }

    private record PreparacaoEntrada(JsonNode guardada, Object efetiva) {}

    private PreparacaoEntrada entradaCompativel(TipoCalculoEmissao tipo, JsonNode entrada) {
        try {
            if (tipo == TipoCalculoEmissao.CO2_FOSSIL) {
                for (String campo : List.of("calcarioNaoDolomiticoKg", "calcarioDolomiticoKg", "ureiaKg", "uanKg", "uasKg")) {
                    if (decimal(entrada.path(campo)).signum() < 0)
                        throw new IllegalArgumentException("Informe todas as massas em kg; use zero somente quando confirmado.");
                }
                Object efetiva = mapper.readerFor(EntradaCo2FossilRequest.class).with(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).readValue(entrada);
                return new PreparacaoEntrada(mapper.valueToTree(efetiva), efetiva);
            }
            for (String campo : List.of("fertilizantesMinerais", "manures", "vinhacas")) {
                if (!entrada.path(campo).isArray()) throw new IllegalArgumentException("Confirme as aplicações de fertilizantes, dejetos e vinhaça.");
                for (var item : entrada.path(campo)) {
                    var quantidade = item.path(campo.equals("vinhacas") ? "volume" : "quantidade");
                    if (decimal(quantidade).signum() < 0 || !item.path("unidade").isTextual())
                        throw new IllegalArgumentException("Informe a quantidade e a unidade de cada aplicação.");
                }
            }
            var ph = entrada.path("contexto").path("phSolo");
            if (!ph.isNull() && !ph.isMissingNode() && (decimal(ph).signum() < 0 || decimal(ph).compareTo(new BigDecimal("14")) > 0))
                throw new IllegalArgumentException("O pH deve ficar entre 0 e 14.");
            var guardada = (ObjectNode) entrada.deepCopy();
            var efetiva = guardada.deepCopy();
            if (guardada.has("versaoPersonalizacao")) {
                if (!"1".equals(guardada.path("versaoPersonalizacao").asText()))
                    throw new IllegalArgumentException("Reabra o formulário para usar a versão atual das escolhas de personalização.");
                efetiva.remove("versaoPersonalizacao");
                for (int i = 0; i < guardada.path("vinhacas").size(); i++) {
                    var aplicada = (ObjectNode) guardada.path("vinhacas").get(i);
                    var aplicadaEfetiva = (ObjectNode) efetiva.path("vinhacas").get(i);
                    JsonNode controle = aplicada.get("personalizacao");
                    if (controle == null) {
                        boolean ajusteAnterior = aplicada.hasNonNull("nitrogenioTotalKgNM3");
                        var convertido = aplicada.putObject("personalizacao").put("ativo", ajusteAnterior);
                        var campos = convertido.putArray("campos");
                        if (ajusteAnterior) campos.add("nitrogenioTotalKgNM3");
                        controle = convertido;
                    }
                    if (!controle.isObject() || !controle.path("ativo").isBoolean() || !controle.path("campos").isArray())
                        throw new IllegalArgumentException("Confira as escolhas de personalização da vinhaça.");
                    for (var campo : controle.path("campos"))
                        if (!campo.isTextual() || !campo.asText().equals("nitrogenioTotalKgNM3"))
                            throw new IllegalArgumentException("Somente o teor de nitrogênio da vinhaça admite substituição neste percurso.");
                    boolean selecionado = false;
                    for (var campo : controle.path("campos")) selecionado |= campo.asText().equals("nitrogenioTotalKgNM3");
                    ((ObjectNode) controle).putArray("camposConvertidos").add("nitrogenioTotalKgNM3");
                    if (controle.path("ativo").asBoolean() && selecionado) {
                        var valor = aplicada.path("nitrogenioTotalKgNM3");
                        if (valor.isNull() || valor.isMissingNode() || valor.asText().isBlank())
                            throw new IllegalArgumentException("Informe o nitrogênio total da vinhaça ou escolha Voltar ao automático.");
                        if (decimal(valor).signum() < 0) throw new IllegalArgumentException("O nitrogênio total da vinhaça deve ser zero ou positivo.");
                    } else aplicadaEfetiva.putNull("nitrogenioTotalKgNM3");
                    aplicadaEfetiva.remove("personalizacao");
                }
            }
            Object preparada = mapper.readerFor(EntradaAmoniaRequest.class).with(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).readValue(efetiva);
            return new PreparacaoEntrada(guardada.has("versaoPersonalizacao") ? guardada : mapper.valueToTree(preparada), preparada);
        } catch (java.io.IOException | IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Confira os dados informados para este cálculo: " + MensagemCalculo.de(e));
        }
    }

    private CadastroEmissao buscar(UsuarioAutenticado usuario, UUID id) {
        return cadastros.findById(id).filter(c -> podeLer(usuario, c))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Não encontramos este cálculo anterior, ou sua conta não tem acesso a ele. Volte à lista e confira os registros disponíveis."));
    }
    private boolean podeLer(UsuarioAutenticado usuario, CadastroEmissao c) {
        return usuario.administrador() || c.getUsuario().getId().equals(usuario.id());
    }
    private boolean podeEditar(UsuarioAutenticado usuario, CadastroEmissao c) {
        return usuario.usuarioProduto() && c.getUsuario().getId().equals(usuario.id()) && c.getUsuario().getStatus() == StatusUsuario.ATIVO
                && c.getStatus() == StatusRegistro.ATIVO;
    }
    private boolean compativel(CadastroEmissao c) {
        return c.getTipoCalculo() == TipoCalculoEmissao.AMONIA_BR || c.getTipoCalculo() == TipoCalculoEmissao.CO2_FOSSIL;
    }
    private Resumo resumo(UsuarioAutenticado usuario, CadastroEmissao c, List<ResultadoEmissao> snapshots) {
        var r = snapshots.isEmpty() ? null : snapshots.getLast();
        var novas = r == null ? jdbc.query("select documento_json from execucoes_calculos_anteriores where cadastro_id = ? order by numero fetch first 1 row only",
                (rs, n) -> ler(rs.getString(1)).path("identificacao"), c.getId()) : List.<JsonNode>of();
        var identificacao = novas.isEmpty() ? null : novas.getFirst();
        return new Resumo(c.getId().toString(), r != null ? r.getFazendaNomeSnapshot() : identificacao != null ? identificacao.path("fazendaNome").asText() : c.getFazenda().getNome(),
                r != null ? r.getTalhaoNomeSnapshot() : identificacao != null ? identificacao.path("talhaoNome").asText() : c.getTalhao().getNome(), c.getDataReferencia(), c.getTipoCalculo().name(),
                c.getEstado().name(), c.getStatus().name(), r != null ? "Identificação do último resultado P0.3" : identificacao != null ? "Identificação congelada na primeira execução avulsa" : "Cadastro atual · sem identificação histórica congelada",
                podeEditar(usuario, c) && compativel(c), orientacao(c.getTipoCalculo()));
    }
    private String orientacao(TipoCalculoEmissao tipo) {
        return switch(tipo) {
            case AMONIA_BR, CO2_FOSSIL -> "Nova execução avulsa exige confirmação de área, produção, cultura e período. O resultado anterior permanece preservado.";
            case PESTICIDAS_PESTLCI -> "Para corrigir PestLCI, abra um Ciclo e digite os resultados externos manualmente. Confirme Região e fatores de destino, área, produção e vetores inicial/secundário. Dose não distribui emissões; o motor P0.3 não está certificado.";
            case RESIDUOS_SOLIDOS -> "Para corrigir resíduos, abra um Ciclo e confirme nome livre, kg/ha, natureza (aplicado ao solo ou gerado para destino), destino e observação. A declaração histórica não comprova natureza e não é emissão zero.";
            case N2O_AR, NO2, NITRATE_LEACHING -> "Para nova execução, abra um Ciclo e confirme contexto agrícola e dependências de nitrogênio. Não reutilize totais históricos de outros cálculos como dependências atuais.";
            default -> "Para nova execução deste tipo, abra um Ciclo e confirme Região, período, cultura, área, produção e entradas aplicáveis. O cadastro anterior não contém o contrato completo da Revisão.";
        };
    }
    private JsonNode ler(String texto) {
        if (texto == null || texto.isBlank()) return mapper.nullNode();
        try { return mapper.reader().with(com.fasterxml.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).readTree(texto); } catch (com.fasterxml.jackson.core.JsonProcessingException e) { throw new IllegalStateException("Registro histórico ilegível.", e); }
    }
    private BigDecimal decimal(JsonNode valor) {
        if ((!valor.isNumber() && !valor.isTextual()) || !valor.asText().matches("[+-]?[0-9]+(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?"))
            throw new IllegalArgumentException("Informe a quantidade; campo vazio não equivale a zero.");
        return new BigDecimal(valor.asText());
    }
    private JsonNode decimaisComoTexto(JsonNode valor) {
        if (valor.isNumber()) return mapper.getNodeFactory().textNode(valor.decimalValue().toPlainString());
        if (valor.isArray()) { var lista = mapper.createArrayNode(); valor.forEach(v -> lista.add(decimaisComoTexto(v))); return lista; }
        if (valor.isObject()) { var objeto = mapper.createObjectNode(); valor.fields().forEachRemaining(e -> objeto.set(e.getKey(), decimaisComoTexto(e.getValue()))); return objeto; }
        return valor;
    }
    private void auditar(UsuarioAutenticado usuario, UUID id, String acao, int antes, int depois) {
        jdbc.update("insert into auditoria_trabalho(id,agregado_id,acao,ator_id,instante,versao_anterior,versao_posterior,dados) values (?,?,?,?,?,?,?,?)",
                UUID.randomUUID(), id, acao, usuario.id(), java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC), antes, depois, "{}");
    }
    private String json(Object valor) {
        try { return mapper.writeValueAsString(valor); } catch (com.fasterxml.jackson.core.JsonProcessingException e) { throw new IllegalStateException(e); }
    }
}
