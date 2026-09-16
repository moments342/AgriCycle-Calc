package com.agricycle.p03.trabalho;

import com.agricycle.p03.comum.ApiException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.type.LogicalType;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Contrato de rascunho: legibilidade é obrigatória; completude é uma pendência. */
@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
public record DocumentoAgricola(int schemaVersao, String nome, String culturaCodigo, String dataInicial,
        String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas) {
    public enum Declaracao { AUSENTE, INFORMADO, NAO_OCORREU }
    public enum TipoEntrada { MATERIAL, FERTILIZANTE_MINERAL, FERTILIZANTE_ORGANICO, VINHACA, CORRETIVO, SEMENTE, DEFENSIVO, AGUA, COMBUSTIVEL, OPERACAO }
    public enum TipoEtapa { CORRECAO_SOLO, PLANTIO, FERTILIZACAO_BASE, FERTILIZACAO_COBERTURA, IRRIGACAO, DEFENSIVOS, COLHEITA, TRANSPORTE_INTERNO }
    public enum ModoFonte { CONSOLIDADA, DISTRIBUIDA }
    public record Medida(String valor, String unidade, int escala) { }
    public record Fonte(ModoFonte modo, List<UUID> talhaoIds) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Mineral(String grupo, String densidadeKgM3, ComposicaoManual composicaoManual) { }
    public record ComposicaoManual(String percentualN, String percentualP2o5, String percentualK2o, String fonte) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Esterco(String grupoAnimal, String tipo, String densidadeKgM3, String fatorSazonalPercentual) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Vinhaca(String origemTeorN, String nitrogenioTotalKgNM3, String fonte) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Entrada(UUID id, String produto, TipoEntrada tipo, Medida quantidade, Declaracao declaracao, Mineral mineral, Esterco esterco, Vinhaca vinhaca) { }
    public record Etapa(UUID id, TipoEtapa tipo, String nome, Declaracao declaracao, Fonte fonte, List<Entrada> entradas) { }
    public record Pendencia(String campo, String mensagem) { }
    private static final Set<String> UNIDADES = Set.of("kg/ha", "t/ha", "L/ha", "m3/ha", "mm", "kg", "t", "L", "m3", "h", "km", "kWh");

    public static DocumentoAgricola vazio() {
        return new DocumentoAgricola(2, "", "", "", "", new Medida("", "ha", 6), new Medida("", "t", 6), List.of(), List.of());
    }

    public boolean referenciaTalhao(UUID id) {
        return talhaoIds.contains(id) || etapas.stream().anyMatch(etapa -> etapa.fonte().talhaoIds().contains(id));
    }

    public static DocumentoAgricola ler(ObjectMapper json, JsonNode entrada) {
        try {
            ObjectMapper leitor = json.copy().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
            leitor.coercionConfigFor(LogicalType.Textual).setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                    .setCoercion(CoercionInputShape.Float, CoercionAction.Fail).setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail);
            DocumentoAgricola documento = leitor.treeToValue(entrada, DocumentoAgricola.class);
            documento.validarEstrutura();
            return documento;
        } catch (Exception e) {
            if (e instanceof ApiException api) throw api;
            throw new ApiException(HttpStatus.BAD_REQUEST, "Documento agrícola ilegível ou com campos desconhecidos.");
        }
    }

    private void validarEstrutura() {
        exigir(schemaVersao == 1 || schemaVersao == 2, "Versão do Documento agrícola não suportada.");
        texto(nome, 160); texto(culturaCodigo, 160); texto(dataInicial, 40); texto(dataFinal, 40);
        medida(area, Set.of("ha")); medida(producao, Set.of("t", "kg"));
        exigir(talhaoIds != null && talhaoIds.size() <= 1000 && !talhaoIds.contains(null), "Seleção territorial ilegível.");
        exigir(etapas != null && etapas.size() <= 100, "Limite de 100 etapas por Ciclo.");
        Set<UUID> ids = new HashSet<>();
        for (Etapa etapa : etapas) {
            exigir(etapa != null && etapa.id() != null && ids.add(etapa.id()) && etapa.tipo() != null && etapa.declaracao() != null,
                    "Cada etapa precisa de identidade distinta, tipo e declaração.");
            texto(etapa.nome(), 160);
            exigir(etapa.fonte() != null && etapa.fonte().modo() != null && etapa.fonte().talhaoIds() != null
                    && etapa.fonte().talhaoIds().size() <= 1000 && !etapa.fonte().talhaoIds().contains(null), "Fonte territorial ilegível.");
            exigir(etapa.entradas() != null && etapa.entradas().size() <= 200, "Limite de 200 entradas por etapa.");
            for (Entrada item : etapa.entradas()) {
                exigir(item != null && item.id() != null && ids.add(item.id()) && item.declaracao() != null && item.tipo() != null, "Entrada sem identidade distinta, tipo ou declaração.");
                texto(item.produto(), 240); medida(item.quantidade(), UNIDADES);
                if (item.mineral() != null) {
                    exigir(schemaVersao == 2, "Dados de aplicação exigem schema 2.");
                    textoOpcional(item.mineral().grupo(), 80); textoOpcional(item.mineral().densidadeKgM3(), 80);
                    var manual = item.mineral().composicaoManual();
                    if (manual != null) { texto(manual.percentualN(), 80); texto(manual.percentualP2o5(), 80); texto(manual.percentualK2o(), 80); texto(manual.fonte(), 240); }
                }
                if (item.esterco() != null) {
                    exigir(schemaVersao == 2, "Dados de aplicação exigem schema 2.");
                    textoOpcional(item.esterco().grupoAnimal(), 80); textoOpcional(item.esterco().tipo(), 80);
                    textoOpcional(item.esterco().densidadeKgM3(), 80); textoOpcional(item.esterco().fatorSazonalPercentual(), 80);
                }
                if (item.vinhaca() != null) {
                    exigir(schemaVersao == 2, "Dados de aplicação exigem schema 2.");
                    textoOpcional(item.vinhaca().origemTeorN(), 80); textoOpcional(item.vinhaca().nitrogenioTotalKgNM3(), 80); textoOpcional(item.vinhaca().fonte(), 240);
                }
            }
        }
    }

    private static void texto(String valor, int limite) { exigir(valor != null && valor.length() <= limite, "Texto ausente ou acima do limite."); }
    private static void textoOpcional(String valor, int limite) { if (valor != null) texto(valor, limite); }
    private static void medida(Medida medida, Set<String> unidades) {
        exigir(medida != null && medida.unidade() != null && unidades.contains(medida.unidade()) && medida.escala() >= 0 && medida.escala() <= 6, "Unidade ou escala não permitida.");
        texto(medida.valor(), 80);
    }
    private static void exigir(boolean condicao, String mensagem) { if (!condicao) throw new ApiException(HttpStatus.BAD_REQUEST, mensagem); }

    public List<Pendencia> pendencias(InventariosService.Revisao revisao) {
        List<Pendencia> pendencias = new ArrayList<>();
        boolean culturaExiste = false;
        for (JsonNode cultura : revisao.contexto().path("catalogos").path("culturas").path("dados")) {
            if (cultura.path("codigo").asText().equals(culturaCodigo)) culturaExiste = true;
        }
        if (!culturaExiste) pendencias.add(new Pendencia("culturaCodigo", "Selecione uma cultura do contexto desta Revisão."));
        try {
            LocalDate inicio = LocalDate.parse(dataInicial), fim = LocalDate.parse(dataFinal);
            if (fim.isBefore(inicio) || inicio.isBefore(revisao.dataInicial()) || fim.isAfter(revisao.dataFinal()))
                pendencias.add(new Pendencia("periodo", "Confira as datas e mantenha o Ciclo dentro do período do Inventário."));
        } catch (DateTimeParseException e) { pendencias.add(new Pendencia("periodo", "Informe as duas datas válidas do Ciclo.")); }
        verificarValor(pendencias, "area", area, true);
        verificarValor(pendencias, "producao", producao, true);
        Set<UUID> permitidos = new HashSet<>();
        for (JsonNode talhao : revisao.contexto().path("talhoes")) permitidos.add(UUID.fromString(talhao.path("id").asText()));
        if (!permitidos.containsAll(talhaoIds) || new HashSet<>(talhaoIds).size() != talhaoIds.size()
                || ("COM_TALHOES".equals(revisao.modoTerritorial()) && talhaoIds.isEmpty())) {
            pendencias.add(new Pendencia("talhaoIds", "Confira os Talhões participantes no contexto de destino."));
        }
        for (Etapa etapa : etapas) {
            String campo = "etapa:" + etapa.id();
            if (etapa.declaracao() == Declaracao.AUSENTE) pendencias.add(new Pendencia(campo, "Declare o que ocorreu nesta etapa."));
            if (!permitidos.containsAll(etapa.fonte().talhaoIds()) || !talhaoIds.containsAll(etapa.fonte().talhaoIds())
                    || new HashSet<>(etapa.fonte().talhaoIds()).size() != etapa.fonte().talhaoIds().size()
                    || (etapa.fonte().modo() == ModoFonte.DISTRIBUIDA && (etapa.fonte().talhaoIds().isEmpty()
                    || !"COM_TALHOES".equals(revisao.modoTerritorial()) || !new HashSet<>(etapa.fonte().talhaoIds()).equals(new HashSet<>(talhaoIds))))
                    || (etapa.fonte().modo() == ModoFonte.CONSOLIDADA && !etapa.fonte().talhaoIds().isEmpty())) {
                pendencias.add(new Pendencia(campo, "Fonte territorial incompatível com o destino. Confira os Talhões e a distribuição."));
            }
            if (etapa.declaracao() == Declaracao.INFORMADO && etapa.entradas().isEmpty()) pendencias.add(new Pendencia(campo, "Adicione as entradas desta etapa."));
            if (etapa.declaracao() == Declaracao.NAO_OCORREU && !etapa.entradas().isEmpty())
                pendencias.add(new Pendencia(campo, "A declaração da etapa e suas entradas precisam ser conciliadas."));
            for (Entrada item : etapa.entradas()) {
                String entrada = "entrada:" + item.id();
                if (item.declaracao() == Declaracao.AUSENTE) pendencias.add(new Pendencia(entrada, "Declare o que ocorreu nesta entrada."));
                if (item.declaracao() == Declaracao.INFORMADO) {
                    if (item.produto().isBlank()) pendencias.add(new Pendencia(entrada, "Informe o produto ou operação."));
                    verificarValor(pendencias, entrada, item.quantidade(), false);
                } else if (!item.quantidade().valor().isBlank()) pendencias.add(new Pendencia(entrada, "Confira o valor preenchido junto à declaração da entrada."));
            }
        }
        return List.copyOf(pendencias);
    }

    private static void verificarValor(List<Pendencia> pendencias, String campo, Medida medida, boolean positivo) {
        try {
            if (!medida.valor().matches("-?\\d+(\\.\\d+)?")) throw new NumberFormatException();
            BigDecimal valor = new BigDecimal(medida.valor());
            if (valor.scale() > medida.escala() || valor.precision() - valor.scale() > 18 || (positivo ? valor.signum() <= 0 : valor.signum() < 0))
                throw new NumberFormatException();
        } catch (NumberFormatException e) {
            pendencias.add(new Pendencia(campo, "Confira o decimal: até 18 dígitos inteiros e " + medida.escala() + " casas, " + (positivo ? "maior que zero." : "sem valor negativo.")));
        }
    }
}
