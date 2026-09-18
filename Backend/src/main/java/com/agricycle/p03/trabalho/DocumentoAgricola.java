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
        String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas,
        List<AreaTalhao> areasTalhoes, ProducaoTerritorial producaoTerritorial, List<Ocupacao> ocupacoes,
        ContextoAmbiental contextoAmbiental, ContextoCarbono contextoCarbono, QueimaAgricola queima, ErosaoAgricola erosao, MetaisAgricolas metais) {
    public DocumentoAgricola(int schemaVersao, String nome, String culturaCodigo, String dataInicial,
            String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas,
            List<AreaTalhao> areasTalhoes, ProducaoTerritorial producaoTerritorial, List<Ocupacao> ocupacoes,
            ContextoAmbiental contextoAmbiental, ContextoCarbono contextoCarbono, QueimaAgricola queima, ErosaoAgricola erosao) {
        this(schemaVersao, nome, culturaCodigo, dataInicial, dataFinal, area, producao, talhaoIds, etapas,
                areasTalhoes, producaoTerritorial, ocupacoes, contextoAmbiental, contextoCarbono, queima, erosao, null);
    }
    public DocumentoAgricola(int schemaVersao, String nome, String culturaCodigo, String dataInicial,
            String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas,
            List<AreaTalhao> areasTalhoes, ProducaoTerritorial producaoTerritorial, List<Ocupacao> ocupacoes,
            ContextoAmbiental contextoAmbiental, ContextoCarbono contextoCarbono, QueimaAgricola queima) {
        this(schemaVersao, nome, culturaCodigo, dataInicial, dataFinal, area, producao, talhaoIds, etapas,
                areasTalhoes, producaoTerritorial, ocupacoes, contextoAmbiental, contextoCarbono, queima, null);
    }
    /** Compatibilidade para documentos criados antes da integração dos motores de nitrogênio. */
    public DocumentoAgricola(int schemaVersao, String nome, String culturaCodigo, String dataInicial,
            String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas,
            List<AreaTalhao> areasTalhoes, ProducaoTerritorial producaoTerritorial, List<Ocupacao> ocupacoes) {
        this(schemaVersao, nome, culturaCodigo, dataInicial, dataFinal, area, producao, talhaoIds, etapas,
                areasTalhoes, producaoTerritorial, ocupacoes, null, null, null);
    }
    /** Compatibilidade para documentos com contexto ambiental, antes do contrato de Carbono. */
    public DocumentoAgricola(int schemaVersao, String nome, String culturaCodigo, String dataInicial,
            String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas,
            List<AreaTalhao> areasTalhoes, ProducaoTerritorial producaoTerritorial, List<Ocupacao> ocupacoes,
            ContextoAmbiental contextoAmbiental) {
        this(schemaVersao, nome, culturaCodigo, dataInicial, dataFinal, area, producao, talhaoIds, etapas,
                areasTalhoes, producaoTerritorial, ocupacoes, contextoAmbiental, null, null);
    }
    /** Compatibilidade para documentos com contexto de Carbono antes do bloco canônico de queima. */
    public DocumentoAgricola(int schemaVersao, String nome, String culturaCodigo, String dataInicial,
            String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas,
            List<AreaTalhao> areasTalhoes, ProducaoTerritorial producaoTerritorial, List<Ocupacao> ocupacoes,
            ContextoAmbiental contextoAmbiental, ContextoCarbono contextoCarbono) {
        this(schemaVersao, nome, culturaCodigo, dataInicial, dataFinal, area, producao, talhaoIds, etapas,
                areasTalhoes, producaoTerritorial, ocupacoes, contextoAmbiental, contextoCarbono, null);
    }
    public enum Declaracao { AUSENTE, INFORMADO, NAO_OCORREU }
    public enum TipoEntrada { MATERIAL, FERTILIZANTE_MINERAL, FERTILIZANTE_ORGANICO, VINHACA, CORRETIVO, SEMENTE, DEFENSIVO, AGUA, COMBUSTIVEL, OPERACAO }
    public enum TipoEtapa { CORRECAO_SOLO, PLANTIO, FERTILIZACAO_BASE, FERTILIZACAO_COBERTURA, IRRIGACAO, DEFENSIVOS, COLHEITA, TRANSPORTE_INTERNO }
    public enum ModoFonte { CONSOLIDADA, DISTRIBUIDA }
    public enum TipoOcupacao { CONSORCIO, AREAS_SEPARADAS }
    public record Ocupacao(UUID cicloId, UUID talhaoId, TipoOcupacao tipo) { }
    public record Medida(String valor, String unidade, int escala) { }
    public record Fonte(ModoFonte modo, List<UUID> talhaoIds) { }
    public record AreaTalhao(UUID talhaoId, Medida area) { }
    public record ProducaoTerritorial(ModoFonte modo, List<ParcelaProducao> parcelas) { }
    public record ParcelaProducao(UUID talhaoId, Declaracao declaracao, Medida quantidade) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Mineral(String grupo, String densidadeKgM3, ComposicaoManual composicaoManual) { }
    public record ComposicaoManual(String percentualN, String percentualP2o5, String percentualK2o, String fonte) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Esterco(String grupoAnimal, String tipo, String densidadeKgM3, String fatorSazonalPercentual,
                          String percentualN, String fonte) {
        /** Compatibilidade para aplicações legadas que só alimentam Amônia/TAN. */
        public Esterco(String grupoAnimal, String tipo, String densidadeKgM3, String fatorSazonalPercentual) {
            this(grupoAnimal, tipo, densidadeKgM3, fatorSazonalPercentual, null, null);
        }
    }
    /** Dados de nitrogênio e ajustes específicos do Ciclo. Valores derivados mantêm sua unidade e origem. */
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record ContextoAmbiental(
            Medida irrigacaoMmAno,
            Medida profundidadeRaizM,
            Medida nitrogenioAbsorvidoCulturaKgNHa,
            Medida nitrogenioPastejoCppKgN,
            Medida nitrogenioPastejoSoKgN,
            Medida fracaoMateriaSecaManual,
            Medida fracaoResiduosRemovida,
            Medida areaQueimadaHa,
            Medida fracaoAreaRenovadaAnualmente,
            Medida perdaCarbonoSoloTC,
            Medida relacaoCnMateriaOrganicaSolo,
            Medida areaSoloOrganicoHa,
            String tipoSoloOrganico,
            String tipoResiduoQueimado,
            String baseProducao,
            Map<String, String> origens) {
    }
    /** Entradas exclusivas dos motores de Carbon Uptake e LUC BRLUC. */
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record ContextoCarbono(Medida fracaoCarbonoMateriaSeca, String fonteFracaoCarbono, LucBrluc lucBrluc) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record LucBrluc(Medida taxa, String fonteLuc, String periodoBrluc, String produtoAgricola, String geografiaBrluc) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Vinhaca(String origemTeorN, String nitrogenioTotalKgNM3, String fonte) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Co2Fossil(String tipo, String fonte) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Entrada(UUID id, String produto, TipoEntrada tipo, Medida quantidade, Declaracao declaracao,
                          Mineral mineral, Esterco esterco, Vinhaca vinhaca, Co2Fossil co2Fossil, MetaisAgricolas.Composicao metais) {
        public Entrada(UUID id, String produto, TipoEntrada tipo, Medida quantidade, Declaracao declaracao,
                       Mineral mineral, Esterco esterco, Vinhaca vinhaca, Co2Fossil co2Fossil) {
            this(id, produto, tipo, quantidade, declaracao, mineral, esterco, vinhaca, co2Fossil, null);
        }
        /** Compatibilidade para entradas anteriores ao contrato de CO2 fóssil. */
        public Entrada(UUID id, String produto, TipoEntrada tipo, Medida quantidade, Declaracao declaracao,
                       Mineral mineral, Esterco esterco, Vinhaca vinhaca) {
            this(id, produto, tipo, quantidade, declaracao, mineral, esterco, vinhaca, null);
        }
    }
    public record RecorteEtapa(UUID talhaoId, Declaracao declaracao, List<Entrada> entradas) { }
    public record AjusteSolo(String ph, String fonte) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Etapa(UUID id, TipoEtapa tipo, String nome, Declaracao declaracao, Fonte fonte, List<Entrada> entradas, List<RecorteEtapa> recortes, AjusteSolo solo) { }
    public record Pendencia(String campo, String mensagem) { }
    private static final Set<String> UNIDADES = Set.of("kg/ha", "t/ha", "L/ha", "m3/ha", "mm", "kg", "t", "L", "m3", "h", "km", "kWh");

    public static DocumentoAgricola vazio() {
        return new DocumentoAgricola(2, "", "", "", "", new Medida("", "ha", 6), new Medida("", "t", 6), List.of(), List.of(), null, null, null, null, null, null);
    }

    public boolean referenciaTalhao(UUID id) {
        return talhaoIds.contains(id) || (areasTalhoes != null && areasTalhoes.stream().anyMatch(a -> a.talhaoId().equals(id)))
                || (ocupacoes != null && ocupacoes.stream().anyMatch(o -> id.equals(o.talhaoId())))
                || (queima != null && queima.recortesSeguros().stream().anyMatch(r -> id.equals(r.talhaoId())))
                || (erosao != null && erosao.recortes().stream().anyMatch(r -> id.equals(r.talhaoId())))
                || (producaoTerritorial != null && producaoTerritorial.parcelas().stream().anyMatch(p -> p.talhaoId().equals(id)))
                || etapas.stream().anyMatch(etapa -> etapa.fonte().talhaoIds().contains(id)
                || (etapa.recortes() != null && etapa.recortes().stream().anyMatch(r -> r.talhaoId().equals(id))));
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
        exigir(schemaVersao >= 1 && schemaVersao <= 7, "Versão do Documento agrícola não suportada.");
        if (erosao != null) {
            exigir(schemaVersao >= 7, "Contexto de erosão exige schema 7.");
            erosao.validarEstrutura();
        }
        if (metais != null) {
            exigir(schemaVersao >= 7, "Teores de metais exigem schema 7.");
            metais.validarEstrutura();
        }
        texto(nome, 160); texto(culturaCodigo, 160); texto(dataInicial, 40); texto(dataFinal, 40);
        medida(area, Set.of("ha")); medida(producao, Set.of("t", "kg"));
        if (contextoAmbiental != null) {
            exigir(schemaVersao >= 4, "Contexto ambiental do Ciclo exige schema 4.");
            validarContextoAmbiental(contextoAmbiental);
        }
        if (contextoCarbono != null) {
            exigir(schemaVersao >= 5, "Contexto de Carbono do Ciclo exige schema 5.");
            validarContextoCarbono(contextoCarbono);
        }
        if (queima != null) {
            exigir(schemaVersao >= 6, "O bloco canônico de queima exige schema 6.");
            exigir(!queimaLegadaPreenchida(), "Os campos legados de queima não podem coexistir com o bloco canônico.");
            validarQueima(queima);
        }
        exigir(talhaoIds != null && talhaoIds.size() <= 1000 && !talhaoIds.contains(null), "Seleção territorial ilegível.");
        if (ocupacoes != null) {
            exigir(schemaVersao >= 3 && ocupacoes.size() <= 10000, "Ocupações exigem schema 3 ou posterior e até 10000 relações.");
            Set<String> relacoes = new HashSet<>();
            for (var ocupacao : ocupacoes) exigir(ocupacao != null && ocupacao.cicloId() != null && ocupacao.tipo() != null
                    && relacoes.add(ocupacao.cicloId() + "/" + ocupacao.talhaoId()), "Cada relação de ocupação precisa de Ciclo, tipo e escopo distintos.");
        }
        if (areasTalhoes != null) {
            exigir(schemaVersao >= 3 && areasTalhoes.size() <= 1000, "Parcelas territoriais exigem schema 3 ou posterior e até 1000 recortes.");
            for (var parcela : areasTalhoes) {
                exigir(parcela != null && parcela.talhaoId() != null, "Parcela sem Talhão.");
                medida(parcela.area(), Set.of("ha"));
            }
        }
        if (producaoTerritorial != null) {
            exigir(schemaVersao >= 3 && producaoTerritorial.modo() != null && producaoTerritorial.parcelas() != null
                    && producaoTerritorial.parcelas().size() <= 1000, "Fonte da produção ilegível.");
            for (var parcela : producaoTerritorial.parcelas()) {
                exigir(parcela != null && parcela.talhaoId() != null && parcela.declaracao() != null, "Produção territorial sem identidade ou situação.");
                medida(parcela.quantidade(), Set.of("t", "kg"));
            }
        }
        exigir(etapas != null && etapas.size() <= 100, "Limite de 100 etapas por Ciclo.");
        Set<UUID> ids = new HashSet<>();
        for (Etapa etapa : etapas) {
            exigir(etapa != null && etapa.id() != null && ids.add(etapa.id()) && etapa.tipo() != null && etapa.declaracao() != null,
                    "Cada etapa precisa de identidade distinta, tipo e declaração.");
            texto(etapa.nome(), 160);
            if (etapa.solo() != null) {
                exigir(schemaVersao >= 3, "Ajuste explícito do bloco exige schema 3 ou posterior.");
                texto(etapa.solo().ph(), 80); texto(etapa.solo().fonte(), 240);
            }
            exigir(etapa.fonte() != null && etapa.fonte().modo() != null && etapa.fonte().talhaoIds() != null
                    && etapa.fonte().talhaoIds().size() <= 1000 && !etapa.fonte().talhaoIds().contains(null), "Fonte territorial ilegível.");
            exigir(etapa.entradas() != null && etapa.entradas().size() <= 200, "Limite de 200 entradas por etapa.");
            List<Entrada> entradas = new ArrayList<>(etapa.entradas());
            if (etapa.recortes() != null) {
                exigir(schemaVersao >= 3 && etapa.recortes().size() <= 1000, "Recortes da etapa exigem schema 3 ou posterior e até 1000 Talhões.");
                for (var recorte : etapa.recortes()) {
                    exigir(recorte != null && recorte.talhaoId() != null && recorte.declaracao() != null && recorte.entradas() != null
                            && recorte.entradas().size() <= 200, "Recorte sem identidade, declaração ou lista de até 200 entradas.");
                    entradas.addAll(recorte.entradas());
                }
            }
            for (Entrada item : entradas) {
                exigir(item != null && item.id() != null && ids.add(item.id()) && item.declaracao() != null && item.tipo() != null, "Entrada sem identidade distinta, tipo ou declaração.");
                texto(item.produto(), 240); medida(item.quantidade(), UNIDADES);
                if (item.metais() != null) {
                    exigir(schemaVersao >= 7, "Composição de metais exige schema 7.");
                    MetaisAgricolas.validarComposicao(item.metais());
                }
                if (item.mineral() != null) {
                    exigir(schemaVersao >= 2, "Dados de aplicação exigem schema 2 ou posterior.");
                    textoOpcional(item.mineral().grupo(), 80); textoOpcional(item.mineral().densidadeKgM3(), 80);
                    var manual = item.mineral().composicaoManual();
                    if (manual != null) { texto(manual.percentualN(), 80); texto(manual.percentualP2o5(), 80); texto(manual.percentualK2o(), 80); texto(manual.fonte(), 240); }
                }
                if (item.esterco() != null) {
                    exigir(schemaVersao >= 2, "Dados de aplicação exigem schema 2 ou posterior.");
                    textoOpcional(item.esterco().grupoAnimal(), 80); textoOpcional(item.esterco().tipo(), 80);
                    textoOpcional(item.esterco().densidadeKgM3(), 80); textoOpcional(item.esterco().fatorSazonalPercentual(), 80);
                    textoOpcional(item.esterco().percentualN(), 80); textoOpcional(item.esterco().fonte(), 240);
                    if (item.esterco().percentualN() != null || item.esterco().fonte() != null)
                        exigir(schemaVersao >= 4, "Composição de N total do esterco exige schema 4.");
                }
                if (item.vinhaca() != null) {
                    exigir(schemaVersao >= 2, "Dados de aplicação exigem schema 2 ou posterior.");
                    textoOpcional(item.vinhaca().origemTeorN(), 80); textoOpcional(item.vinhaca().nitrogenioTotalKgNM3(), 80); textoOpcional(item.vinhaca().fonte(), 240);
                }
                if (item.co2Fossil() != null) {
                    exigir(schemaVersao >= 5, "Dados de CO2 fóssil exigem schema 5.");
                    texto(item.co2Fossil().tipo(), 80); textoOpcional(item.co2Fossil().fonte(), 400);
                }
            }
        }
    }

    private static void validarContextoAmbiental(ContextoAmbiental contexto) {
        if (contexto == null) return;
        medidaOpcional(contexto.irrigacaoMmAno(), Set.of("mm/ano"));
        medidaOpcional(contexto.profundidadeRaizM(), Set.of("m", "cm"));
        medidaOpcional(contexto.nitrogenioAbsorvidoCulturaKgNHa(), Set.of("kg N/ha"));
        medidaOpcional(contexto.nitrogenioPastejoCppKgN(), Set.of("kg N/ha", "kg N"));
        medidaOpcional(contexto.nitrogenioPastejoSoKgN(), Set.of("kg N/ha", "kg N"));
        medidaOpcional(contexto.fracaoMateriaSecaManual(), Set.of("fracao", "%"));
        medidaOpcional(contexto.fracaoResiduosRemovida(), Set.of("fracao", "%"));
        medidaOpcional(contexto.areaQueimadaHa(), Set.of("ha"));
        medidaOpcional(contexto.fracaoAreaRenovadaAnualmente(), Set.of("fracao", "%"));
        medidaOpcional(contexto.perdaCarbonoSoloTC(), Set.of("t C", "t C/ha", "kg C", "kg C/ha"));
        medidaOpcional(contexto.relacaoCnMateriaOrganicaSolo(), Set.of("C/N", "razao"));
        medidaOpcional(contexto.areaSoloOrganicoHa(), Set.of("ha"));
        textoOpcional(contexto.tipoSoloOrganico(), 120);
        textoOpcional(contexto.tipoResiduoQueimado(), 120);
        exigir(contexto.baseProducao() == null || Set.of("", "MASSA_FRESCA").contains(contexto.baseProducao()), "Base da produção não reconhecida.");
        if (contexto.origens() != null) {
            Set<String> campos = Set.of("irrigacaoMmAno", "profundidadeRaizM", "nitrogenioAbsorvidoCulturaKgNHa",
                    "nitrogenioPastejoCppKgN", "nitrogenioPastejoSoKgN", "fracaoMateriaSecaManual",
                    "fracaoResiduosRemovida", "areaQueimadaHa", "fracaoAreaRenovadaAnualmente", "perdaCarbonoSoloTC",
                    "relacaoCnMateriaOrganicaSolo", "areaSoloOrganicoHa", "tipoSoloOrganico", "tipoResiduoQueimado", "baseProducao");
            exigir(campos.containsAll(contexto.origens().keySet()) && !contexto.origens().containsValue(null), "Origem ambiental ilegível.");
            contexto.origens().forEach((campo, fonte) -> { texto(campo, 120); texto(fonte, 400); });
        }
    }

    private static void validarContextoCarbono(ContextoCarbono contexto) {
        medidaOpcional(contexto.fracaoCarbonoMateriaSeca(), Set.of("fracao", "%"));
        textoOpcional(contexto.fonteFracaoCarbono(), 400);
        if (contexto.lucBrluc() != null) {
            medidaOpcional(contexto.lucBrluc().taxa(), Set.of("tCO2/ha/ano", "t CO2/ha/ano"));
            textoOpcional(contexto.lucBrluc().fonteLuc(), 240);
            textoOpcional(contexto.lucBrluc().periodoBrluc(), 120);
            textoOpcional(contexto.lucBrluc().produtoAgricola(), 160);
            textoOpcional(contexto.lucBrluc().geografiaBrluc(), 240);
        }
    }

    private boolean queimaLegadaPreenchida() {
        if (contextoAmbiental == null) return false;
        return contextoAmbiental.areaQueimadaHa() != null && !contextoAmbiental.areaQueimadaHa().valor().isBlank()
                || contextoAmbiental.tipoResiduoQueimado() != null && !contextoAmbiental.tipoResiduoQueimado().isBlank();
    }

    private static void validarQueima(QueimaAgricola bloco) {
        exigir(bloco.modo() != null, "O bloco de queima precisa declarar o modo territorial.");
        exigir(bloco.recortes() != null && bloco.recortes().size() <= 1000, "Recortes de queima ilegíveis ou acima do limite.");
        Set<UUID> ids = new HashSet<>();
        if (bloco.consolidada() != null) {
            exigir(bloco.consolidada().id() != null && ids.add(bloco.consolidada().id()), "A ocorrência consolidada de queima precisa ter identidade distinta.");
            validarOcorrencia(bloco.consolidada());
        }
        Set<UUID> talhoes = new HashSet<>();
        for (var recorte : bloco.recortes()) {
            exigir(recorte != null && recorte.talhaoId() != null && recorte.id() != null,
                    "Cada ocorrência de queima precisa de Talhão e identidade.");
            exigir(talhoes.add(recorte.talhaoId()), "Cada Talhão pode declarar apenas uma ocorrência de queima.");
            exigir(ids.add(recorte.id()), "As ocorrências de queima precisam ter identidades distintas.");
            validarOcorrencia(recorte.ocorrencia());
        }
        if (bloco.modo() == ModoFonte.CONSOLIDADA)
            exigir(bloco.recortes().isEmpty(), "Queima consolidada não mantém recortes concorrentes.");
        else exigir(bloco.consolidada() == null, "Queima distribuída não mantém ocorrência consolidada concorrente.");
    }

    private static void validarOcorrencia(QueimaAgricola.Ocorrencia ocorrencia) {
        exigir(ocorrencia.declaracao() != null, "Cada ocorrência de queima precisa declarar sua situação.");
        medidaOpcional(ocorrencia.areaQueimadaHa(), Set.of("ha"));
        medidaOpcional(ocorrencia.massaCombustivelKgHa(), Set.of("kg/ha"));
        textoOpcional(ocorrencia.fonte(), 1200);
    }

    static void medidaOpcional(Medida medida, Set<String> unidades) {
        if (medida != null) medida(medida, unidades);
    }

    static void texto(String valor, int limite) { exigir(valor != null && valor.length() <= limite, "Texto ausente ou acima do limite."); }
    private static void textoOpcional(String valor, int limite) { if (valor != null) texto(valor, limite); }
    private static void medida(Medida medida, Set<String> unidades) {
        exigir(medida != null && medida.unidade() != null && unidades.contains(medida.unidade()) && medida.escala() >= 0 && medida.escala() <= 6, "Unidade ou escala não permitida.");
        texto(medida.valor(), 80);
    }
    static void exigir(boolean condicao, String mensagem) { if (!condicao) throw new ApiException(HttpStatus.BAD_REQUEST, mensagem); }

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
        pendencias.addAll(resolverProducao().pendencias());
        if (producaoTerritorial != null && producaoTerritorial.modo() == ModoFonte.DISTRIBUIDA && !"COM_TALHOES".equals(revisao.modoTerritorial()))
            pendencias.add(new Pendencia("producao", "O Inventário sem Talhões exige produção consolidada."));
        verificarAreas(pendencias, revisao);
        Set<UUID> permitidos = new HashSet<>();
        for (JsonNode talhao : revisao.contexto().path("talhoes")) permitidos.add(UUID.fromString(talhao.path("id").asText()));
        if (!permitidos.containsAll(talhaoIds) || new HashSet<>(talhaoIds).size() != talhaoIds.size()
                || ("COM_TALHOES".equals(revisao.modoTerritorial()) && talhaoIds.isEmpty())) {
            pendencias.add(new Pendencia("talhaoIds", "Confira os Talhões participantes no contexto de destino."));
        }
        // O schema antigo continua legível para preservar resultados históricos.
        // Um Documento schema 6 sem o bloco ainda pode ser uma cópia legada:
        // a Biomassa fica pendente, mas a nova funcionalidade não bloqueia por
        // si só a conclusão de um ciclo histórico. Quando o bloco existe, sua
        // declaração e sua completude passam a ser obrigatórias.
        if (schemaVersao >= 6) verificarQueima(pendencias, revisao);
        for (Etapa etapa : etapas) {
            String campo = "etapa:" + etapa.id();
            if (etapa.solo() != null) {
                int antes = pendencias.size();
                verificarValor(pendencias, campo, new Medida(etapa.solo().ph(), "pH", 6), false);
                if (antes == pendencias.size() && new BigDecimal(etapa.solo().ph()).compareTo(new BigDecimal("14")) > 0)
                    pendencias.add(new Pendencia(campo, "O pH explícito deve estar entre 0 e 14."));
                if (etapa.solo().fonte().isBlank()) pendencias.add(new Pendencia(campo, "Informe a fonte do pH explícito do bloco."));
            }
            if (etapa.declaracao() == Declaracao.AUSENTE) pendencias.add(new Pendencia(campo, "Declare o que ocorreu nesta etapa."));
            if (!permitidos.containsAll(etapa.fonte().talhaoIds()) || !talhaoIds.containsAll(etapa.fonte().talhaoIds())
                    || new HashSet<>(etapa.fonte().talhaoIds()).size() != etapa.fonte().talhaoIds().size()
                    || (etapa.fonte().modo() == ModoFonte.DISTRIBUIDA && (etapa.fonte().talhaoIds().isEmpty()
                    || !"COM_TALHOES".equals(revisao.modoTerritorial()) || !new HashSet<>(etapa.fonte().talhaoIds()).equals(new HashSet<>(talhaoIds))))
                    || (etapa.fonte().modo() == ModoFonte.CONSOLIDADA && !etapa.fonte().talhaoIds().isEmpty())) {
                pendencias.add(new Pendencia(campo, "Fonte territorial incompatível com o destino. Confira os Talhões e a distribuição."));
            }
            if (etapa.fonte().modo() == ModoFonte.CONSOLIDADA) {
                if (etapa.recortes() != null && !etapa.recortes().isEmpty()) pendencias.add(new Pendencia(campo, "A etapa consolidada não mantém recortes concorrentes."));
                verificarEntradas(pendencias, campo, etapa.declaracao(), etapa.entradas());
            } else {
                if (!etapa.entradas().isEmpty()) pendencias.add(new Pendencia(campo, "A etapa distribuída não mantém entradas consolidadas concorrentes."));
                var recortes = etapa.recortes() == null ? List.<RecorteEtapa>of() : etapa.recortes();
                var ids = recortes.stream().map(RecorteEtapa::talhaoId).toList();
                if (ids.isEmpty() || ids.size() != new HashSet<>(ids).size() || !new HashSet<>(ids).equals(new HashSet<>(talhaoIds)))
                    pendencias.add(new Pendencia(campo, "Informe entradas ou Não ocorreu em cada Talhão participante da etapa."));
                for (var recorte : recortes) {
                    if (etapa.declaracao() == Declaracao.NAO_OCORREU && recorte.declaracao() != Declaracao.NAO_OCORREU)
                        pendencias.add(new Pendencia(campo, "Concilie a declaração da etapa com os recortes territoriais."));
                    verificarEntradas(pendencias, campo + "/talhao:" + recorte.talhaoId(), recorte.declaracao(), recorte.entradas());
                }
            }
        }
        return List.copyOf(pendencias);
    }

    private void verificarQueima(List<Pendencia> pendencias, InventariosService.Revisao revisao) {
        String campo = "queima";
        if (queima == null) return;
        if ("SEM_TALHOES".equals(revisao.modoTerritorial()) && queima.modo() != ModoFonte.CONSOLIDADA)
            pendencias.add(new Pendencia(campo, "O Inventário sem Talhões exige queima consolidada."));
        if ("COM_TALHOES".equals(revisao.modoTerritorial()) && queima.modo() == ModoFonte.DISTRIBUIDA) {
            Set<UUID> esperados = new HashSet<>(talhaoIds);
            Set<UUID> declarados = new HashSet<>();
            for (var recorte : queima.recortesSeguros()) {
                if (recorte.talhaoId() != null) declarados.add(recorte.talhaoId());
                if (!esperados.contains(recorte.talhaoId()))
                    pendencias.add(new Pendencia(campo, "A ocorrência distribuída precisa pertencer a um Talhão do Ciclo."));
                BigDecimal limite = areaDoTalhao(recorte.talhaoId(), revisao);
                verificarOcorrencia(pendencias, campo + "/talhao:" + recorte.talhaoId(), recorte.ocorrencia(), limite);
            }
            if (!declarados.equals(esperados))
                pendencias.add(new Pendencia(campo, "Declare uma ocorrência de queima em cada Talhão participante."));
        } else if (queima.modo() == ModoFonte.CONSOLIDADA) {
            if (!queima.recortesSeguros().isEmpty()) pendencias.add(new Pendencia(campo, "A queima consolidada não mantém recortes concorrentes."));
            verificarOcorrencia(pendencias, campo, queima.consolidada(), valorSeguro(area));
        } else if ("COM_TALHOES".equals(revisao.modoTerritorial())) {
            if (queima.consolidada() == null)
                pendencias.add(new Pendencia(campo, "Declare uma ocorrência consolidada ou distribua a queima por Talhão."));
            else verificarOcorrencia(pendencias, campo, queima.consolidada(), valorSeguro(area));
        }
    }

    private void verificarOcorrencia(List<Pendencia> pendencias, String campo, QueimaAgricola.Ocorrencia ocorrencia, BigDecimal limiteArea) {
        if (ocorrencia == null) {
            pendencias.add(new Pendencia(campo, "Declare a situação da ocorrência de queima."));
            return;
        }
        if (ocorrencia.declaracao() == Declaracao.AUSENTE) {
            pendencias.add(new Pendencia(campo, "Declare se a queima ocorreu ou não ocorreu."));
            return;
        }
        boolean temArea = temValor(ocorrencia.areaQueimadaHa());
        boolean temMassa = temValor(ocorrencia.massaCombustivelKgHa());
        boolean temTipo = ocorrencia.tipoResiduo() != null;
        boolean temCategoria = ocorrencia.categoriaFatorEmissao() != null;
        if (ocorrencia.declaracao() == Declaracao.NAO_OCORREU) {
            if (temArea || temMassa || temTipo || temCategoria)
                pendencias.add(new Pendencia(campo, "A declaração Não ocorreu não admite dados de uma queima."));
            return;
        }
        if (!temArea) pendencias.add(new Pendencia(campo, "Informe a área efetivamente queimada."));
        else {
            int antes = pendencias.size(); verificarValor(pendencias, campo, ocorrencia.areaQueimadaHa(), true);
            BigDecimal areaInformada = valorSeguro(ocorrencia.areaQueimadaHa());
            if (antes == pendencias.size() && areaInformada != null && limiteArea != null && areaInformada.compareTo(limiteArea) > 0)
                pendencias.add(new Pendencia(campo, "A área queimada não pode superar a área do escopo."));
        }
        if (!temMassa) pendencias.add(new Pendencia(campo, "Informe a massa seca disponível em kg/ha."));
        else verificarValor(pendencias, campo, ocorrencia.massaCombustivelKgHa(), true);
        if (!temTipo) pendencias.add(new Pendencia(campo, "Informe o tipo de resíduo queimado."));
        if (!temCategoria) pendencias.add(new Pendencia(campo, "Informe a categoria dos fatores de emissão."));
        if (ocorrencia.fonte() == null || ocorrencia.fonte().isBlank())
            pendencias.add(new Pendencia(campo, "Informe a fonte dos dados da queima."));
    }

    private BigDecimal areaDoTalhao(UUID talhaoId, InventariosService.Revisao revisao) {
        if (areasTalhoes != null) {
            for (var areaTalhao : areasTalhoes)
                if (Objects.equals(areaTalhao.talhaoId(), talhaoId) && temValor(areaTalhao.area())) return valorSeguro(areaTalhao.area());
        }
        for (JsonNode talhao : revisao.contexto().path("talhoes"))
            if (Objects.equals(talhao.path("id").asText(), Objects.toString(talhaoId, ""))) {
                try { return new BigDecimal(talhao.path("area").asText()); } catch (NumberFormatException ignored) { return null; }
            }
        return null;
    }

    private static boolean temValor(Medida medida) { return medida != null && medida.valor() != null && !medida.valor().isBlank(); }
    private static BigDecimal valorSeguro(Medida medida) {
        if (!temValor(medida) || !medida.valor().matches("-?\\d+(\\.\\d+)?")) return null;
        try { return new BigDecimal(medida.valor()); } catch (NumberFormatException ignored) { return null; }
    }

    private static void verificarEntradas(List<Pendencia> pendencias, String campo, Declaracao declaracao, List<Entrada> entradas) {
            if (declaracao == Declaracao.AUSENTE) pendencias.add(new Pendencia(campo, "Declare o que ocorreu neste recorte."));
            if (declaracao == Declaracao.INFORMADO && entradas.isEmpty()) pendencias.add(new Pendencia(campo, "Adicione as entradas desta etapa ou recorte."));
            if (declaracao == Declaracao.NAO_OCORREU && !entradas.isEmpty())
                pendencias.add(new Pendencia(campo, "A declaração e suas entradas precisam ser conciliadas."));
            for (Entrada item : entradas) {
                String entrada = "entrada:" + item.id();
                if (item.declaracao() == Declaracao.AUSENTE) pendencias.add(new Pendencia(entrada, "Declare o que ocorreu nesta entrada."));
                if (item.declaracao() == Declaracao.INFORMADO) {
                    if (item.produto().isBlank()) pendencias.add(new Pendencia(entrada, "Informe o produto ou operação."));
                    verificarValor(pendencias, entrada, item.quantidade(), false);
                } else if (!item.quantidade().valor().isBlank()) pendencias.add(new Pendencia(entrada, "Confira o valor preenchido junto à declaração da entrada."));
            }
    }

    private void verificarAreas(List<Pendencia> pendencias, InventariosService.Revisao revisao) {
        if ("SEM_TALHOES".equals(revisao.modoTerritorial())) {
            if (areasTalhoes != null && !areasTalhoes.isEmpty()) pendencias.add(new Pendencia("areasTalhoes", "O Inventário sem Talhões não admite parcelas territoriais."));
            return;
        }
        var parcelas = areasTalhoes == null ? List.<AreaTalhao>of() : areasTalhoes;
        var ids = parcelas.stream().map(AreaTalhao::talhaoId).toList();
        if (ids.size() != new HashSet<>(ids).size() || !new HashSet<>(ids).equals(new HashSet<>(talhaoIds)) || ids.isEmpty()) {
            pendencias.add(new Pendencia("areasTalhoes", "Informe uma parcela de área para cada Talhão participante."));
            return;
        }
        Map<UUID, BigDecimal> capacidades = new HashMap<>();
        revisao.contexto().path("talhoes").forEach(t -> capacidades.put(UUID.fromString(t.path("id").asText()), new BigDecimal(t.path("area").asText())));
        BigDecimal soma = BigDecimal.ZERO;
        for (var parcela : parcelas) {
            int antes = pendencias.size();
            verificarValor(pendencias, "areasTalhoes", parcela.area(), true);
            if (pendencias.size() > antes) return;
            BigDecimal valor = new BigDecimal(parcela.area().valor());
            BigDecimal capacidade = capacidades.get(parcela.talhaoId());
            if (capacidade == null || valor.compareTo(capacidade) > 0) pendencias.add(new Pendencia("areasTalhoes", "A parcela deve caber na área congelada do Talhão."));
            soma = soma.add(valor);
        }
        if (pendencias.stream().noneMatch(p -> p.campo().equals("area")) && soma.compareTo(new BigDecimal(area.valor())) != 0)
            pendencias.add(new Pendencia("areasTalhoes", "A soma das parcelas deve coincidir exatamente com a área do Ciclo."));
    }

    public Medida producaoTotal() { return resolverProducao().total(); }

    private record ProducaoResolvida(Medida total, List<Pendencia> pendencias) { }

    private ProducaoResolvida resolverProducao() {
        List<Pendencia> pendencias = new ArrayList<>();
        if (producaoTerritorial == null || producaoTerritorial.modo() == ModoFonte.CONSOLIDADA) {
            if (producaoTerritorial != null && !producaoTerritorial.parcelas().isEmpty())
                pendencias.add(new Pendencia("producao", "A fonte consolidada não mantém parcelas de produção concorrentes."));
            verificarValor(pendencias, "producao", producao, true);
            return new ProducaoResolvida(producao, pendencias);
        }
        if (!producao.valor().isBlank()) pendencias.add(new Pendencia("producao", "A produção distribuída deriva o total; retire o valor consolidado concorrente."));
        var parcelas = producaoTerritorial.parcelas();
        var ids = parcelas.stream().map(ParcelaProducao::talhaoId).toList();
        if (ids.isEmpty() || ids.size() != new HashSet<>(ids).size() || !new HashSet<>(ids).equals(new HashSet<>(talhaoIds)))
            pendencias.add(new Pendencia("producao", "Informe a produção ou Não ocorreu em cada Talhão participante."));
        BigDecimal total = BigDecimal.ZERO;
        for (var parcela : parcelas) {
            if (parcela.declaracao() == Declaracao.AUSENTE) pendencias.add(new Pendencia("producao", "Declare a produção de cada Talhão."));
            else if (parcela.declaracao() == Declaracao.NAO_OCORREU) {
                if (!parcela.quantidade().valor().isBlank()) pendencias.add(new Pendencia("producao", "Não ocorreu não admite quantidade de produção."));
            } else {
                int antes = pendencias.size();
                verificarValor(pendencias, "producao", parcela.quantidade(), true);
                if (antes == pendencias.size()) {
                    BigDecimal quantidade = new BigDecimal(parcela.quantidade().valor());
                    total = total.add("kg".equals(parcela.quantidade().unidade()) ? quantidade.movePointLeft(3) : quantidade);
                }
            }
        }
        if (total.signum() <= 0) pendencias.add(new Pendencia("producao", "A produção total derivada deve ser maior que zero."));
        return new ProducaoResolvida(new Medida(pendencias.isEmpty() ? total.stripTrailingZeros().toPlainString() : "", "t", 9), pendencias);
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
