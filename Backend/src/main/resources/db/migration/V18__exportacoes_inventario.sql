-- Artefatos imutáveis; downloads nunca reconstroem arquivos a partir de dados vivos.
create table exportacoes_inventario (
    id uuid primary key,
    revisao_id uuid not null references finalizacoes_revisao(revisao_id),
    autor_id uuid not null references usuarios(id),
    criado_em timestamp with time zone not null,
    registro text not null,
    snapshot_bytes bytea not null,
    icv_bytes bytea not null,
    pdf_bytes bytea
);
create index exportacoes_revisao on exportacoes_inventario(revisao_id, criado_em);
