-- O núcleo de inventário não reinterpreta nem descarta os cadastros P0.3.
create table projetos (
    id uuid primary key,
    responsavel_id uuid not null references usuarios(id),
    nome varchar(160) not null,
    nome_ativo varchar(160),
    arquivado boolean not null default false,
    versao bigint not null,
    criado_em timestamp with time zone not null,
    atualizado_em timestamp with time zone not null,
    unique (responsavel_id, nome_ativo)
);

create table comandos_trabalho (
    ator_id uuid not null references usuarios(id),
    chave uuid not null,
    operacao varchar(220) not null,
    conteudo text not null,
    resposta text not null,
    criado_em timestamp with time zone not null,
    primary key (ator_id, chave)
);

create table auditoria_trabalho (
    id uuid primary key,
    agregado_id uuid not null,
    acao varchar(80) not null,
    ator_id uuid not null references usuarios(id),
    instante timestamp with time zone not null,
    versao_anterior bigint not null,
    versao_posterior bigint not null,
    dados text not null
);
create index idx_auditoria_trabalho_agregado on auditoria_trabalho(agregado_id, instante);
