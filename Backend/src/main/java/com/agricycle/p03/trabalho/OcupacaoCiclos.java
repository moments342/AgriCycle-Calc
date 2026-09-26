package com.agricycle.p03.trabalho;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Confere ocupações na mesma Revisão, pelas áreas e datas civis dos Documentos atuais. */
@Component
class OcupacaoCiclos {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    OcupacaoCiclos(JdbcTemplate jdbc, ObjectMapper json) { this.jdbc = jdbc; this.json = json; }
    private record Ocupante(UUID id, int numero, DocumentoAgricola documento, LocalDate inicio, LocalDate fim, Map<UUID, BigDecimal> areas) { }

    List<DocumentoAgricola.Pendencia> pendencias(UUID cicloId, int numero, DocumentoAgricola documento, InventariosService.Revisao revisao) {
        Set<DocumentoAgricola.Pendencia> pendencias = new LinkedHashSet<>();
        if (documento.ocupacoes() != null && !documento.ocupacoes().isEmpty()) {
            Set<UUID> permitidos = new HashSet<>(jdbc.query("select id from ciclos where revisao_id = ? and id <> ?", (rs, n) -> rs.getObject(1, UUID.class), revisao.id(), cicloId));
            Set<UUID> talhoes = new HashSet<>();
            revisao.contexto().path("talhoes").forEach(t -> talhoes.add(UUID.fromString(t.path("id").asText())));
            for (var declaracao : documento.ocupacoes()) {
                if (!permitidos.contains(declaracao.cicloId())) pendencias.add(new DocumentoAgricola.Pendencia("ocupacao", "Selecione outro Ciclo desta mesma Revisão para declarar a ocupação compartilhada."));
                if ("SEM_TALHOES".equals(revisao.modoTerritorial()) ? declaracao.talhaoId() != null : !talhoes.contains(declaracao.talhaoId()))
                    pendencias.add(new DocumentoAgricola.Pendencia("ocupacao", "Confira a área e os Talhões aos quais a declaração de ocupação se aplica nesta Revisão."));
            }
        }
        var atual = ocupante(cicloId, numero, documento, revisao);
        if (atual == null) return List.copyOf(pendencias);
        var outros = jdbc.query("""
                select c.id, c.numero, d.documento from ciclos c join documentos_ciclo d on d.ciclo_id = c.id and d.versao = c.documento_versao
                where c.revisao_id = ? and c.id <> ? and c.estado <> 'DESCARTADO' order by c.numero
                """, (rs, n) -> {
            try { return ocupante(rs.getObject("id", UUID.class), rs.getInt("numero"), json.readValue(rs.getString("documento"), DocumentoAgricola.class), revisao); }
            catch (java.io.IOException e) { throw new IllegalStateException("Documento persistido ilegível", e); }
        }, revisao.id(), cicloId);
        List<Ocupante> candidatos = new ArrayList<>(); candidatos.add(atual);
        outros.stream().filter(Objects::nonNull).filter(o -> !atual.inicio().isAfter(o.fim()) && !o.inicio().isAfter(atual.fim())).forEach(candidatos::add);
        for (var escopo : atual.areas().keySet()) {
            var participantes = candidatos.stream().filter(o -> o.areas().containsKey(escopo)).toList();
            Set<LocalDate> inicios = new TreeSet<>(); inicios.add(atual.inicio());
            participantes.stream().map(Ocupante::inicio).filter(d -> !d.isBefore(atual.inicio())).forEach(inicios::add);
            for (var dia : inicios) {
                var ativos = participantes.stream().filter(o -> !dia.isBefore(o.inicio()) && !dia.isAfter(o.fim())).toList();
                conferirCapacidade(ativos, escopo, revisao, pendencias);
            }
        }
        return List.copyOf(pendencias);
    }

