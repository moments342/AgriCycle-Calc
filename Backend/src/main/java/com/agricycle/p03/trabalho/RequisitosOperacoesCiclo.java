package com.agricycle.p03.trabalho;

import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;
import static com.agricycle.p03.trabalho.RequisitosCalculo.*;
import static com.agricycle.p03.trabalho.DocumentoAgricola.*;

/** Leitura pura: não depende do adaptador, da calculadora de alocação nem dos motores. */
@Component
class RequisitosOperacoesCiclo {
    record Avaliacao(String aplicabilidade, List<Requisito> requisitos) {
        boolean suficiente() { return requisitos.stream().noneMatch(Requisito::pendente); }
        String motivo() { return suficiente() ? "Dados suficientes; o consumo e a alocação serão calculados ao concluir. As guardas matemáticas continuam sendo verificadas na execução."
                : "Confira os dados do modo de operações escolhido. Campos ausentes não representam consumo zero nem não ocorrência."; }
    }

    Avaliacao avaliar(DocumentoAgricola documento) {
        var itens = new ArrayList<Requisito>();
        var b = documento.operacoes();
        if (b == null) {
            adicionar(itens, null, "OPERACOES", "Registro de operações", "modo", "", "", "Informe consumo resumido ou operações detalhadas; ausência não declara não ocorrência.", "AUSENTE", "MANUAL", "Documento do Ciclo");
            return new Avaliacao("INDETERMINADA", List.copyOf(itens));
        }
        medida(itens, null, "AREA", "Área do Ciclo", "area", documento.area(), Set.of("ha"), "Área usada para totais e produtividade.");
        boolean producaoDistribuida = documento.producaoTerritorial() != null && documento.producaoTerritorial().modo() == ModoFonte.DISTRIBUIDA;
        // A produção distribuída já valida a precisão por parcela; a soma não é um novo valor digitado.
        medida(itens, null, "PRODUCAO", "Produção do Ciclo", "producao", documento.producaoTotal(), Set.of("t", "kg"), "Produção total usada na normalização por produto; reaproveita a produção territorial quando declarada.", !producaoDistribuida);
        if (producaoDistribuida) {
            var r = itens.stream().filter(i -> "PRODUCAO".equals(i.codigo())).findFirst().orElseThrow();
            itens.set(itens.indexOf(r), new Requisito(r.id(), r.codigo(), r.rotulo(), r.finalidade(), r.unidade(), r.baseTerritorial(), r.baseTemporal(), r.condicao(), r.situacao(), r.motivo(), new Origem("DERIVADA", r.origem().valor(), "Produção declarada nos Talhões participantes"), r.consumidores(), r.destino()));
        }
        adicionar(itens, null, "MODO_OPERACOES", "Modo de operações", "modo", "", b.modo() == ModoOperacoes.RESUMIDO ? "Consumo resumido" : "Operações detalhadas", "Uma única origem de consumo por Ciclo.", "DISPONIVEL", "MANUAL", "Documento do Ciclo");
        adicionar(itens, null, "COMBUSTIVEL", "Combustíveis do método", "modo", "", "Diesel e biodiesel", "A mistura é repartida pela fração informada. O volume legado é diagnóstico e não cria uma terceira contribuição.", "DISPONIVEL", "REFERENCIA_MODELO", "Método vigente de operações e ADR 0027");
        if (b.modo() == ModoOperacoes.RESUMIDO) {
            var r = b.resumo();
            UUID id = r == null ? null : r.id();
            medida(itens, id, "CONSUMO", "Consumo resumido", "consumo.valor", r == null ? null : r.consumo(), Set.of("L/ha"), "Consumo da mistura destinado ao Ciclo; não será somado a operações detalhadas.");
            numero(itens, id, "FRACAO_BIODIESEL", "Fração de biodiesel", "fracaoBiodiesel", "0 a 1 em volume", r == null ? null : r.fracaoBiodiesel(), false, BigDecimal.ONE, "Divide os litros entre diesel e biodiesel. Zero explícito é permitido.");
            texto(itens, id, "FONTE_CONSUMO", "Fonte do consumo", "fonte", r == null ? null : r.fonte(), "Registro que sustenta o consumo e a composição informados.");
            adicionar(itens, null, "ALOCACAO_SIMPLES", "Alocação simples", "modo", "fator", "1", "Resumo já destinado ao Ciclo; fator um previsto pelo modo simples.", "DISPONIVEL", "PADRAO_MODELO", "Modo simples explicitamente escolhido");
        } else {
            adicionar(itens, null, "MODO_ALOCACAO", "Alocação das operações", "modoAlocacao", "", switch (b.modoAlocacao()) { case SIMPLES -> "Simples"; case MANUAL -> "Manual"; case AVANCADA -> "Avançada"; }, "Alocação aplicada uma única vez aos componentes do combustível.", "DISPONIVEL", "MANUAL", "Documento do Ciclo");
            if (b.modoAlocacao() == ModoAlocacaoOperacoes.AVANCADA) sistema(itens, b.alocacao());
            if (b.operacoes() == null || b.operacoes().isEmpty()) texto(itens, null, "OPERACOES", "Operações detalhadas", "operacoes", null, "Adicione pelo menos uma operação.");
            else for (var o : b.operacoes()) {
                texto(itens, o.id(), "NOME_OPERACAO", "Nome da operação", "nomeOperacao", o.nomeOperacao(), "Identifica a origem do consumo e das emissões.");
                texto(itens, o.id(), "TIER", "Modelagem da operação", "tier", o.tier() == null ? null : o.tier() == TierOperacao.TIER_2 ? "Tier 2" : "Tier 3", "Tier 2 integra Diesel (BX); Tier 3 permanece por operação. Nenhum destes caminhos exige potência ou horas separadas.");
                medida(itens, o.id(), "CONSUMO", "Consumo de combustível", "consumo.valor", o.consumo(), Set.of("L/ha", "kg/ha", "L/h"), "Consumo positivo; massa em kg/ha não recebe densidade novamente.");
                if (o.consumo() != null && "L/h".equals(o.consumo().unidade()))
                    medida(itens, o.id(), "RENDIMENTO", "Rendimento operacional", "rendimento.valor", o.rendimento(), Set.of("ha/h", "t/h"), "Consumo horário exige rendimento positivo. t/h também usa a produtividade do perfil.");
                numero(itens, o.id(), "FRACAO_BIODIESEL", "Fração de biodiesel", "fracaoBiodiesel", o.consumo() != null && "kg/ha".equals(o.consumo().unidade()) ? "0 a 1 em massa" : "0 a 1 em volume", o.fracaoBiodiesel(), false, BigDecimal.ONE, "Reparte diesel e biodiesel na base da unidade informada; zero é válido e ausência é pendência.");
                texto(itens, o.id(), "FONTE_CONSUMO", "Fonte do consumo", "fonte", o.fonte(), "Fonte rastreável do consumo, rendimento e fração informados.");
                if (b.modoAlocacao() == ModoAlocacaoOperacoes.MANUAL)
                    numero(itens, o.id(), "FATOR_ALOCACAO", "Fator de alocação", "fatorAlocacao", "fator", o.fatorAlocacao(), false, null, "Fator manual não negativo aplicado uma vez; zero informado é permitido, ausência não vira um.");
                else if (b.modoAlocacao() == ModoAlocacaoOperacoes.SIMPLES)
                    adicionar(itens, o.id(), "ALOCACAO_SIMPLES", "Alocação simples", "modoAlocacao", "fator", "1", "O consumo pertence integralmente ao Ciclo pelo modo simples escolhido.", "DISPONIVEL", "PADRAO_MODELO", "Modo simples explicitamente escolhido");
                else {
                    boolean alvoExiste = b.alocacao() != null && b.alocacao().culturas() != null && b.alocacao().culturas().stream().anyMatch(c -> c.nomeCultura() != null && !vazio(o.alvoAlocacao()) && c.nomeCultura().trim().equalsIgnoreCase(o.alvoAlocacao().trim()));
                    adicionar(itens, o.id(), "CULTURA_ALVO", "Cultura que recebe esta operação", "alvoAlocacao", "", o.alvoAlocacao(), "Selecione uma cultura existente no sistema de alocação.", vazio(o.alvoAlocacao()) ? "AUSENTE" : alvoExiste ? "DISPONIVEL" : "INVALIDO", "MANUAL", "Sistema de culturas informado no Documento");
                    numero(itens, o.id(), "ANOS_OPERACAO", "Período da operação", "anosOperacao", "anos", o.anosOperacao(), true, null, "Período positivo usado no ajuste entre duração do sistema e duração da operação.");
                }
                if (!vazio(o.equipamento())) adicionar(itens, o.id(), "EQUIPAMENTO", "Equipamento", "equipamento", "", o.equipamento(), "Identificação opcional da origem; não modifica os fatores catalogados.", "DISPONIVEL", "MANUAL", "Documento do Ciclo");
            }
        }
        for (var p : documento.pendenciasOperacoes()) {
            // Mesmas guardas agrícolas, incluindo incompatibilidades e escala; não altera a conclusão.
            var local = localizar(b, p);
            var existente = itens.stream().filter(r -> Objects.equals(r.destino().entradaId(), local.id()) && r.destino().campo().equals(local.campo())).findFirst();
            if (existente.isPresent()) {
                var r = existente.get();
                if (!r.pendente()) itens.set(itens.indexOf(r), new Requisito(r.id(), r.codigo(), r.rotulo(), r.finalidade(), r.unidade(), r.baseTerritorial(), r.baseTemporal(), r.condicao(), "INVALIDO", p.mensagem(), r.origem(), r.consumidores(), r.destino()));
            } else adicionar(itens, local.id(), "VALIDADE_OPERACOES", "Compatibilidade dos dados de operações", local.campo(), "", "", p.mensagem(), "INVALIDO", "MANUAL", "Documento do Ciclo");
        }
        return new Avaliacao("APLICAVEL", List.copyOf(itens));
    }

