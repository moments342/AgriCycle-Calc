package com.agricycle.p03.trabalho;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;
import static com.agricycle.p03.trabalho.RequisitosCalculo.*;

/** Leitura da ocorrência agrícola única, sem executar emissão ou composição. */
@Component
class RequisitosQueimaCiclo {
    private static final List<String> COMPARTILHADOS = List.of("BIOMASSA_QUEIMADA", "NITRATE_LEACHING", "N2O_AR");
    private static final List<String> BIOMASSA = List.of("BIOMASSA_QUEIMADA");
    private final AdaptadorBiomassaQueimadaCiclo adaptador;
    RequisitosQueimaCiclo(AdaptadorBiomassaQueimadaCiclo adaptador) { this.adaptador = adaptador; }

    record Avaliacao(String aplicabilidade, String motivo, List<Requisito> requisitos) {
        boolean suficiente() { return requisitos.stream().noneMatch(Requisito::pendente); }
        void exigir() {
            requisitos.stream().filter(Requisito::pendente).findFirst().ifPresent(r -> {
                throw new IllegalArgumentException(r.rotulo() + ": " + r.motivo());
            });
        }
    }

    Avaliacao avaliar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        var itens = new ArrayList<Requisito>();
        if (documento.queima() == null) {
            boolean legado = documento.contextoAmbiental() != null && (documento.contextoAmbiental().areaQueimadaHa() != null || documento.contextoAmbiental().tipoResiduoQueimado() != null);
            adicionar(itens, null, null, "DECLARACAO_QUEIMA", "Situação da queima", legado ? "migrarQueima" : "declaracao", "", "AUSENTE",
                    legado ? "Confira a atualização explícita do registro anterior; a consulta não migra nem duplica a ocorrência." : "Declare se houve queima; ausência de informação não significa que não ocorreu.",
                    "", "MANUAL", "Documento do Ciclo", COMPARTILHADOS);
            return new Avaliacao("INDETERMINADA", "Declare a ocorrência única de queima.", List.copyOf(itens));
        }
        var plano = adaptador.planejar(documento, revisao);
        if (plano.escopos().isEmpty()) adicionar(itens, null, null, "COBERTURA_QUEIMA", "Talhões participantes", "areasTalhoes", "", "AUSENTE",
                "Selecione os Talhões ocupados antes de distribuir a ocorrência; um conjunto vazio não comprova cobertura.", "", "MANUAL", "Perfil produtivo", COMPARTILHADOS, "CULTURA");
        for (var escopo : plano.escopos()) avaliarEscopo(itens, escopo);
        boolean informada = plano.escopos().stream().anyMatch(e -> e.ocorrencia() != null && e.ocorrencia().declaracao() == Declaracao.INFORMADO);
        var pendencias = documento.pendencias(revisao);
        if (informada) avaliarNormalizacao(itens, documento, pendencias);
        // Reusa a validade agrícola já autoritativa (cobertura, contradições e limites de entrada).
        for (var p : pendencias) if (p.campo().startsWith("queima")) {
            UUID talhao = p.campo().contains("/talhao:") ? UUID.fromString(p.campo().split("/talhao:")[1]) : null;
            if (itens.stream().noneMatch(r -> r.pendente() && Objects.equals(talhao, r.destino().talhaoId())))
                adicionar(itens, talhao, null, "VALIDADE_QUEIMA_" + Integer.toUnsignedString(p.mensagem().hashCode()), "Coerência da ocorrência de queima", "declaracao", "", "INVALIDO", p.mensagem(), "", "MANUAL", "Documento do Ciclo", COMPARTILHADOS);
        }
        boolean naoOcorreu = plano.declaradaNaoOcorrencia() && itens.stream().noneMatch(Requisito::pendente);
        return new Avaliacao(naoOcorreu ? "NAO_APLICAVEL" : informada ? "APLICAVEL" : "INDETERMINADA",
                naoOcorreu ? "Não ocorrência declarada em toda a área; nenhum valor zero nem snapshot de queima é inventado."
                        : "A ocorrência é compartilhada com o nitrogênio. NOx da queima tem base em NO; a composição converte para NO₂ uma única vez. N₂O é por ocorrência; a reconciliação anual exige um Ciclo de 1º de janeiro a 31 de dezembro do mesmo ano e território, sem rateio por dias nem composição parcial.", List.copyOf(itens));
    }

    private void avaliarEscopo(List<Requisito> itens, AdaptadorBiomassaQueimadaCiclo.Escopo escopo) {
        var o = escopo.ocorrencia(); UUID talhao = escopo.talhaoId(), id = o == null ? null : o.id();
        var declaracao = o == null ? Declaracao.AUSENTE : o.declaracao();
        boolean ausente = declaracao == null || declaracao == Declaracao.AUSENTE;
        adicionar(itens, talhao, id, "DECLARACAO_QUEIMA", "Situação da queima", "declaracao", "", ausente ? "AUSENTE" : "DISPONIVEL",
                ausente ? "Declare a ocorrência neste recorte; um Talhão omitido não representa não ocorrência." : "Uma única declaração é usada pelos consumidores, sem repetir área ou resíduo.",
                ausente ? "" : declaracao == Declaracao.INFORMADO ? "Informado" : "Não ocorreu", "MANUAL", o == null ? "" : o.fonte(), COMPARTILHADOS);
        if (ausente || declaracao == Declaracao.NAO_OCORREU) return;
        numero(itens, talhao, id, "AREA_QUEIMADA", "Área efetivamente queimada", "areaQueimadaHa", o.areaQueimadaHa(), "ha", escopo.areaHa(), COMPARTILHADOS,
                "Área realmente queimada, maior que zero e limitada à área ocupada neste recorte.");
        numero(itens, talhao, id, "MASSA_SECA_QUEIMA", "Massa seca disponível", "massaCombustivelKgHa", o.massaCombustivelKgHa(), "kg/ha", null, BIOMASSA,
                "Matéria seca por hectare antes da combustão; não é a massa total nem massa fresca.");
        adicionar(itens, talhao, id, "TIPO_RESIDUO_QUEIMA", "Tipo de resíduo queimado", "tipoResiduo", "", o.tipoResiduo() == null ? "AUSENTE" : "DISPONIVEL",
                "O tipo seleciona o fator de combustão previsto e é reaproveitado no nitrogênio dos resíduos.", o.tipoResiduo() == null ? "" : switch (o.tipoResiduo()) {
                    case WHEAT_RESIDUES -> "Resíduos de trigo"; case MAIZE_RESIDUES -> "Resíduos de milho"; case RICE_RESIDUES -> "Resíduos de arroz"; case SUGARCANE -> "Cana-de-açúcar"; case OTHER_CROPS -> "Outras culturas";
                }, "MANUAL", o.fonte(), COMPARTILHADOS);
        adicionar(itens, talhao, id, "CATEGORIA_QUEIMA", "Categoria dos fatores de emissão", "categoriaFatorEmissao", "", o.categoriaFatorEmissao() == null ? "AUSENTE" : "DISPONIVEL",
                "Escolha a categoria da referência; nenhum fator é presumido por ausência de seleção.", o.categoriaFatorEmissao() == null ? "" : switch (o.categoriaFatorEmissao()) {
                    case AGRICULTURAL_RESIDUES -> "Resíduos agrícolas"; case BIOFUEL_BURNING -> "Queima de biocombustível"; case EXTRA_TROPICAL_FOREST -> "Floresta extratropical"; case SAVANNA_AND_GRASSLAND -> "Savana e pastagem"; case TROPICAL_FOREST -> "Floresta tropical";
                }, "MANUAL", o.fonte(), BIOMASSA);
        adicionar(itens, talhao, id, "FONTE_QUEIMA", "Fonte dos dados da queima", "fonte", "", vazio(o.fonte()) ? "AUSENTE" : "DISPONIVEL",
                "Identifique o registro que sustenta a área, a massa seca e a classificação desta ocorrência.", o.fonte(), "MANUAL", o.fonte(), COMPARTILHADOS);
        if (o.tipoResiduo() != null) adicionar(itens, talhao, id, "FATOR_COMBUSTAO", "Fator de combustão da referência", "tipoResiduo", "fração", "DISPONIVEL",
                "Referência já prevista para o tipo de resíduo; não precisa ser digitada novamente.", o.tipoResiduo().fatorCombustao().toPlainString(), "REFERENCIA_MODELO", "IPCC 2006/2019", BIOMASSA);
        if (escopo.areaHa() == null || escopo.areaHa().signum() <= 0) adicionar(itens, talhao, null, "AREA_ESCOPO_QUEIMA", "Área ocupada pelo Ciclo", talhao == null ? "area" : "areaTalhao", "ha", "AUSENTE",
                "Confirme a área ocupada para limitar e normalizar a queima.", "", "MANUAL", "Perfil produtivo", BIOMASSA, "CULTURA");
    }

    private void avaliarNormalizacao(List<Requisito> itens, DocumentoAgricola documento, List<Pendencia> pendencias) {
        var producao = documento.producaoTotal();
        var problemasProducao = pendencias.stream().filter(p -> p.campo().equals("producao")).map(Pendencia::mensagem).distinct().toList();
        if (!problemasProducao.isEmpty()) adicionar(itens, null, null, "PRODUCAO_QUEIMA", "Produção colhida", "producao", "kg ou t", producao == null || vazio(producao.valor()) ? "AUSENTE" : "INVALIDO",
                String.join(" ", problemasProducao), producao == null ? "" : producao.valor(), documento.producaoTerritorial() != null && documento.producaoTerritorial().modo() == ModoFonte.DISTRIBUIDA ? "DERIVADA" : "MANUAL", "Perfil produtivo", BIOMASSA, "PRODUCAO");
        for (var p : pendencias) if (Set.of("area", "areasTalhoes", "talhaoIds").contains(p.campo())) {
            String campo = p.campo().equals("talhaoIds") ? "areasTalhoes" : p.campo();
            if (itens.stream().noneMatch(r -> r.pendente() && r.destino().campo().equals(campo)))
                adicionar(itens, null, null, "NORMALIZACAO_QUEIMA_" + p.campo(), campo.equals("area") ? "Área ocupada pelo Ciclo" : "Áreas dos Talhões participantes", campo, "ha", "INVALIDO",
                        p.mensagem(), "", "MANUAL", "Perfil produtivo", BIOMASSA, "CULTURA");
        }
    }

    private void numero(List<Requisito> itens, UUID talhao, UUID id, String codigo, String rotulo, String campo, Medida medida, String unidade, BigDecimal maximo, List<String> consumidores, String finalidade) {
        BigDecimal valor = decimal(medida);
        String situacao = medida == null || vazio(medida.valor()) ? "AUSENTE" : valor == null || valor.signum() <= 0 || !unidade.equals(medida.unidade())
                || valor.scale() > medida.escala() || (maximo != null && valor.compareTo(maximo) > 0) ? "INVALIDO" : "DISPONIVEL";
        adicionar(itens, talhao, id, codigo, rotulo, campo, unidade, situacao, finalidade, medida == null ? "" : medida.valor(), "MANUAL", "Registro da ocorrência", consumidores);
    }
    private static BigDecimal decimal(Medida medida) { try { return medida == null || vazio(medida.valor()) ? null : new BigDecimal(medida.valor()); } catch (NumberFormatException e) { return null; } }
    private static boolean vazio(String valor) { return valor == null || valor.isBlank(); }
    private void adicionar(List<Requisito> itens, UUID talhao, UUID id, String codigo, String rotulo, String campo, String unidade, String situacao, String motivo, String valor, String tipo, String fonte, List<String> consumidores) {
        adicionar(itens, talhao, id, codigo, rotulo, campo, unidade, situacao, motivo, valor, tipo, fonte, consumidores, "QUEIMA");
    }
    private void adicionar(List<Requisito> itens, UUID talhao, UUID id, String codigo, String rotulo, String campo, String unidade, String situacao, String motivo, String valor, String tipo, String fonte, List<String> consumidores, String secao) {
        itens.add(new Requisito(codigo + ":" + (id != null ? id : talhao != null ? talhao : "ciclo"), codigo, rotulo, motivo, unidade,
                talhao == null ? "Ciclo" : "Talhão", "EVENTO", codigo.equals("DECLARACAO_QUEIMA") ? "Declarar a ocorrência" : "Quando a queima estiver informada", situacao, motivo,
                new Origem(tipo, valor == null ? "" : valor, fonte == null ? "" : fonte), consumidores, new Destino(secao, campo, null, id, talhao)));
    }
}
