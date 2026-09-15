create table ciclos (
    id uuid primary key,
    revisao_id uuid not null references revisoes(id),
    numero integer not null check (numero > 0),
    origem_id uuid references ciclos(id),
    estado varchar(20) not null check (estado in ('RASCUNHO', 'CONCLUIDO', 'DESCARTADO')),
    versao bigint not null,
    criado_em timestamp with time zone not null,
    atualizado_em timestamp with time zone not null,
    unique (revisao_id, numero)
);
create table documentos_ciclo (
    ciclo_id uuid not null references ciclos(id),
    versao bigint not null,
    schema_versao integer not null,
    documento text not null,
    autor_id uuid not null references usuarios(id),
    sessao_edicao uuid not null,
    criado_em timestamp with time zone not null,
    primary key (ciclo_id, versao)
);
create table pontos_retomada (
    ciclo_id uuid not null references ciclos(id),
    assistente_id uuid not null references usuarios(id),
    subsecao varchar(80) not null,
    versao bigint not null,
    primary key (ciclo_id, assistente_id)
);