    private record Local(UUID id, String campo) { }
    private Local localizar(OperacoesCiclo bloco, Pendencia pendencia) {
        String campo = pendencia.campo();
        UUID id = null;
        String local = "modo";
        if (campo.startsWith("operacoes.resumo")) {
            id = bloco.resumo() == null ? null : bloco.resumo().id();
            local = campo.replace("operacoes.resumo", "").replaceFirst("^\\.", "");
            if (local.isEmpty()) local = "fonte";
        } else if (campo.startsWith("operacoes.operacoes[")) {
            int fim = campo.indexOf(']');
            int indice = Integer.parseInt(campo.substring("operacoes.operacoes[".length(), fim));
            id = bloco.operacoes().get(indice).id();
            local = campo.substring(fim + 1).replaceFirst("^\\.", "");
            if (local.isEmpty()) local = "nomeOperacao";
        } else if (campo.startsWith("operacoes.alocacao.culturas[")) {
            int fim = campo.indexOf(']');
            int indice = Integer.parseInt(campo.substring("operacoes.alocacao.culturas[".length(), fim));
            id = bloco.alocacao().culturas().get(indice).id();
            local = campo.substring(fim + 1).replaceFirst("^\\.", "");
            if (local.isEmpty()) local = "nomeCultura";
        } else if (campo.startsWith("operacoes.alocacao")) {
            local = campo.equals("operacoes.alocacao") ? "alocacao" : campo.substring("operacoes.alocacao.".length());
        } else if (campo.startsWith("operacoes.")) local = campo.substring("operacoes.".length());
        if (Set.of("consumo", "rendimento").contains(local)) local += ".valor";
        return new Local("modoAlocacao".equals(local) ? null : id, local);
    }

