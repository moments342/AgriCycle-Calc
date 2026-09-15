-- Os cadastros e resultados P0.3 permanecem nas tabelas anteriores.
-- Não há inferência de Região, Projeto ou cultura para registros legados.
create table fazendas_trabalho (
    id uuid primary key,
    projeto_id uuid not null references projetos(id),
    nome varchar(160) not null,
    nome_ativo varchar(160),
    produtor varchar(160),
    area_total numeric(19,6) not null check (area_total > 0),
    area_produtiva numeric(19,6) not null check (area_produtiva > 0 and area_produtiva <= area_total),
    regiao_id varchar(220) not null,
    arquivado boolean not null default false,
    versao bigint not null,
    criado_em timestamp with time zone not null,
    atualizado_em timestamp with time zone not null,
    unique (projeto_id, nome_ativo)
);
create table talhoes_trabalho (
    id uuid primary key,
    fazenda_id uuid not null references fazendas_trabalho(id),
    nome varchar(160) not null,
    nome_normalizado varchar(160) not null,
    area numeric(19,6) not null check (area > 0),
    ordem integer not null,
    versao bigint not null,
    criado_em timestamp with time zone not null,
    atualizado_em timestamp with time zone not null,
    unique (fazenda_id, nome_normalizado)
);
