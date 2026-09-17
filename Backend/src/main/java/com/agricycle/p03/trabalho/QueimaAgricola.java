package com.agricycle.p03.trabalho;

import com.agricycle.p03.emissoes.biomassaqueimada.CategoriaFatorEmissaoBiomassa;
import com.agricycle.p03.emissoes.biomassaqueimada.TipoResiduoBiomassa;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Bloco canônico da ocorrência de queima do Documento agrícola (schema 6).
 *
 * <p>Uma ocorrência tem identidade própria e é compartilhada por todos os
 * motores que consomem a queima. Quando o Inventário é territorial, cada
 * recorte mantém sua própria ocorrência; não existe uma entrada consolidada
 * concorrente nesse modo.</p>
 */
@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
public record QueimaAgricola(
        DocumentoAgricola.ModoFonte modo,
        Ocorrencia consolidada,
        List<Recorte> recortes
) {
    public record Ocorrencia(
            UUID id,
            DocumentoAgricola.Declaracao declaracao,
            DocumentoAgricola.Medida areaQueimadaHa,
            DocumentoAgricola.Medida massaCombustivelKgHa,
            TipoResiduoBiomassa tipoResiduo,
            CategoriaFatorEmissaoBiomassa categoriaFatorEmissao,
            String fonte
    ) { }

    /** JSON achatado para manter a identidade do recorte junto da ocorrência. */
    public record Recorte(
            UUID talhaoId,
            UUID id,
            DocumentoAgricola.Declaracao declaracao,
            DocumentoAgricola.Medida areaQueimadaHa,
            DocumentoAgricola.Medida massaCombustivelKgHa,
            TipoResiduoBiomassa tipoResiduo,
            CategoriaFatorEmissaoBiomassa categoriaFatorEmissao,
            String fonte
    ) {
        public Ocorrencia ocorrencia() {
            return new Ocorrencia(id, declaracao, areaQueimadaHa, massaCombustivelKgHa,
                    tipoResiduo, categoriaFatorEmissao, fonte);
        }
    }

    public List<Recorte> recortesSeguros() {
        return recortes == null ? List.of() : recortes;
    }

    public Optional<Ocorrencia> paraTalhao(UUID talhaoId) {
        if (modo == DocumentoAgricola.ModoFonte.CONSOLIDADA) return Optional.ofNullable(consolidada);
        return recortesSeguros().stream().filter(r -> Objects.equals(r.talhaoId(), talhaoId))
                .map(Recorte::ocorrencia).findFirst();
    }

    public boolean declaradaNaoOcorrencia() {
        if (modo == DocumentoAgricola.ModoFonte.CONSOLIDADA)
            return consolidada != null && consolidada.declaracao() == DocumentoAgricola.Declaracao.NAO_OCORREU;
        return !recortesSeguros().isEmpty() && recortesSeguros().stream()
                .allMatch(r -> r.declaracao() == DocumentoAgricola.Declaracao.NAO_OCORREU);
    }
}