    private void sistema(List<Requisito> itens, SistemaAlocacaoOperacoes s) {
        if (s == null) { texto(itens, null, "SISTEMA_ALOCACAO", "Sistema de culturas", "alocacao", null, "Informe o sistema de culturas da alocação avançada."); return; }
        boolean temAnos = !vazio(s.anosSistema());
        boolean temDatas = !vazio(s.dataPlantioPrimeiraCultura()) && !vazio(s.dataColheitaUltimaCultura());
        if (!temAnos && !temDatas) texto(itens, null, "PERIODO_SISTEMA", "Duração do sistema", "anosSistema", null, "Informe anos do sistema ou ambas as datas. Anos diferentes de zero prevalecem sobre as datas; zero explícito continua permitido.");
        if (temAnos) numero(itens, null, "ANOS_SISTEMA", "Anos do sistema", "anosSistema", "anos", s.anosSistema(), false, null, "Anos diferentes de zero prevalecem sobre as datas. Zero usa as datas se presentes; sem datas, o sistema conserva duração zero.");
        if (temDatas || !vazio(s.dataPlantioPrimeiraCultura()) || !vazio(s.dataColheitaUltimaCultura())) {
            texto(itens, null, "PLANTIO_SISTEMA", "Primeiro plantio", "dataPlantioPrimeiraCultura", s.dataPlantioPrimeiraCultura(), "As duas datas devem ser válidas e a colheita não pode anteceder o plantio. Usadas quando anos não são informados ou são zero.");
            texto(itens, null, "COLHEITA_SISTEMA", "Última colheita", "dataColheitaUltimaCultura", s.dataColheitaUltimaCultura(), "Fim do sistema de culturas; não altera o período do Ciclo.");
        }
        if (s.culturas() == null || s.culturas().isEmpty()) { texto(itens, null, "CULTURAS_ALOCACAO", "Culturas do sistema", "culturas", null, "Adicione pelo menos uma cultura ao sistema de alocação."); return; }
        var nomes = new HashSet<String>();
        for (var c : s.culturas()) {
            String nome = c.nomeCultura();
            boolean repetido = !vazio(nome) && !nomes.add(nome.trim().toLowerCase(Locale.ROOT));
            adicionar(itens, c.id(), "NOME_CULTURA", "Nome da cultura na alocação", "nomeCultura", "", nome, repetido ? "Cultura repetida no sistema de alocacao: " + nome.trim() : "Nomes devem ser únicos, sem distinguir maiúsculas de minúsculas.", vazio(nome) ? "AUSENTE" : repetido ? "INVALIDO" : "DISPONIVEL", "MANUAL", "Sistema informado no Documento");
            numero(itens, c.id(), "FRACAO_AREA", "Fração da área", "fracaoArea", "0 a 1", c.fracaoArea(), false, BigDecimal.ONE, "Fração da área destinada à cultura. Zero explícito é permitido; não distribui automaticamente os Talhões.");
            if (!vazio(c.diasInformados())) numero(itens, c.id(), "DIAS_INFORMADOS", "Dias informados", "diasInformados", "dias", c.diasInformados(), false, null, "Dias informados prevalecem sobre dias padrão; zero é válido.");
            if (!vazio(c.diasPadrao())) numero(itens, c.id(), "DIAS_PADRAO", "Dias padrão", "diasPadrao", "dias", c.diasPadrao(), false, null, "Usados somente quando dias informados estão ausentes; zero é válido.");
            if (vazio(c.diasInformados()) && vazio(c.diasPadrao())) {
                String nomeNormalizado = vazio(nome) ? "" : java.text.Normalizer.normalize(nome.trim(), java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
                boolean pastagem = Set.of("pasture", "pastagem", "fallow", "pousio").contains(nomeNormalizado);
                adicionar(itens, c.id(), "DIAS_PADRAO", "Dias padrão do método", "diasInformados", "dias", pastagem ? "240 × duração do sistema em anos" : "125", "Padrão existente quando ambos os campos de dias estão ausentes; calculado somente na conclusão.", "DISPONIVEL", "PADRAO_MODELO", "Método vigente de alocação de culturas");
            }
            texto(itens, c.id(), "TRATAMENTO_CARGA", "Tratamento da carga", "tratamento", c.tratamento() == null ? null : switch (c.tratamento()) { case DONATE_LOADS -> "Doar carga"; case NEUTRAL -> "Manter carga"; case RECEIVE_LOADS -> "Receber carga"; }, "Doar redistribui aos receptores; manter conserva a carga; receber incorpora as cargas doadas e o período entre culturas.");
        }
    }

    void exigir(DocumentoAgricola documento) {
        if (documento.operacoes() == null) return;
        var avaliacao = avaliar(documento);
        avaliacao.requisitos().stream().filter(Requisito::pendente).findFirst().ifPresent(r -> { throw new IllegalArgumentException(r.rotulo() + ": " + r.motivo()); });
    }
    private static boolean vazio(String valor) { return valor == null || valor.isBlank(); }
    private static BigDecimal decimal(String valor) { try { return vazio(valor) ? null : new BigDecimal(valor); } catch (NumberFormatException e) { return null; } }
    private void texto(List<Requisito> itens, UUID id, String codigo, String rotulo, String campo, String valor, String condicao) {
        adicionar(itens, id, codigo, rotulo, campo, "", valor, condicao, vazio(valor) ? "AUSENTE" : "DISPONIVEL", "MANUAL", "Documento do Ciclo");
    }
    private void numero(List<Requisito> itens, UUID id, String codigo, String rotulo, String campo, String unidade, String valor, boolean positivo, BigDecimal maximo, String condicao) {
        var n = decimal(valor);
        String situacao = vazio(valor) ? "AUSENTE" : n == null || (positivo ? n.signum() <= 0 : n.signum() < 0) || maximo != null && n.compareTo(maximo) > 0 ? "INVALIDO" : "DISPONIVEL";
        adicionar(itens, id, codigo, rotulo, campo, unidade, valor, condicao, situacao, "MANUAL", "Documento do Ciclo");
    }
    private void medida(List<Requisito> itens, UUID id, String codigo, String rotulo, String campo, Medida m, Set<String> unidades, String condicao) {
        medida(itens, id, codigo, rotulo, campo, m, unidades, condicao, true);
    }
    private void medida(List<Requisito> itens, UUID id, String codigo, String rotulo, String campo, Medida m, Set<String> unidades, String condicao, boolean validarPrecisaoInformada) {
        numero(itens, id, codigo, rotulo, campo, m == null ? String.join(" ou ", new TreeSet<>(unidades)) : m.unidade(), m == null ? null : m.valor(), true, null, condicao);
        var n = m == null ? null : decimal(m.valor());
        if (validarPrecisaoInformada && n != null && (!m.valor().matches("-?\\d+(\\.\\d+)?") || n.scale() > m.escala() || n.precision() - n.scale() > 18)) {
            var r = itens.get(itens.size() - 1);
            itens.set(itens.size() - 1, new Requisito(r.id(), r.codigo(), r.rotulo(), r.finalidade(), r.unidade(), r.baseTerritorial(), r.baseTemporal(), r.condicao(), "INVALIDO", "Confira a precisão: até 18 dígitos inteiros e " + m.escala() + " casas decimais, sem arredondar o valor salvo.", r.origem(), r.consumidores(), r.destino()));
        }
        if (m != null && !unidades.contains(m.unidade())) adicionar(itens, id, codigo + "_UNIDADE", "Unidade de " + rotulo.toLowerCase(Locale.ROOT), campo.replace("valor", "unidade"), m.unidade(), m.unidade(), "Unidades permitidas: " + String.join(", ", new TreeSet<>(unidades)), "INVALIDO", "MANUAL", "Documento do Ciclo");
    }
    private void adicionar(List<Requisito> itens, UUID id, String codigo, String rotulo, String campo, String unidade, String valor, String condicao, String situacao, String origem, String fonte) {
        String secao = Set.of("area", "producao").contains(campo) ? "CULTURA" : "OPERACOES";
        itens.add(new Requisito("OPERACOES:" + codigo + ":" + Objects.toString(id, "ciclo") + ":" + campo + ("VALIDADE_OPERACOES".equals(codigo) ? ":" + condicao.hashCode() : ""), codigo, rotulo, condicao, unidade,
                "Ciclo consolidado", "Ciclo", condicao, situacao, condicao, new Origem(origem, Objects.toString(valor, ""), fonte), Set.of("AREA", "PRODUCAO").contains(codigo) ? MotorCiclo.codigos() : List.of("OPERACOES_AGRICOLAS"), new Destino(secao, campo, null, "modoAlocacao".equals(campo) ? null : id, null)));
    }
}
