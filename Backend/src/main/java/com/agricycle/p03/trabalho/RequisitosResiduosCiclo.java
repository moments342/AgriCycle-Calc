package com.agricycle.p03.trabalho;

import org.springframework.stereotype.Component;
import java.util.*;
import static com.agricycle.p03.trabalho.RequisitosCalculo.*;

/** Declarações independentes do catálogo de motores; não produz contribuições. */
@Component
class RequisitosResiduosCiclo {
    OrientacaoDeclaracao avaliar(DocumentoAgricola documento, InventariosService.Revisao revisao) {
        var itens = new ArrayList<Requisito>();
        var residuos = documento.residuosSolidos() == null ? List.<ResiduoSolido>of() : documento.residuosSolidos();
        for (var r : residuos) {
            var pendencias = r.camposPendentes(revisao.contexto());
            campo(itens, r, pendencias, "RESIDUO_NOME", "Nome livre do resíduo", "tipoResiduo", r.tipoResiduo(), "", "Nome livre, sem catálogo obrigatório. Declarações com nomes iguais continuam com identidades próprias.", false);
            campo(itens, r, pendencias, "RESIDUO_NATUREZA", "Natureza do resíduo", "natureza", r.natureza() == null ? "" : r.natureza() == ResiduoSolido.Natureza.APLICADO_AO_SOLO ? "Aplicado ao solo" : "Gerado para outro destino", "", "A natureza explícita determina a projeção; o texto do destino não muda essa escolha.", false);
            campo(itens, r, pendencias, "RESIDUO_QUANTIDADE", "Quantidade do resíduo", "quantidade.valor", r.quantidade().valor(), "kg/ha", "Quantidade maior que zero por hectare do Ciclo, respeitando a precisão declarada. Vazio e zero são situações distintas, ambas pendentes.", false);
            campo(itens, r, pendencias, "RESIDUO_DESTINO", "Tratamento ou destino do resíduo", "destino", r.destino(), "", "Identifique o tratamento ou destino desta declaração.", false);
            campo(itens, r, pendencias, "RESIDUO_OBSERVACAO", "Observação do resíduo (opcional)", "observacao", r.observacao(), "", "Informação complementar, preservada sem alterar a projeção.", true);
            campo(itens, r, pendencias, "RESIDUO_REFERENCIA", "Referência da declaração", "versaoReferencia", r.versaoReferencia(), "", "Referência versionada adotada no cadastro. A consulta não altera a Revisão nem substitui referências antigas.", false);
        }
        boolean direta = residuos.stream().anyMatch(r -> r.natureza() == ResiduoSolido.Natureza.APLICADO_AO_SOLO);
        if (direta) {
            var pendencias = documento.pendencias(revisao);
            compartilhado(itens, pendencias, "RESIDUO_AREA", "Área do Ciclo para os resíduos", "area", documento.area(), "ha", "CULTURA");
            compartilhado(itens, pendencias, "RESIDUO_PRODUCAO", "Produção colhida para os resíduos", "producao", documento.producaoTotal(), "kg ou t", "PRODUCAO");
        }
        return new OrientacaoDeclaracao("RESIDUOS_SOLIDOS", "Resíduos declarados", "DISPONIVEL", itens.stream().anyMatch(Requisito::pendente) ? "PENDENTES" : "SUFICIENTES",
                direta ? "DIRETA_DECLARADA" : "SEM_PROJECAO_AMBIENTAL", residuos.isEmpty() ? "Nenhum resíduo declarado. A ausência de declaração não produz quantidade zero."
                : "Aplicados ao solo entram diretamente como contribuição DECLARADA, sem fator ou snapshot de motor. Gerados para destino ficam fora dos totais. Cada declaração é um fluxo individual; o perfil legado admite cinco posições em toda a Revisão. Exceder esse limite bloqueia somente o perfil legado, preservando todas as declarações e suas contribuições canônicas.", List.copyOf(itens));
    }
    private void compartilhado(List<Requisito> itens, List<DocumentoAgricola.Pendencia> pendencias, String codigo, String nome, String campo, DocumentoAgricola.Medida medida, String unidade, String secao) {
        var pendencia = pendencias.stream().filter(p -> p.campo().equals(campo) || campo.equals("area") && p.campo().equals("areasTalhoes")).findFirst().orElse(null);
        boolean vazio = medida == null || medida.valor().isBlank();
        String motivo = "Valor compartilhado do perfil produtivo, usado para a massa absoluta e a normalização da declaração direta.";
        itens.add(new Requisito(codigo, codigo, nome, motivo, unidade, "Ciclo", "CICLO", "Quando houver resíduo aplicado ao solo",
                vazio ? "AUSENTE" : pendencia == null ? "DISPONIVEL" : "INVALIDO", pendencia == null ? motivo : pendencia.mensagem(),
                new Origem("MANUAL", vazio ? "" : medida.valor(), "Perfil produtivo do Ciclo"), List.of(), new Destino(secao, campo, null, null, null)));
    }
    private void campo(List<Requisito> itens, ResiduoSolido r, List<ResiduoSolido.CampoPendente> pendencias, String codigo, String nome, String campo, String valor, String unidade, String motivo, boolean opcional) {
        var pendencia = pendencias.stream().filter(p -> p.campo().equals(campo)).findFirst().orElse(null);
        boolean vazio = valor == null || valor.isBlank();
        itens.add(new Requisito(codigo + ":" + r.id(), codigo, nome, motivo, unidade, "Ciclo", "CICLO",
                opcional ? "Informação complementar" : "Para cada declaração de resíduo", pendencia != null ? vazio ? "AUSENTE" : "INVALIDO" : vazio && opcional ? "DISPENSADO" : "DISPONIVEL",
                pendencia == null ? motivo : pendencia.mensagem(), new Origem("DECLARADA", valor == null ? "" : valor, r.versaoReferencia()), List.of(), new Destino("RESIDUOS", campo, null, r.id(), null)));
    }
}
