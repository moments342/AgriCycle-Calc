package com.agricycle.p03.admin;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class AdminVisaoGeralService {
    // Uma linha por inventário antes de contar os estados. A atividade considera inclusive
    // arquivamentos e gerações de arquivos, sem ler documentos, artefatos ou eventos de consulta.
    private static final String PROJETOS = """
            with atividade as (
                select r.inventario_id,
                       max(greatest(r.atualizado_em, c.atualizado_em, e.gerado_em)) as atualizado_em,
                       count(c.id) filter (where r.estado = 'RASCUNHO' and c.estado <> 'DESCARTADO') as ciclos_ativos
                from revisoes r
                left join ciclos c on c.revisao_id = r.id
                left join (select revisao_id, max(criado_em) as gerado_em
                           from exportacoes_inventario group by revisao_id) e on e.revisao_id = r.id
                group by r.inventario_id
            ), trabalho as (
                select f.projeto_id, f.id as fazenda_id, f.arquivado, i.id as inventario_id,
                       not f.arquivado and not i.arquivado as ativo,
                       i.rascunho_ativo_id is not null as rascunho, i.revisao_oficial_id is not null as oficial,
                       a.ciclos_ativos, greatest(f.atualizado_em, i.atualizado_em, a.atualizado_em) as atualizado_em
                from fazendas_trabalho f
                left join inventarios i on i.fazenda_id = f.id
                left join atividade a on a.inventario_id = i.id
            ), totais as (
                select projeto_id,
                       count(distinct fazenda_id) filter (where not arquivado) as fazendas,
                       count(inventario_id) filter (where ativo and rascunho) as em_andamento,
                       count(inventario_id) filter (where ativo and not rascunho and oficial) as finalizados,
                       count(inventario_id) filter (where ativo and not rascunho and not oficial) as sem_revisao,
                       count(inventario_id) filter (where ativo and rascunho and ciclos_ativos = 0) as sem_ciclos,
                       max(atualizado_em) as atualizado_em
                from trabalho group by projeto_id
            )
            select p.id, p.nome, p.responsavel_id, u.nome as responsavel_nome, u.email, p.arquivado,
                   (p.arquivado or u.status <> 'ATIVO' or u.papel <> 'USUARIO' or u.senha_temporaria) as bloqueado,
                   t.fazendas, t.em_andamento, t.finalizados, t.sem_revisao, t.sem_ciclos,
                   greatest(p.atualizado_em, t.atualizado_em) as atualizado_em
            from projetos p
            join usuarios u on u.id = p.responsavel_id
            left join totais t on t.projeto_id = p.id
            order by p.nome, u.nome, u.email, p.id
            """;

    private final JdbcTemplate jdbc;

    public AdminVisaoGeralService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public VisaoGeral consultar() {
        long ativos = jdbc.queryForObject(
                "select count(*) from usuarios where papel = 'USUARIO' and status = 'ATIVO'", Long.class);
        var projetos = jdbc.query(PROJETOS, (rs, linha) -> new Projeto(
                rs.getObject("id", UUID.class), rs.getString("nome"), rs.getObject("responsavel_id", UUID.class),
                rs.getString("responsavel_nome"), rs.getString("email"), rs.getBoolean("arquivado"),
                rs.getBoolean("bloqueado"), rs.getLong("fazendas"), rs.getLong("em_andamento"),
                rs.getLong("finalizados"), rs.getLong("sem_revisao"), rs.getLong("sem_ciclos"),
                rs.getObject("atualizado_em", OffsetDateTime.class).toInstant()));
        return new VisaoGeral(ativos, projetos);
    }

    public record VisaoGeral(long assistentesAtivos, List<Projeto> projetos) {}
    public record Projeto(UUID id, String nome, UUID responsavelId, String responsavelNome, String responsavelEmail,
                          boolean arquivado, boolean bloqueadoParaEdicao, long fazendas, long emAndamento,
                          long finalizados, long semRevisao, long semCiclosAtivos, Instant atualizadoEm) {}
}