    private void conferirCapacidade(List<Ocupante> ativos, UUID escopo, InventariosService.Revisao revisao, Set<DocumentoAgricola.Pendencia> pendencias) {
        Map<UUID, UUID> grupos = new HashMap<>(); ativos.forEach(o -> grupos.put(o.id(), o.id()));
        boolean classificacoesValidas = true;
        for (int i = 0; i < ativos.size(); i++) for (int j = i + 1; j < ativos.size(); j++) {
            var a = ativos.get(i); var b = ativos.get(j);
            var local = tipo(a, b.id(), escopo); var remoto = tipo(b, a.id(), escopo);
            String par = "Ciclos " + a.numero() + " e " + b.numero() + " em " + nomeEscopo(escopo, revisao);
            if (local == null && remoto == null) {
                pendencias.add(new DocumentoAgricola.Pendencia("ocupacao", "Classifique a ocupação simultânea entre os " + par + "."));
                classificacoesValidas = false;
            } else if (local != null && remoto != null && local != remoto) {
                pendencias.add(new DocumentoAgricola.Pendencia("ocupacao", "Concilie as classificações divergentes entre os " + par + "."));
                classificacoesValidas = false;
            } else if ((local != null ? local : remoto) == DocumentoAgricola.TipoOcupacao.CONSORCIO)
                grupos.put(raiz(grupos, b.id()), raiz(grupos, a.id()));
        }
        if (!classificacoesValidas) return;
        for (int i = 0; i < ativos.size(); i++) for (int j = i + 1; j < ativos.size(); j++) {
            var a = ativos.get(i); var b = ativos.get(j);
            var tipo = tipo(a, b.id(), escopo); if (tipo == null) tipo = tipo(b, a.id(), escopo);
            if (raiz(grupos, a.id()).equals(raiz(grupos, b.id())) && tipo != DocumentoAgricola.TipoOcupacao.CONSORCIO) {
                pendencias.add(new DocumentoAgricola.Pendencia("ocupacao", "Concilie o consórcio: todos os Ciclos que compartilham a mesma área devem declarar consórcio entre si em " + nomeEscopo(escopo, revisao) + "."));
                return;
            }
        }
        Map<UUID, BigDecimal> areasGrupos = new HashMap<>();
        for (var ativo : ativos) areasGrupos.merge(raiz(grupos, ativo.id()), ativo.areas().get(escopo), BigDecimal::max);
        var total = areasGrupos.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(capacidade(escopo, revisao)) > 0)
            pendencias.add(new DocumentoAgricola.Pendencia("ocupacao", "A ocupação simultânea excede a capacidade de " + nomeEscopo(escopo, revisao) + ": " + total.stripTrailingZeros().toPlainString() + " ha."));
    }
    private UUID raiz(Map<UUID, UUID> grupos, UUID id) {
        UUID atual = id;
        while (!grupos.get(atual).equals(atual)) atual = grupos.get(atual);
        return atual;
    }

    private DocumentoAgricola.TipoOcupacao tipo(Ocupante origem, UUID destino, UUID escopo) {
        if (origem.documento().ocupacoes() == null) return null;
        return origem.documento().ocupacoes().stream().filter(o -> o.cicloId().equals(destino) && Objects.equals(o.talhaoId(), escopo))
                .map(DocumentoAgricola.Ocupacao::tipo).findFirst().orElse(null);
    }
    private BigDecimal capacidade(UUID escopo, InventariosService.Revisao revisao) {
        if (escopo == null) return new BigDecimal(revisao.contexto().path("fazenda").path("areaProdutiva").asText());
        for (var talhao : revisao.contexto().path("talhoes")) if (talhao.path("id").asText().equals(escopo.toString())) return new BigDecimal(talhao.path("area").asText());
        return BigDecimal.ZERO;
    }

    private Ocupante ocupante(UUID id, int numero, DocumentoAgricola documento, InventariosService.Revisao revisao) {
        try {
            LocalDate inicio = LocalDate.parse(documento.dataInicial()), fim = LocalDate.parse(documento.dataFinal());
            if (fim.isBefore(inicio) || inicio.isBefore(revisao.dataInicial()) || fim.isAfter(revisao.dataFinal())) return null;
            Map<UUID, BigDecimal> areas = new LinkedHashMap<>();
            if ("SEM_TALHOES".equals(revisao.modoTerritorial())) areas.put(null, positiva(documento.area()));
            else if (documento.areasTalhoes() != null) for (var parcela : documento.areasTalhoes()) {
                if (!documento.talhaoIds().contains(parcela.talhaoId())) continue;
                try { areas.put(parcela.talhaoId(), positiva(parcela.area())); }
                catch (NumberFormatException incompleta) { /* As áreas conhecidas dos demais recortes ainda ocupam hectares. */ }
            }
            return new Ocupante(id, numero, documento, inicio, fim, areas);
        } catch (DateTimeParseException | NumberFormatException e) { return null; }
    }
    private BigDecimal positiva(DocumentoAgricola.Medida medida) {
        if (!medida.valor().matches("\\d+(\\.\\d+)?")) throw new NumberFormatException();
        var valor = new BigDecimal(medida.valor());
        if (valor.signum() <= 0 || valor.scale() > medida.escala() || valor.precision() - valor.scale() > 18) throw new NumberFormatException();
        return valor;
    }
    private String nomeEscopo(UUID escopo, InventariosService.Revisao revisao) {
        if (escopo == null) return "área produtiva da Fazenda";
        for (var talhao : revisao.contexto().path("talhoes")) if (talhao.path("id").asText().equals(escopo.toString())) return talhao.path("nome").asText();
        return "Talhão fora do contexto";
    }
}
