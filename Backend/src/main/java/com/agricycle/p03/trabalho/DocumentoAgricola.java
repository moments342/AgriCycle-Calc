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
        ContextoAmbiental contextoAmbiental, ContextoCarbono contextoCarbono, QueimaAgricola queima, ErosaoAgricola erosao,
        MetaisAgricolas metais, OperacoesCiclo operacoes, List<ResiduoSolido> residuosSolidos, Safra safra) {
    public DocumentoAgricola(int schemaVersao, String nome, String culturaCodigo, String dataInicial,
            String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas,
            List<AreaTalhao> areasTalhoes, ProducaoTerritorial producaoTerritorial, List<Ocupacao> ocupacoes,
            ContextoAmbiental contextoAmbiental, ContextoCarbono contextoCarbono, QueimaAgricola queima, ErosaoAgricola erosao,
            MetaisAgricolas metais, OperacoesCiclo operacoes, List<ResiduoSolido> residuosSolidos) {
        this(schemaVersao, nome, culturaCodigo, dataInicial, dataFinal, area, producao, talhaoIds, etapas,
                areasTalhoes, producaoTerritorial, ocupacoes, contextoAmbiental, contextoCarbono, queima, erosao,
                metais, operacoes, residuosSolidos, null);
    }
    public DocumentoAgricola(int schemaVersao, String nome, String culturaCodigo, String dataInicial,
            String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas,
            List<AreaTalhao> areasTalhoes, ProducaoTerritorial producaoTerritorial, List<Ocupacao> ocupacoes,
            ContextoAmbiental contextoAmbiental, ContextoCarbono contextoCarbono, QueimaAgricola queima, ErosaoAgricola erosao,
            MetaisAgricolas metais, OperacoesCiclo operacoes) {
        this(schemaVersao, nome, culturaCodigo, dataInicial, dataFinal, area, producao, talhaoIds, etapas,
                areasTalhoes, producaoTerritorial, ocupacoes, contextoAmbiental, contextoCarbono, queima, erosao, metais, operacoes, null);
    }
    public DocumentoAgricola(int schemaVersao, String nome, String culturaCodigo, String dataInicial,
            String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas,
            List<AreaTalhao> areasTalhoes, ProducaoTerritorial producaoTerritorial, List<Ocupacao> ocupacoes,
            ContextoAmbiental contextoAmbiental, ContextoCarbono contextoCarbono, QueimaAgricola queima, ErosaoAgricola erosao) {
        this(schemaVersao, nome, culturaCodigo, dataInicial, dataFinal, area, producao, talhaoIds, etapas,
                areasTalhoes, producaoTerritorial, ocupacoes, contextoAmbiental, contextoCarbono, queima, erosao, null, null);
    }
    public DocumentoAgricola(int schemaVersao, String nome, String culturaCodigo, String dataInicial,
            String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas,
            List<AreaTalhao> areasTalhoes, ProducaoTerritorial producaoTerritorial, List<Ocupacao> ocupacoes,
            ContextoAmbiental contextoAmbiental, ContextoCarbono contextoCarbono, QueimaAgricola queima) {
        this(schemaVersao, nome, culturaCodigo, dataInicial, dataFinal, area, producao, talhaoIds, etapas,
                areasTalhoes, producaoTerritorial, ocupacoes, contextoAmbiental, contextoCarbono, queima, null, null, null);
    }
    /** Compatibilidade para documentos criados antes da integração dos motores de nitrogênio. */
    public DocumentoAgricola(int schemaVersao, String nome, String culturaCodigo, String dataInicial,
            String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas,
            List<AreaTalhao> areasTalhoes, ProducaoTerritorial producaoTerritorial, List<Ocupacao> ocupacoes) {
        this(schemaVersao, nome, culturaCodigo, dataInicial, dataFinal, area, producao, talhaoIds, etapas,
                areasTalhoes, producaoTerritorial, ocupacoes, null, null, null, null, null, null);
    }
    /** Compatibilidade para documentos com contexto ambiental, antes do contrato de Carbono. */
    public DocumentoAgricola(int schemaVersao, String nome, String culturaCodigo, String dataInicial,
            String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas,
            List<AreaTalhao> areasTalhoes, ProducaoTerritorial producaoTerritorial, List<Ocupacao> ocupacoes,
            ContextoAmbiental contextoAmbiental) {
        this(schemaVersao, nome, culturaCodigo, dataInicial, dataFinal, area, producao, talhaoIds, etapas,
                areasTalhoes, producaoTerritorial, ocupacoes, contextoAmbiental, null, null, null, null, null);
    }
    /** Compatibilidade para documentos com contexto de Carbono antes do bloco canônico de queima. */
    public DocumentoAgricola(int schemaVersao, String nome, String culturaCodigo, String dataInicial,
            String dataFinal, Medida area, Medida producao, List<UUID> talhaoIds, List<Etapa> etapas,
            List<AreaTalhao> areasTalhoes, ProducaoTerritorial producaoTerritorial, List<Ocupacao> ocupacoes,
            ContextoAmbiental contextoAmbiental, ContextoCarbono contextoCarbono) {
        this(schemaVersao, nome, culturaCodigo, dataInicial, dataFinal, area, producao, talhaoIds, etapas,
                areasTalhoes, producaoTerritorial, ocupacoes, contextoAmbiental, contextoCarbono, null, null, null, null);
    }
    public enum Declaracao { AUSENTE, INFORMADO, NAO_OCORREU }
    public enum TipoEntrada { MATERIAL, FERTILIZANTE_MINERAL, FERTILIZANTE_ORGANICO, FERTILIZANTE_FOLIAR, NUTRIENTE,
        VINHACA, CINZAS_CANA, TORTA_FILTRO, CORRETIVO, SEMENTE, DEFENSIVO, ADJUVANTE, EMBALAGEM, AGUA, ENERGIA, COMBUSTIVEL, OPERACAO }
    public enum MaterialPlantio { SEMENTE, MUDA, COLMO, INOCULANTE, OUTRO }
    public enum ClasseDefensivo { INSETICIDA, HERBICIDA, FUNGICIDA, BACTERICIDA, RODENTICIDA, DESINFETANTE, OLEO_MINERAL,
        REGULADOR_CRESCIMENTO, ACARICIDA, NEMATICIDA, INSETICIDA_ACARICIDA, OUTRO }
    public enum TipoEtapa { CORRECAO_SOLO, PLANTIO, FERTILIZACAO_BASE, FERTILIZACAO_COBERTURA, IRRIGACAO, DEFENSIVOS, COLHEITA, TRANSPORTE_INTERNO }
    public enum ModoFonte { CONSOLIDADA, DISTRIBUIDA }
    public enum TipoOcupacao { CONSORCIO, AREAS_SEPARADAS }
    public enum ModoOperacoes { RESUMIDO, DETALHADO }
    public enum ModoAlocacaoOperacoes { SIMPLES, MANUAL, AVANCADA }
    public enum TierOperacao { TIER_2, TIER_3 }
    public enum TratamentoAlocacaoOperacao { DONATE_LOADS, NEUTRAL, RECEIVE_LOADS }
    public record Ocupacao(UUID cicloId, UUID talhaoId, TipoOcupacao tipo) { }
    public record Medida(String valor, String unidade, int escala) { }
    public enum Estacao {
        VERAO("verão"), INVERNO("inverno");

        private final String rotulo;
        Estacao(String rotulo) { this.rotulo = rotulo; }
        String nomeDoCiclo(String talhao) { return "Ciclo de " + rotulo + " " + talhao; }
    }
    public record Safra(Estacao estacao, Medida produtividade) { }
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
            Map<String, String> origens, PersonalizacaoFatores personalizacaoProducao, Medida fracaoMateriaSecaNecessaria, PersonalizacaoFatores personalizacaoNitrogenio) {
    }
    /** Entradas exclusivas dos motores de Carbon Uptake e LUC BRLUC. */
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record ContextoCarbono(Medida fracaoCarbonoMateriaSeca, String fonteFracaoCarbono, LucBrluc lucBrluc) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    /** Taxa externa necessária; fonteLuc conserva somente a referência histórica, sem bloquear o cálculo. */
    public record LucBrluc(Medida taxa, String fonteLuc, String periodoBrluc, String produtoAgricola, String geografiaBrluc) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Vinhaca(String origemTeorN, String nitrogenioTotalKgNM3, String fonte, PersonalizacaoFatores personalizacao,
                          String p2o5KgM3, String k2oKgM3) {
        public Vinhaca(String origemTeorN, String nitrogenioTotalKgNM3, String fonte, PersonalizacaoFatores personalizacao) {
            this(origemTeorN, nitrogenioTotalKgNM3, fonte, personalizacao, null, null);
        }
        public Vinhaca(String origemTeorN, String nitrogenioTotalKgNM3, String fonte) { this(origemTeorN, nitrogenioTotalKgNM3, fonte, null); }
    }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record ComposicaoResiduo(String percentualN, String percentualP2o5, String percentualK2o) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Co2Fossil(String tipo, String fonte) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Entrada(UUID id, String produto, TipoEntrada tipo, Medida quantidade, Declaracao declaracao,
                          Mineral mineral, Esterco esterco, Vinhaca vinhaca, Co2Fossil co2Fossil, MetaisAgricolas.Composicao metais,
                          List<PestLciAgricola> pestLci, MaterialPlantio materialPlantio, ClasseDefensivo classeDefensivo, ComposicaoResiduo composicaoResiduo,
                          String referenciaIcv) {
        boolean tipoRetirado() {
            return tipo == TipoEntrada.COMBUSTIVEL || tipo == TipoEntrada.OPERACAO
                    || tipo == TipoEntrada.ENERGIA || tipo == TipoEntrada.EMBALAGEM
                    || quantidade != null && unidadeOperacional(quantidade.unidade());
        }
        static List<Entrada> copiarInsumos(List<Entrada> entradas) {
            return entradas.stream().filter(e -> !e.tipoRetirado()).map(Entrada::copiar).toList();
        }
        private Entrada copiar() {
            return new Entrada(UUID.randomUUID(), produto, tipo, quantidade, declaracao, mineral, esterco, vinhaca, co2Fossil, metais,
                    pestLci == null ? null : pestLci.stream().map(PestLciAgricola::copiar).toList(),
                    materialPlantio, classeDefensivo, composicaoResiduo, referenciaIcv);
        }
        public Entrada(UUID id, String produto, TipoEntrada tipo, Medida quantidade, Declaracao declaracao,
                       Mineral mineral, Esterco esterco, Vinhaca vinhaca, Co2Fossil co2Fossil, MetaisAgricolas.Composicao metais,
                       List<PestLciAgricola> pestLci) {
            this(id, produto, tipo, quantidade, declaracao, mineral, esterco, vinhaca, co2Fossil, metais, pestLci, null, null, null, null);
        }
        public Entrada(UUID id, String produto, TipoEntrada tipo, Medida quantidade, Declaracao declaracao,
                       Mineral mineral, Esterco esterco, Vinhaca vinhaca, Co2Fossil co2Fossil, MetaisAgricolas.Composicao metais) {
            this(id, produto, tipo, quantidade, declaracao, mineral, esterco, vinhaca, co2Fossil, metais, null);
        }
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
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    @com.fasterxml.jackson.databind.annotation.JsonSerialize(using = AjusteSoloSerializer.class)
    public record AjusteSolo(String ph, String fonte, PersonalizacaoFatores personalizacao, @com.fasterxml.jackson.annotation.JsonIgnore boolean phPresente, String phNecessario) {
        public AjusteSolo(String ph, String fonte) { this(ph, fonte, null, true, null); }
        public AjusteSolo(String ph, String fonte, PersonalizacaoFatores personalizacao) { this(ph, fonte, personalizacao, true, null); }
        @com.fasterxml.jackson.annotation.JsonCreator
        public static AjusteSolo doJson(@com.fasterxml.jackson.annotation.JsonProperty("ph") JsonNode ph,
                                       @com.fasterxml.jackson.annotation.JsonProperty("fonte") String fonte,
                                       @com.fasterxml.jackson.annotation.JsonProperty("personalizacao") PersonalizacaoFatores personalizacao,
                                       @com.fasterxml.jackson.annotation.JsonProperty("phNecessario") JsonNode necessario) {
            if (ph != null && !ph.isNull() && !ph.isTextual()) throw new IllegalArgumentException("pH deve conservar o texto decimal.");
            if (necessario != null && !necessario.isNull() && !necessario.isTextual()) throw new IllegalArgumentException("pH necessário deve conservar o texto decimal.");
            return new AjusteSolo(ph == null || ph.isNull() ? null : ph.asText(), fonte, personalizacao, ph != null || fonte == null && necessario == null,
                    necessario == null ? null : necessario.isNull() ? "" : necessario.asText());
        }
        boolean usaPh() { return personalizacao == null ? phPresente : personalizacao.ativo() && personalizacao.campos().contains("ph"); }
    }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Etapa(UUID id, TipoEtapa tipo, String nome, Declaracao declaracao, Fonte fonte, List<Entrada> entradas, List<RecorteEtapa> recortes, AjusteSolo solo) {
        boolean tipoRetirado() {
            return tipo == TipoEtapa.COLHEITA || tipo == TipoEtapa.TRANSPORTE_INTERNO;
        }
    }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record OperacoesCiclo(ModoOperacoes modo, ModoAlocacaoOperacoes modoAlocacao, ResumoOperacoes resumo,
                                 List<Operacao> operacoes, SistemaAlocacaoOperacoes alocacao) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record ResumoOperacoes(UUID id, Medida consumo, String fracaoBiodiesel, String fonte) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record Operacao(UUID id, String nomeOperacao, TierOperacao tier, Medida consumo, Medida rendimento,
                           String fracaoBiodiesel, String fatorAlocacao, String alvoAlocacao, String anosOperacao,
                           String equipamento, String fonte) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record SistemaAlocacaoOperacoes(String anosSistema, String dataPlantioPrimeiraCultura,
                                           String dataColheitaUltimaCultura, List<LinhaAlocacaoOperacao> culturas) { }
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    public record LinhaAlocacaoOperacao(UUID id, String nomeCultura, String fracaoArea, String diasInformados,
                                        String diasPadrao, TratamentoAlocacaoOperacao tratamento, PersonalizacaoFatores personalizacao) {
        public LinhaAlocacaoOperacao(UUID id, String nomeCultura, String fracaoArea, String diasInformados, String diasPadrao, TratamentoAlocacaoOperacao tratamento) { this(id, nomeCultura, fracaoArea, diasInformados, diasPadrao, tratamento, null); }
    }
    public record Pendencia(String campo, String mensagem) { }
    private static final Set<String> UNIDADES = Set.of("kg/ha", "t/ha", "L/ha", "m3/ha", "mm", "kg", "t", "L", "m3",
            "h", "km", "kWh", "kWh/ha", "MJ", "MJ/ha", "un", "un/ha");

    public static DocumentoAgricola vazio() {
        return new DocumentoAgricola(11, "", "", "", "", new Medida("", "ha", 6), new Medida("", "t", 6), List.of(), List.of(), null, null, null, null, null, null);
    }

    static DocumentoAgricola iniciarSafra(Estacao estacao, UUID talhao, String nome, String hectares) {
        var area = new Medida(hectares, "ha", 6);
        return new DocumentoAgricola(11, estacao.nomeDoCiclo(nome), "", "", "", area, new Medida("", "t", 6),
                List.of(talhao), List.of(), List.of(new AreaTalhao(talhao, area)), null, null, null, null,
                null, null, null, null, null, new Safra(estacao, new Medida("", "t/ha", 2)));
    }

    Map<UUID, Etapa> etapasLegadas() {
        Map<UUID, Etapa> tipos = new HashMap<>();
        for (var etapa : etapas) if (etapa.tipoRetirado()) tipos.put(etapa.id(), etapa);
        return tipos;
    }

    static boolean unidadeOperacional(String unidade) {
        return unidade != null && switch (unidade) {
            case "h", "km", "kWh", "kWh/ha", "MJ", "MJ/ha" -> true;
            default -> false;
        };
    }

    // O rascunho guarda o histórico. Resumos, pendências e motores usam apenas insumos ativos.
    DocumentoAgricola paraCalculo() {
        if (operacoes == null && etapasLegadas().isEmpty() && insumosLegados().isEmpty()) return this;
        var ativas = etapas.stream().filter(e -> !e.tipoRetirado()).map(e -> new Etapa(e.id(), e.tipo(), e.nome(), e.declaracao(), e.fonte(),
                e.entradas().stream().filter(i -> !i.tipoRetirado()).toList(),
                e.recortes() == null ? null : e.recortes().stream().map(r -> new RecorteEtapa(r.talhaoId(), r.declaracao(),
                        r.entradas().stream().filter(i -> !i.tipoRetirado()).toList())).toList(), e.solo())).toList();
        return new DocumentoAgricola(schemaVersao, nome, culturaCodigo, dataInicial, dataFinal, area, producao,
                talhaoIds, ativas, areasTalhoes, producaoTerritorial, ocupacoes, contextoAmbiental, contextoCarbono,
                queima, erosao, metais, null, residuosSolidos, safra);
    }

    Map<UUID, Entrada> insumosLegados() {
        Map<UUID, Entrada> tipos = new HashMap<>();
        for (var etapa : etapas) {
            for (var entrada : etapa.entradas()) if (entrada.tipoRetirado()) tipos.put(entrada.id(), entrada);
            if (etapa.recortes() != null) for (var recorte : etapa.recortes())
                for (var entrada : recorte.entradas()) if (entrada.tipoRetirado()) tipos.put(entrada.id(), entrada);
        }
        return tipos;
    }

    boolean temDadosDeSafra() {
        return safra != null && (!culturaCodigo.isBlank() || !dataInicial.isBlank() || !dataFinal.isBlank()
                || !safra.produtividade().valor().isBlank() || etapas.stream().anyMatch(e -> !e.tipoRetirado()) || contextoAmbiental != null
                || contextoCarbono != null || queima != null || erosao != null || metais != null);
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
            throw new ApiException(HttpStatus.BAD_REQUEST, "Não conseguimos ler os dados deste Ciclo. Use o formulário atual para conferir os campos antes de salvar novamente.");
        }
    }

    private void validarEstrutura() {
        exigir(schemaVersao >= 1 && schemaVersao <= 11, "Este formulário usa uma versão que não está disponível no sistema. Acesse o ciclo pela versão atual do formulário.");
        // Operações e resíduos sólidos congelados: dados legados são preservados sem validação ativa.
        if (erosao != null) {
            exigir(schemaVersao >= 7, "Atualize o formulário do Ciclo antes de informar os dados de erosão.");
            erosao.validarEstrutura();
            exigir(!erosao.temPersonalizacao() && !erosao.temDadosNecessarios() || schemaVersao >= 11, "Atualize o Documento para preservar os fatores personalizados e dados necessários de erosão.");
        }
        if (metais != null) {
            exigir(schemaVersao >= 7, "Atualize o formulário do Ciclo antes de informar os teores de metais.");
            metais.validarEstrutura();
        }
        texto(nome, safra == null ? 160 : 160 + "Ciclo de inverno ".length()); texto(culturaCodigo, 160); texto(dataInicial, 40); texto(dataFinal, 40);
        medida(area, Set.of("ha")); medida(producao, Set.of("t", "kg"));
        if (contextoAmbiental != null) {
            exigir(schemaVersao >= 4, "Atualize o formulário do Ciclo antes de informar os parâmetros ambientais.");
            if (contextoAmbiental.personalizacaoProducao() != null) exigir(schemaVersao >= 11, "Atualize o Documento para preservar os fatores personalizados de produção.");
            if (contextoAmbiental.personalizacaoNitrogenio() != null) exigir(schemaVersao >= 11, "Atualize o Documento para preservar os fatores personalizados de nitrogênio.");
            validarContextoAmbiental(contextoAmbiental);
        }
        if (contextoCarbono != null) {
            exigir(schemaVersao >= 5, "Atualize o formulário do Ciclo antes de informar os dados de carbono.");
            validarContextoCarbono(contextoCarbono);
        }
        if (queima != null) {
            exigir(schemaVersao >= 6, "Atualize o formulário do Ciclo antes de registrar a queima de biomassa.");
            exigir(!queimaLegadaPreenchida(), "Há dados de queima no formato anterior e no formulário atual. Confira a atualização do registro para manter apenas uma declaração de queima.");
            validarQueima(queima);
        }
        exigir(talhaoIds != null && talhaoIds.size() <= 1000 && !talhaoIds.contains(null), "Confira a seleção de Talhões. Selecione apenas Talhões disponíveis, até o limite de 1000.");
        if (ocupacoes != null) {
            exigir(schemaVersao >= 3 && ocupacoes.size() <= 10000, "Atualize o formulário do Ciclo para registrar a ocupação da área. O limite é de 10.000 relações entre Ciclos.");
            Set<String> relacoes = new HashSet<>();
            for (var ocupacao : ocupacoes) exigir(ocupacao != null && ocupacao.cicloId() != null && ocupacao.tipo() != null
                    && relacoes.add(ocupacao.cicloId() + "/" + ocupacao.talhaoId()), "Confira o Ciclo, o tipo de ocupação e a área de cada relação. Não repita a mesma relação de ocupação.");
        }
        if (areasTalhoes != null) {
            exigir(schemaVersao >= 3 && areasTalhoes.size() <= 1000, "Atualize o formulário do Ciclo para distribuir a área por Talhão. O limite é de 1.000 parcelas.");
            for (var parcela : areasTalhoes) {
                exigir(parcela != null && parcela.talhaoId() != null, "Parcela sem Talhão.");
                medida(parcela.area(), Set.of("ha"));
            }
        }
        if (safra != null) {
            exigir(schemaVersao == 11 && safra.estacao() != null && talhaoIds.size() == 1,
                    "O ciclo de safra deve pertencer a um único Talhão e ter uma estação definida.");
            exigir(areasTalhoes != null && areasTalhoes.equals(List.of(new AreaTalhao(talhaoIds.getFirst(), area))),
                    "Informe a área cultivada para o Talhão deste Ciclo.");
            medida(safra.produtividade(), Set.of("t/ha", "kg/ha"));
            exigir(safra.produtividade().escala() == 2 && producao.valor().isBlank() && producaoTerritorial == null,
                    "Informe somente a produtividade do Talhão, com até duas casas decimais.");
        }
        if (producaoTerritorial != null) {
            exigir(schemaVersao >= 3 && producaoTerritorial.modo() != null && producaoTerritorial.parcelas() != null
                    && producaoTerritorial.parcelas().size() <= 1000, "Confira a forma de informar a produção e os Talhões selecionados. O limite é de 1000 Talhões.");
            for (var parcela : producaoTerritorial.parcelas()) {
                exigir(parcela != null && parcela.talhaoId() != null && parcela.declaracao() != null, "Produção territorial sem identidade ou situação.");
                medida(parcela.quantidade(), Set.of("t", "kg"));
            }
        }
        exigir(etapas != null && etapas.size() <= 100, "Limite de 100 etapas por Ciclo.");
        Set<UUID> ids = new HashSet<>();
        for (Etapa etapa : etapas) {
            exigir(etapa != null && etapa.id() != null && ids.add(etapa.id()) && etapa.tipo() != null && etapa.declaracao() != null,
                    "Há uma etapa incompleta ou repetida. Confira o tipo e a situação de cada etapa e adicione novamente a que estiver com problema.");
            texto(etapa.nome(), 160);
            if (etapa.solo() != null) {
                exigir(schemaVersao >= 3, "Atualize o formulário do Ciclo antes de informar o pH específico da etapa.");
                textoOpcional(etapa.solo().ph(), 80); textoOpcional(etapa.solo().fonte(), 240);
                textoOpcional(etapa.solo().phNecessario(), 80);
                if (etapa.solo().phNecessario() != null) exigir(schemaVersao >= 11, "Atualize o Documento para preservar o pH necessário separado dos ajustes.");
                if (etapa.solo().personalizacao() != null) {
                    exigir(schemaVersao >= 11, "Atualize o Documento para preservar a seleção dos fatores personalizados.");
                    etapa.solo().personalizacao().validar(Set.of("ph"));
                }
            }
            exigir(etapa.fonte() != null && etapa.fonte().modo() != null && etapa.fonte().talhaoIds() != null
                    && etapa.fonte().talhaoIds().size() <= 1000 && !etapa.fonte().talhaoIds().contains(null), "Confira a forma de informar as áreas e os Talhões selecionados. O limite é de 1000 Talhões.");
            exigir(etapa.entradas() != null && etapa.entradas().size() <= 200, "Limite de 200 entradas por etapa.");
            List<Entrada> entradas = new ArrayList<>(etapa.entradas());
            if (etapa.recortes() != null) {
                exigir(schemaVersao >= 3 && etapa.recortes().size() <= 1000, "Atualize o formulário do Ciclo para distribuir as entradas da etapa. O limite é de 1.000 Talhões por etapa.");
                for (var recorte : etapa.recortes()) {
                    exigir(recorte != null && recorte.talhaoId() != null && recorte.declaracao() != null && recorte.entradas() != null
                            && recorte.entradas().size() <= 200, "Recorte sem identidade, declaração ou lista de até 200 entradas.");
                    entradas.addAll(recorte.entradas());
                }
            }
            for (Entrada item : entradas) {
                exigir(item != null && item.id() != null && ids.add(item.id()) && item.declaracao() != null && item.tipo() != null, "Entrada sem identidade distinta, tipo ou declaração.");
                texto(item.produto(), 240); medida(item.quantidade(), UNIDADES);
                if (item.referenciaIcv() != null) {
                    texto(item.referenciaIcv(), 40);
                    var referencia = CatalogoInsumosIcv.buscar(item.referenciaIcv());
                    exigir(referencia != null && referencia.tipo() == item.tipo(), "Selecione uma referência ICVCalc compatível com o tipo da entrada.");
                }
                exigir(item.materialPlantio() == null || item.tipo() == TipoEntrada.SEMENTE, "Material de plantio só se aplica a entradas de Plantio.");
                exigir(item.classeDefensivo() == null || item.tipo() == TipoEntrada.DEFENSIVO, "Classe só se aplica a entradas de defensivo.");
                if (item.composicaoResiduo() != null) {
                    exigir(item.tipo() == TipoEntrada.CINZAS_CANA || item.tipo() == TipoEntrada.TORTA_FILTRO,
                            "A composição de resíduo da cana só se aplica a cinzas e torta de filtro.");
                    textoOpcional(item.composicaoResiduo().percentualN(), 80);
                    textoOpcional(item.composicaoResiduo().percentualP2o5(), 80);
                    textoOpcional(item.composicaoResiduo().percentualK2o(), 80);
                }
                if (item.pestLci() != null) {
                    exigir(schemaVersao >= 9 && item.tipo() == TipoEntrada.DEFENSIVO && item.pestLci().size() <= 200,
                            "Use o formulário atual de aplicação de defensivo para informar os resultados PestLCI. O limite é de 200 substâncias por aplicação.");
                    for (var registro : item.pestLci()) {
                        exigir(registro != null && registro.id() != null && ids.add(registro.id()), "Resultado PestLCI sem identidade distinta.");
                        registro.validarEstrutura();
                    }
                }
                if (item.metais() != null) {
                    exigir(schemaVersao >= 7, "Atualize o formulário do Ciclo antes de informar a composição de metais da aplicação.");
                    MetaisAgricolas.validarComposicao(item.metais());
                }
                if (item.mineral() != null) {
                    exigir(schemaVersao >= 2, "Atualize o formulário do Ciclo antes de detalhar as aplicações agrícolas.");
                    textoOpcional(item.mineral().grupo(), 80); textoOpcional(item.mineral().densidadeKgM3(), 80);
                    var manual = item.mineral().composicaoManual();
                    if (manual != null) { texto(manual.percentualN(), 80); texto(manual.percentualP2o5(), 80); texto(manual.percentualK2o(), 80); textoOpcional(manual.fonte(), 240); }
                }
                if (item.esterco() != null) {
                    exigir(schemaVersao >= 2, "Atualize o formulário do Ciclo antes de detalhar as aplicações agrícolas.");
                    textoOpcional(item.esterco().grupoAnimal(), 80); textoOpcional(item.esterco().tipo(), 80);
                    textoOpcional(item.esterco().densidadeKgM3(), 80); textoOpcional(item.esterco().fatorSazonalPercentual(), 80);
                    textoOpcional(item.esterco().percentualN(), 80); textoOpcional(item.esterco().fonte(), 240);
                    if (item.esterco().percentualN() != null || item.esterco().fonte() != null)
                        exigir(schemaVersao >= 4, "Atualize o formulário do Ciclo antes de informar o nitrogênio total do esterco.");
                }
                if (item.vinhaca() != null) {
                    exigir(schemaVersao >= 2, "Atualize o formulário do Ciclo antes de detalhar as aplicações agrícolas.");
                    textoOpcional(item.vinhaca().origemTeorN(), 80); textoOpcional(item.vinhaca().nitrogenioTotalKgNM3(), 80); textoOpcional(item.vinhaca().fonte(), 240);
                    textoOpcional(item.vinhaca().p2o5KgM3(), 80); textoOpcional(item.vinhaca().k2oKgM3(), 80);
                    if (item.vinhaca().personalizacao() != null) {
                        exigir(schemaVersao >= 11, "Atualize o Documento para preservar os fatores personalizados da vinhaça.");
                        item.vinhaca().personalizacao().validar(Set.of(FatoresAplicacoes.N_VINHACA));
                    }
                }
                if (item.co2Fossil() != null) {
                    exigir(schemaVersao >= 5, "Atualize o formulário do Ciclo antes de classificar as fontes de CO2 fóssil.");
                    texto(item.co2Fossil().tipo(), 80); textoOpcional(item.co2Fossil().fonte(), 400);
                }
            }
        }
    }

    private static void validarEstruturaOperacoes(OperacoesCiclo bloco) {
        exigir(bloco.modo() != null && bloco.modoAlocacao() != null,
                "Escolha como informar as operações agrícolas e como distribuir o consumo entre as culturas.");
        if (bloco.resumo() != null) {
            exigir(bloco.resumo().id() != null, "Não foi possível identificar este resumo de combustível. Confira o registro no formulário atual.");
            medida(bloco.resumo().consumo(), Set.of("L/ha"));
            textoOpcional(bloco.resumo().fracaoBiodiesel(), 80);
            textoOpcional(bloco.resumo().fonte(), 1200);
        }
        if (bloco.operacoes() != null) {
            exigir(bloco.operacoes().size() <= 200, "Limite de 200 operações agrícolas.");
            Set<UUID> ids = new HashSet<>();
            for (Operacao operacao : bloco.operacoes()) {
                exigir(operacao != null && operacao.id() != null && ids.add(operacao.id()),
                        "Há uma operação repetida ou sem identificação. Confira a lista e adicione novamente a operação com problema.");
                textoOpcional(operacao.nomeOperacao(), 240);
                textoOpcional(operacao.fracaoBiodiesel(), 80);
                textoOpcional(operacao.fatorAlocacao(), 80);
                textoOpcional(operacao.alvoAlocacao(), 240);
                textoOpcional(operacao.anosOperacao(), 80);
                textoOpcional(operacao.equipamento(), 240);
                textoOpcional(operacao.fonte(), 1200);
                if (operacao.consumo() != null) medida(operacao.consumo(), Set.of("L/ha", "kg/ha", "L/h"));
                if (operacao.rendimento() != null) medida(operacao.rendimento(), Set.of("ha/h", "t/h"));
            }
        }
        if (bloco.alocacao() != null) {
            textoOpcional(bloco.alocacao().anosSistema(), 80);
            textoOpcional(bloco.alocacao().dataPlantioPrimeiraCultura(), 40);
            textoOpcional(bloco.alocacao().dataColheitaUltimaCultura(), 40);
            exigir(bloco.alocacao().culturas() != null && bloco.alocacao().culturas().size() <= 100,
                    "O sistema de alocação precisa de até 100 culturas.");
            Set<UUID> ids = new HashSet<>();
            for (LinhaAlocacaoOperacao linha : bloco.alocacao().culturas()) {
                exigir(linha != null && linha.id() != null && ids.add(linha.id()),
                        "Há uma cultura repetida ou sem identificação na alocação. Confira a lista e adicione novamente a linha com problema.");
                if (linha.personalizacao() != null) linha.personalizacao().validar(Set.copyOf(FatoresOperacoes.CAMPOS));
                textoOpcional(linha.nomeCultura(), 160);
                textoOpcional(linha.fracaoArea(), 80);
                textoOpcional(linha.diasInformados(), 80);
                textoOpcional(linha.diasPadrao(), 80);
            }
        }
    }

    private static void validarContextoAmbiental(ContextoAmbiental contexto) {
        if (contexto == null) return;
        if (contexto.personalizacaoProducao() != null) contexto.personalizacaoProducao().validar(Set.of("fracaoMateriaSecaManual", "fracaoCarbonoMateriaSeca"));
        medidaOpcional(contexto.irrigacaoMmAno(), Set.of("mm/ano"));
        medidaOpcional(contexto.profundidadeRaizM(), Set.of("m", "cm"));
        medidaOpcional(contexto.nitrogenioAbsorvidoCulturaKgNHa(), Set.of("kg N/ha"));
        // Pastejo congelado: valores legados permanecem guardados e não bloqueiam o documento.
        medidaOpcional(contexto.fracaoMateriaSecaManual(), Set.of("fracao", "%"));
        medidaOpcional(contexto.fracaoMateriaSecaNecessaria(), Set.of("fracao", "%"));
        medidaOpcional(contexto.fracaoResiduosRemovida(), Set.of("fracao", "%"));
        medidaOpcional(contexto.areaQueimadaHa(), Set.of("ha"));
        if (contexto.personalizacaoNitrogenio() != null) contexto.personalizacaoNitrogenio().validar(Set.of("fracaoAreaRenovadaAnualmente"));
        medidaOpcional(contexto.fracaoAreaRenovadaAnualmente(), Set.of("fracao", "%"));
        medidaOpcional(contexto.perdaCarbonoSoloTC(), Set.of("t C", "t C/ha", "kg C", "kg C/ha"));
        medidaOpcional(contexto.relacaoCnMateriaOrganicaSolo(), Set.of("C/N", "razao"));
        // Solos orgânicos congelados: os dados históricos não participam da validação ativa.
        textoOpcional(contexto.tipoResiduoQueimado(), 120);
        exigir(contexto.baseProducao() == null || Set.of("", "MASSA_FRESCA").contains(contexto.baseProducao()), "Este cálculo aceita produção em massa fresca. Confira a base da produção informada.");
        if (contexto.origens() != null) {
            Set<String> campos = Set.of("irrigacaoMmAno", "profundidadeRaizM", "nitrogenioAbsorvidoCulturaKgNHa",
                    "nitrogenioPastejoCppKgN", "nitrogenioPastejoSoKgN", "fracaoMateriaSecaManual", "fracaoMateriaSecaNecessaria",
                    "fracaoResiduosRemovida", "areaQueimadaHa", "fracaoAreaRenovadaAnualmente", "perdaCarbonoSoloTC",
                    "relacaoCnMateriaOrganicaSolo", "areaSoloOrganicoHa", "tipoSoloOrganico", "tipoResiduoQueimado", "baseProducao");
            exigir(campos.containsAll(contexto.origens().keySet()), "Confira as fontes dos dados ambientais. Use os campos disponíveis no formulário.");
            contexto.origens().forEach((campo, fonte) -> {
                if (Set.of("nitrogenioPastejoCppKgN", "nitrogenioPastejoSoKgN", "areaSoloOrganicoHa", "tipoSoloOrganico").contains(campo)) return;
                exigir(fonte != null, "Confira as fontes dos dados ambientais. Use os campos disponíveis no formulário.");
                texto(campo, 120); texto(fonte, 400);
            });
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
        exigir(bloco.modo() != null, "Escolha se a queima será informada para o Ciclo inteiro ou por Talhão.");
        exigir(bloco.recortes() != null && bloco.recortes().size() <= 1000, "Confira os registros de queima por Talhão. A lista deve conter até 1.000 registros válidos.");
        Set<UUID> ids = new HashSet<>();
        if (bloco.consolidada() != null) {
            exigir(bloco.consolidada().id() != null && ids.add(bloco.consolidada().id()), "O registro de queima do Ciclo está repetido ou sem identificação. Confira o registro no formulário atual.");
            validarOcorrencia(bloco.consolidada());
        }
        Set<UUID> talhoes = new HashSet<>();
        for (var recorte : bloco.recortes()) {
            exigir(recorte != null && recorte.talhaoId() != null && recorte.id() != null,
                    "Vincule cada registro de queima ao seu Talhão e confira se algum registro precisa ser adicionado novamente.");
            exigir(talhoes.add(recorte.talhaoId()), "Cada Talhão pode declarar apenas uma ocorrência de queima.");
            exigir(ids.add(recorte.id()), "Há um registro de queima repetido. Confira as ocorrências antes de salvar.");
            validarOcorrencia(recorte.ocorrencia());
        }
        if (bloco.modo() == ModoFonte.CONSOLIDADA)
            exigir(bloco.recortes().isEmpty(), "Escolha uma única forma de informar a queima: para o Ciclo inteiro ou por Talhão. Não mantenha as duas ao mesmo tempo.");
        else exigir(bloco.consolidada() == null, "A queima já está informada por Talhão. Retire o registro do Ciclo inteiro para evitar duplicidade.");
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

    static void texto(String valor, int limite) { exigir(valor != null && valor.length() <= limite, "Há um campo de texto vazio ou longo demais. Confira os campos e reduza o texto que ultrapassar o limite do formulário."); }
    private static void textoOpcional(String valor, int limite) { if (valor != null) texto(valor, limite); }
    private static void medida(Medida medida, Set<String> unidades) {
        exigir(medida != null && medida.unidade() != null && unidades.contains(medida.unidade()) && medida.escala() >= 0 && medida.escala() <= 6, "Confira a unidade selecionada e a quantidade de casas decimais permitida para este valor.");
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
            pendencias.add(new Pendencia("producao", "Neste Inventário sem Talhões, informe a produção total do Ciclo."));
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
            if (etapa.declaracao() == Declaracao.AUSENTE) pendencias.add(new Pendencia(campo, "Declare o que ocorreu nesta etapa."));
            if (!permitidos.containsAll(etapa.fonte().talhaoIds()) || !talhaoIds.containsAll(etapa.fonte().talhaoIds())
                    || new HashSet<>(etapa.fonte().talhaoIds()).size() != etapa.fonte().talhaoIds().size()
                    || (etapa.fonte().modo() == ModoFonte.DISTRIBUIDA && (etapa.fonte().talhaoIds().isEmpty()
                    || !"COM_TALHOES".equals(revisao.modoTerritorial()) || !new HashSet<>(etapa.fonte().talhaoIds()).equals(new HashSet<>(talhaoIds))))
                    || (etapa.fonte().modo() == ModoFonte.CONSOLIDADA && !etapa.fonte().talhaoIds().isEmpty())) {
                pendencias.add(new Pendencia(campo, "A forma de distribuir as entradas não corresponde ao Ciclo de destino. Confira os Talhões selecionados e escolha a forma de preenchimento adequada."));
            }
            if (etapa.fonte().modo() == ModoFonte.CONSOLIDADA) {
                if (etapa.recortes() != null && !etapa.recortes().isEmpty()) pendencias.add(new Pendencia(campo, "Esta etapa usa os valores do Ciclo inteiro. Retire os valores por Talhão ou escolha o preenchimento por Talhão."));
                verificarEntradas(pendencias, campo, etapa.declaracao(), etapa.entradas());
            } else {
                if (!etapa.entradas().isEmpty()) pendencias.add(new Pendencia(campo, "Esta etapa usa valores por Talhão. Retire as entradas do Ciclo inteiro para não contar o mesmo uso duas vezes."));
                var recortes = etapa.recortes() == null ? List.<RecorteEtapa>of() : etapa.recortes();
                var ids = recortes.stream().map(RecorteEtapa::talhaoId).toList();
                if (ids.isEmpty() || ids.size() != new HashSet<>(ids).size() || !new HashSet<>(ids).equals(new HashSet<>(talhaoIds)))
                    pendencias.add(new Pendencia(campo, "Informe entradas ou Não ocorreu em cada Talhão participante da etapa."));
                for (var recorte : recortes) {
                    if (etapa.declaracao() == Declaracao.NAO_OCORREU && recorte.declaracao() != Declaracao.NAO_OCORREU)
                        pendencias.add(new Pendencia(campo, "A situação da etapa não corresponde ao que foi informado nos Talhões. Confira se houve uso ou se Não ocorreu em cada um."));
                    verificarEntradas(pendencias, campo + "/talhao:" + recorte.talhaoId(), recorte.declaracao(), recorte.entradas());
                }
            }
        }
        return List.copyOf(pendencias);
    }

    List<Pendencia> pendenciasOperacoes() {
        var pendencias = new ArrayList<Pendencia>();
        verificarOperacoes(pendencias);
        return List.copyOf(pendencias);
    }

    private void verificarOperacoes(List<Pendencia> pendencias) {
        if (operacoes == null) return;
        String campo = "operacoes";
        if (operacoes.modo() == null) {
            pendencias.add(new Pendencia(campo + ".modo", "Selecione o modo de Operações Agrícolas."));
            return;
        }
        if (operacoes.modoAlocacao() == null)
            pendencias.add(new Pendencia(campo + ".modoAlocacao", "Selecione o modo de alocação das operações."));
        List<Operacao> linhas = operacoes.operacoes() == null ? List.of() : operacoes.operacoes();
        if (operacoes.modo() == ModoOperacoes.RESUMIDO) {
            if (operacoes.modoAlocacao() != ModoAlocacaoOperacoes.SIMPLES)
                pendencias.add(new Pendencia(campo + ".modoAlocacao", "O modo resumido exige alocação simples."));
            if (operacoes.resumo() == null)
                pendencias.add(new Pendencia(campo + ".resumo.consumo", "Informe o resumo de combustível."));
            else validarResumoOperacoes(pendencias, operacoes.resumo());
            if (!linhas.isEmpty()) pendencias.add(new Pendencia(campo, "O modo resumido não admite operações detalhadas."));
            if (operacoes.alocacao() != null) pendencias.add(new Pendencia(campo, "O modo resumido não admite sistema de alocação."));
        } else {
            if (operacoes.resumo() != null) pendencias.add(new Pendencia(campo, "O modo detalhado não admite resumo de combustível."));
            if (linhas.isEmpty()) pendencias.add(new Pendencia(campo, "Informe pelo menos uma operação agrícola."));
            verificarSistemaAlocacao(pendencias, operacoes.modoAlocacao(), operacoes.alocacao(), linhas);
            for (int i = 0; i < linhas.size(); i++) verificarOperacao(pendencias, campo + ".operacoes[" + i + "]", linhas.get(i), operacoes.modoAlocacao(), operacoes.alocacao());
        }
        if (possuiEntradaGenericaDeOperacao())
            pendencias.add(new Pendencia(campo, "Há combustíveis ou operações nas entradas da etapa. Retire esses registros antes de usar Operações e combustíveis, para não contar o mesmo consumo duas vezes."));
    }

    private void validarResumoOperacoes(List<Pendencia> pendencias, ResumoOperacoes resumo) {
        String campo = "operacoes.resumo";
        if (resumo.id() == null) pendencias.add(new Pendencia(campo, "Não foi possível identificar este resumo de combustível. Confira o registro no formulário atual."));
        verificarMedidaOperacao(pendencias, campo + ".consumo", resumo.consumo(), Set.of("L/ha"), true);
        verificarFracaoOperacao(pendencias, campo + ".fracaoBiodiesel", resumo.fracaoBiodiesel());
    }

    private void verificarOperacao(List<Pendencia> pendencias, String campo, Operacao operacao,
                                   ModoAlocacaoOperacoes modo, SistemaAlocacaoOperacoes sistema) {
        if (operacao == null) {
            pendencias.add(new Pendencia(campo, "Informe a operação agrícola."));
            return;
        }
        if (operacao.id() == null) pendencias.add(new Pendencia(campo, "Não foi possível identificar esta operação. Adicione-a novamente no formulário e confira seus dados."));
        if (operacao.nomeOperacao() == null || operacao.nomeOperacao().isBlank()) pendencias.add(new Pendencia(campo + ".nomeOperacao", "Informe o nome da operação."));
        if (operacao.tier() == null) pendencias.add(new Pendencia(campo + ".tier", "Escolha o método de cálculo da operação: Tier 2 ou Tier 3."));
        verificarMedidaOperacao(pendencias, campo + ".consumo", operacao.consumo(), Set.of("L/ha", "kg/ha", "L/h"), true);
        if (operacao.consumo() != null && "L/h".equals(operacao.consumo().unidade()))
            verificarMedidaOperacao(pendencias, campo + ".rendimento", operacao.rendimento(), Set.of("ha/h", "t/h"), true);
        else if (operacao.rendimento() != null)
            pendencias.add(new Pendencia(campo + ".consumo.unidade", "Rendimento só pode ser informado para consumo em L/h."));
        verificarFracaoOperacao(pendencias, campo + ".fracaoBiodiesel", operacao.fracaoBiodiesel());
        if (modo == ModoAlocacaoOperacoes.SIMPLES) {
            if (valorPreenchido(operacao.fatorAlocacao())) {
                BigDecimal fator = decimal(operacao.fatorAlocacao());
                if (fator == null)
                    pendencias.add(new Pendencia(campo + ".fatorAlocacao", "Informe um fator decimal válido."));
                else if (fator.compareTo(BigDecimal.ONE) != 0)
                    pendencias.add(new Pendencia("operacoes.modoAlocacao", "A alocação simples exige fator igual a um."));
            }
            if (valorPreenchido(operacao.alvoAlocacao()) || valorPreenchido(operacao.anosOperacao()))
                pendencias.add(new Pendencia("operacoes.modoAlocacao", "A alocação simples não admite alvo ou ajuste temporal."));
        } else if (modo == ModoAlocacaoOperacoes.MANUAL) {
            if (!valorPreenchido(operacao.fatorAlocacao())) pendencias.add(new Pendencia(campo + ".fatorAlocacao", "Informe o fator de alocação manual."));
            else verificarNaoNegativo(pendencias, campo + ".fatorAlocacao", operacao.fatorAlocacao());
            if (valorPreenchido(operacao.alvoAlocacao()) || valorPreenchido(operacao.anosOperacao()))
                pendencias.add(new Pendencia("operacoes.modoAlocacao", "A alocação manual não admite alvo ou ajuste temporal."));
        } else if (modo == ModoAlocacaoOperacoes.AVANCADA) {
            if (valorPreenchido(operacao.fatorAlocacao())) pendencias.add(new Pendencia("operacoes.modoAlocacao", "A alocação avançada calcula o fator pelo sistema de culturas."));
            if (!valorPreenchido(operacao.alvoAlocacao())) pendencias.add(new Pendencia(campo + ".alvoAlocacao", "Informe a cultura alvo da operação."));
            else if (sistema != null && sistema.culturas() != null && sistema.culturas().stream().noneMatch(l -> l != null && l.nomeCultura() != null && l.nomeCultura().trim().equalsIgnoreCase(operacao.alvoAlocacao().trim())))
                pendencias.add(new Pendencia(campo + ".alvoAlocacao", "A cultura alvo precisa existir no sistema de alocação."));
            if (!valorPreenchido(operacao.anosOperacao())) pendencias.add(new Pendencia(campo + ".anosOperacao", "Informe os anos da operação no sistema."));
            else verificarPositivo(pendencias, campo + ".anosOperacao", operacao.anosOperacao());
        }
    }

    private void verificarSistemaAlocacao(List<Pendencia> pendencias, ModoAlocacaoOperacoes modo,
                                          SistemaAlocacaoOperacoes sistema, List<Operacao> operacoes) {
        if (modo == ModoAlocacaoOperacoes.AVANCADA && sistema == null) {
            pendencias.add(new Pendencia("operacoes.alocacao", "Informe o sistema de culturas para a alocação avançada."));
            return;
        }
        if (modo != ModoAlocacaoOperacoes.AVANCADA) {
            if (sistema != null) pendencias.add(new Pendencia("operacoes.alocacao", "O sistema de culturas só é usado na alocação avançada."));
            return;
        }
        if (sistema.culturas() == null || sistema.culturas().isEmpty()) {
            pendencias.add(new Pendencia("operacoes.alocacao", "Informe as culturas do sistema de alocação."));
            return;
        }
        boolean temAnos = valorPreenchido(sistema.anosSistema());
        boolean temDatas = valorPreenchido(sistema.dataPlantioPrimeiraCultura()) && valorPreenchido(sistema.dataColheitaUltimaCultura());
        if (!temAnos && !temDatas) pendencias.add(new Pendencia("operacoes.alocacao", "Informe anos do sistema ou as datas inicial e final."));
        if (temAnos) verificarNaoNegativo(pendencias, "operacoes.alocacao.anosSistema", sistema.anosSistema());
        if (valorPreenchido(sistema.dataPlantioPrimeiraCultura()) != valorPreenchido(sistema.dataColheitaUltimaCultura()))
            pendencias.add(new Pendencia("operacoes.alocacao", "Informe as duas datas do sistema de alocação."));
        if (temDatas) {
            try {
                if (LocalDate.parse(sistema.dataColheitaUltimaCultura()).isBefore(LocalDate.parse(sistema.dataPlantioPrimeiraCultura())))
                    pendencias.add(new Pendencia("operacoes.alocacao", "A colheita final não pode anteceder o plantio inicial."));
            } catch (DateTimeParseException erro) { pendencias.add(new Pendencia("operacoes.alocacao", "Informe datas válidas no sistema de alocação.")); }
        }
        for (int i = 0; i < sistema.culturas().size(); i++) {
            LinhaAlocacaoOperacao linha = sistema.culturas().get(i);
            String campo = "operacoes.alocacao.culturas[" + i + "]";
            if (linha == null || linha.id() == null) { pendencias.add(new Pendencia(campo, "Não foi possível identificar esta cultura na alocação. Adicione novamente a linha e confira seus dados.")); continue; }
            if (linha.nomeCultura() == null || linha.nomeCultura().isBlank()) pendencias.add(new Pendencia(campo + ".nomeCultura", "Informe a cultura."));
            verificarDecimalFaixa(pendencias, campo + ".fracaoArea", linha.fracaoArea(), BigDecimal.ZERO, BigDecimal.ONE, true);
            var dias = FatoresOperacoes.dias(linha);
            if (dias.manual()) {
                if (!valorPreenchido(dias.valor())) pendencias.add(new Pendencia(campo + "." + dias.campo(), "Informe os dias do ajuste ativo ou use Voltar ao valor default."));
                else verificarNaoNegativo(pendencias, campo + "." + dias.campo(), dias.valor());
            }
            if (linha.tratamento() == null) pendencias.add(new Pendencia(campo + ".tratamento", "Escolha como esta cultura participa da distribuição da carga entre as culturas."));
        }
    }

    private void verificarMedidaOperacao(List<Pendencia> pendencias, String campo, Medida medida, Set<String> unidades, boolean positivo) {
        if (medida == null || medida.valor() == null || medida.valor().isBlank()) { pendencias.add(new Pendencia(campo, "Informe o valor e a unidade.")); return; }
        if (!unidades.contains(medida.unidade())) { pendencias.add(new Pendencia(campo, "Escolha uma das unidades disponíveis no formulário da operação.")); return; }
        // A escala pertence à Medida e limita a conclusão; o rascunho continua
        // persistível para que a UI possa corrigir o valor sem arredondamento.
        verificarValor(pendencias, campo, medida, positivo);
    }

    private void verificarFracaoOperacao(List<Pendencia> pendencias, String campo, String valor) {
        verificarDecimalFaixa(pendencias, campo, valor, BigDecimal.ZERO, BigDecimal.ONE, true);
    }

    private void verificarDecimalFaixa(List<Pendencia> pendencias, String campo, String valor, BigDecimal minimo, BigDecimal maximo, boolean obrigatorio) {
        if (!valorPreenchido(valor)) { if (obrigatorio) pendencias.add(new Pendencia(campo, "Informe um valor decimal.")); return; }
        BigDecimal numero = decimal(valor);
        if (numero == null || numero.compareTo(minimo) < 0 || numero.compareTo(maximo) > 0)
            pendencias.add(new Pendencia(campo, "O valor deve estar entre " + minimo.toPlainString() + " e " + maximo.toPlainString() + "."));
    }

    private void verificarPositivo(List<Pendencia> pendencias, String campo, String valor) {
        BigDecimal numero = decimal(valor);
        if (numero == null || numero.signum() <= 0) pendencias.add(new Pendencia(campo, "O valor deve ser maior que zero."));
    }

    private void verificarNaoNegativo(List<Pendencia> pendencias, String campo, String valor) {
        BigDecimal numero = decimal(valor);
        if (numero == null || numero.signum() < 0) pendencias.add(new Pendencia(campo, "O valor deve ser maior ou igual a zero."));
    }

    private BigDecimal decimal(String valor) {
        if (!valorPreenchido(valor)) return null;
        try { return new BigDecimal(valor); } catch (NumberFormatException erro) { return null; }
    }

    private boolean valorPreenchido(String valor) { return valor != null && !valor.isBlank(); }

    private boolean possuiEntradaGenericaDeOperacao() {
        for (Etapa etapa : etapas) {
            if (etapa == null) continue;
            List<Entrada> entradas = new ArrayList<>(etapa.entradas() == null ? List.of() : etapa.entradas());
            if (etapa.recortes() != null) for (RecorteEtapa recorte : etapa.recortes()) if (recorte != null && recorte.entradas() != null) entradas.addAll(recorte.entradas());
            if (entradas.stream().anyMatch(e -> e != null && e.declaracao() == Declaracao.INFORMADO
                    && e.tipoRetirado())) return true;
        }
        return false;
    }

    private void verificarQueima(List<Pendencia> pendencias, InventariosService.Revisao revisao) {
        String campo = "queima";
        if (queima == null) return;
        if ("SEM_TALHOES".equals(revisao.modoTerritorial()) && queima.modo() != ModoFonte.CONSOLIDADA)
            pendencias.add(new Pendencia(campo, "Neste Inventário sem Talhões, informe a queima para o Ciclo inteiro."));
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
            if (!queima.recortesSeguros().isEmpty()) pendencias.add(new Pendencia(campo, "A queima está informada para o Ciclo inteiro. Retire os registros por Talhão ou mude a forma de preenchimento."));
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
                pendencias.add(new Pendencia(campo, "Você marcou Não ocorreu, mas preencheu dados de queima. Apague esses dados ou altere a situação para Informado."));
            return;
        }
        if (!temArea) pendencias.add(new Pendencia(campo, "Informe a área efetivamente queimada."));
        else {
            int antes = pendencias.size(); verificarValor(pendencias, campo, ocorrencia.areaQueimadaHa(), true);
            BigDecimal areaInformada = valorSeguro(ocorrencia.areaQueimadaHa());
            if (antes == pendencias.size() && areaInformada != null && limiteArea != null && areaInformada.compareTo(limiteArea) > 0)
                pendencias.add(new Pendencia(campo, "A área queimada não pode superar a área do Ciclo ou do Talhão em que a queima foi registrada. Confira as áreas."));
        }
        if (!temMassa) pendencias.add(new Pendencia(campo, "Informe a massa seca disponível em kg/ha."));
        else verificarValor(pendencias, campo, ocorrencia.massaCombustivelKgHa(), true);
        if (!temTipo) pendencias.add(new Pendencia(campo, "Informe o tipo de resíduo queimado."));
        if (!temCategoria) pendencias.add(new Pendencia(campo, "Informe a categoria dos fatores de emissão."));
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
            if (declaracao == Declaracao.AUSENTE) pendencias.add(new Pendencia(campo, "Informe o que ocorreu nesta área ou declare que não houve atividade."));
            if (declaracao == Declaracao.INFORMADO && entradas.isEmpty()) pendencias.add(new Pendencia(campo, "Adicione os registros da atividade informada nesta etapa ou Talhão."));
            if (declaracao == Declaracao.NAO_OCORREU && !entradas.isEmpty())
                pendencias.add(new Pendencia(campo, "A situação informada não corresponde às entradas preenchidas. Confira se houve uso ou se Não ocorreu antes de continuar."));
            for (Entrada item : entradas) {
                String entrada = "entrada:" + item.id();
                if (item.declaracao() == Declaracao.AUSENTE) pendencias.add(new Pendencia(entrada, "Declare o que ocorreu nesta entrada."));
                if (item.declaracao() == Declaracao.INFORMADO) {
                    if (item.tipo() == TipoEntrada.DEFENSIVO) {
                        if (item.pestLci() == null || item.pestLci().isEmpty())
                            pendencias.add(new Pendencia(entrada, "Adicione os resultados PestLCI por substância desta aplicação."));
                        else item.pestLci().forEach(p -> p.pendencias(pendencias, entrada));
                        if (!item.quantidade().valor().isBlank()) verificarValor(pendencias, entrada, item.quantidade(), false);
                    } else {
                        if (item.produto().isBlank()) pendencias.add(new Pendencia(entrada, item.tipo() == TipoEntrada.AGUA ? "Selecione a água no catálogo." : "Informe o nome do produto."));
                        verificarValor(pendencias, entrada, item.quantidade(), false);
                    }
                    verificarSubitens(pendencias, entrada, item);
                } else if (!item.quantidade().valor().isBlank()) pendencias.add(new Pendencia(entrada, "Confira o valor preenchido junto à declaração da entrada."));
                if (item.declaracao() != Declaracao.INFORMADO && item.pestLci() != null && !item.pestLci().isEmpty())
                    pendencias.add(new Pendencia(entrada, "Há resultados PestLCI em uma aplicação que não está marcada como Informado. Confira a situação e os resultados preenchidos."));
            }
    }

    private static void verificarSubitens(List<Pendencia> pendencias, String campo, Entrada item) {
        var referencia = CatalogoInsumosIcv.buscar(item.referenciaIcv());
        if (referencia != null && !item.quantidade().valor().isBlank() && !referencia.unidades().contains(item.quantidade().unidade()))
            pendencias.add(new Pendencia(campo + "/quantidade.unidade", "Escolha uma unidade compatível com a referência ICVCalc selecionada."));
        if (Set.of("un", "un/ha").contains(item.quantidade().unidade())
                && (item.tipo() != TipoEntrada.SEMENTE || item.materialPlantio() != MaterialPlantio.MUDA))
            pendencias.add(new Pendencia(campo, "A unidade por peça deve ser usada com o material de plantio Muda."));
        if (item.tipo() == TipoEntrada.VINHACA && item.vinhaca() != null) {
            verificarTeor(pendencias, campo, "P₂O₅ da vinhaça", item.vinhaca().p2o5KgM3(), false, null);
            verificarTeor(pendencias, campo, "K₂O da vinhaça", item.vinhaca().k2oKgM3(), false, null);
        }
        if (item.tipo() != TipoEntrada.TORTA_FILTRO && item.tipo() != TipoEntrada.CINZAS_CANA) return;
        if (!Set.of("kg/ha", "t/ha").contains(item.quantidade().unidade()))
            pendencias.add(new Pendencia(campo, "Informe a dose de cinzas ou torta de filtro em kg/ha ou t/ha."));
        var composicao = item.composicaoResiduo();
        var maximo = BigDecimal.valueOf(100);
        if (item.tipo() == TipoEntrada.TORTA_FILTRO)
            verificarTeor(pendencias, campo, "N total da torta de filtro", composicao == null ? null : composicao.percentualN(), true, maximo);
        if (composicao != null) {
            verificarTeor(pendencias, campo, "P₂O₅ do resíduo da cana", composicao.percentualP2o5(), false, maximo);
            verificarTeor(pendencias, campo, "K₂O do resíduo da cana", composicao.percentualK2o(), false, maximo);
        }
    }

    private static void verificarTeor(List<Pendencia> pendencias, String campo, String nome, String teor, boolean obrigatorio, BigDecimal maximo) {
        if (teor == null || teor.isBlank()) {
            if (obrigatorio) pendencias.add(new Pendencia(campo, "Informe o teor de " + nome + "."));
            return;
        }
        var valor = valorSeguro(new Medida(teor, "", 6));
        if (valor == null || valor.signum() < 0 || valor.scale() > 6 || valor.precision() - valor.scale() > 18
                || (maximo != null && valor.compareTo(maximo) > 0))
            pendencias.add(new Pendencia(campo, "Confira o teor de " + nome + "."));
    }

    private void verificarAreas(List<Pendencia> pendencias, InventariosService.Revisao revisao) {
        if ("SEM_TALHOES".equals(revisao.modoTerritorial())) {
            if (areasTalhoes != null && !areasTalhoes.isEmpty()) pendencias.add(new Pendencia("areasTalhoes", "Este Inventário não usa Talhões. Informe a área e os dados para o Ciclo inteiro."));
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
            if (capacidade == null || valor.compareTo(capacidade) > 0) pendencias.add(new Pendencia("areasTalhoes", "A área usada pelo Ciclo não pode superar a área do Talhão registrada nesta Revisão. Confira a área informada."));
            soma = soma.add(valor);
        }
        if (pendencias.stream().noneMatch(p -> p.campo().equals("area")) && soma.compareTo(new BigDecimal(area.valor())) != 0)
            pendencias.add(new Pendencia("areasTalhoes", "A soma das parcelas deve coincidir exatamente com a área do Ciclo."));
    }

    public Medida producaoTotal() { return resolverProducao().total(); }

    public ProducaoTerritorial producaoTerritorialEfetiva() {
        if (safra == null) return producaoTerritorial;
        Medida total = producaoTotal();
        var declaracao = total.valor().isBlank() ? Declaracao.AUSENTE : Declaracao.INFORMADO;
        return new ProducaoTerritorial(ModoFonte.DISTRIBUIDA, List.of(new ParcelaProducao(talhaoIds.getFirst(), declaracao, total)));
    }

    private record ProducaoResolvida(Medida total, List<Pendencia> pendencias) { }

    private ProducaoResolvida resolverProducao() {
        List<Pendencia> pendencias = new ArrayList<>();
        if (safra != null) {
            var produtividade = safra.produtividade();
            verificarValor(pendencias, "producao", produtividade, true);
            if (!pendencias.isEmpty()) {
                pendencias.set(0, new Pendencia("producao", "Informe a produtividade do Talhão em t/ha ou kg/ha, maior que zero e com até duas casas decimais."));
                return new ProducaoResolvida(new Medida("", "t", 11), pendencias);
            }
            var problemasArea = new ArrayList<Pendencia>();
            verificarValor(problemasArea, "area", area, true);
            if (!problemasArea.isEmpty()) return new ProducaoResolvida(new Medida("", "t", 11), pendencias);
            BigDecimal total = massaSafraTon(area.valor(), produtividade.valor(), produtividade.unidade());
            return new ProducaoResolvida(new Medida(total.stripTrailingZeros().toPlainString(), "t", 11), pendencias);
        }
        if (producaoTerritorial == null || producaoTerritorial.modo() == ModoFonte.CONSOLIDADA) {
            if (producaoTerritorial != null && !producaoTerritorial.parcelas().isEmpty())
                pendencias.add(new Pendencia("producao", "A produção está informada para o Ciclo inteiro. Retire as quantidades por Talhão ou mude a forma de preenchimento."));
            verificarValor(pendencias, "producao", producao, true);
            return new ProducaoResolvida(producao, pendencias);
        }
        if (!producao.valor().isBlank()) pendencias.add(new Pendencia("producao", "A produção total é calculada a partir dos Talhões. Retire o total digitado para manter uma única fonte dos dados."));
        var parcelas = producaoTerritorial.parcelas();
        var ids = parcelas.stream().map(ParcelaProducao::talhaoId).toList();
        if (ids.isEmpty() || ids.size() != new HashSet<>(ids).size() || !new HashSet<>(ids).equals(new HashSet<>(talhaoIds)))
            pendencias.add(new Pendencia("producao", "Informe a produção ou Não ocorreu em cada Talhão participante."));
        BigDecimal total = BigDecimal.ZERO;
        for (var parcela : parcelas) {
            if (parcela.declaracao() == Declaracao.AUSENTE) pendencias.add(new Pendencia("producao", "Declare a produção de cada Talhão."));
            else if (parcela.declaracao() == Declaracao.NAO_OCORREU) {
                if (!parcela.quantidade().valor().isBlank()) pendencias.add(new Pendencia("producao", "Você marcou Não ocorreu, mas informou uma quantidade de produção. Apague a quantidade ou altere a situação para Informado."));
            } else {
                int antes = pendencias.size();
                verificarValor(pendencias, "producao", parcela.quantidade(), true);
                if (antes == pendencias.size()) {
                    BigDecimal quantidade = new BigDecimal(parcela.quantidade().valor());
                    total = total.add("kg".equals(parcela.quantidade().unidade()) ? quantidade.movePointLeft(3) : quantidade);
                }
            }
        }
        if (total.signum() <= 0) pendencias.add(new Pendencia("producao", "A soma da produção dos Talhões deve ser maior que zero. Confira as quantidades e as situações informadas."));
        return new ProducaoResolvida(new Medida(pendencias.isEmpty() ? total.stripTrailingZeros().toPlainString() : "", "t", 9), pendencias);
    }

    static BigDecimal massaSafraTon(String hectares, String produtividade, String unidade) {
        BigDecimal total = new BigDecimal(hectares).multiply(new BigDecimal(produtividade));
        return switch (unidade) {
            case "t/ha" -> total;
            case "kg/ha" -> total.movePointLeft(3);
            default -> throw new IllegalArgumentException("Unidade de produtividade inválida.");
        };
    }

    private static void verificarValor(List<Pendencia> pendencias, String campo, Medida medida, boolean positivo) {
        try {
            if (!medida.valor().matches("-?\\d+(\\.\\d+)?")) throw new NumberFormatException();
            BigDecimal valor = new BigDecimal(medida.valor());
            if (valor.scale() > medida.escala() || valor.precision() - valor.scale() > 18 || (positivo ? valor.signum() <= 0 : valor.signum() < 0))
                throw new NumberFormatException();
        } catch (NumberFormatException e) {
            pendencias.add(new Pendencia(campo, "Confira o número: use até 18 dígitos antes da vírgula e " + medida.escala() + " casas, " + (positivo ? "maior que zero." : "sem valor negativo.")));
        }
    }
}
