create table inventarios (
    id uuid primary key,
    fazenda_id uuid not null references fazendas_trabalho(id),
    nome_ativo varchar(160),
    arquivado boolean not null default false,
    versao bigint not null,
    rascunho_ativo_id uuid,
    revisao_oficial_id uuid,
    criado_em timestamp with time zone not null,
    atualizado_em timestamp with time zone not null,
    unique (fazenda_id, nome_ativo)
);

create table revisoes (
    id uuid primary key,
    inventario_id uuid not null references inventarios(id),
    numero integer not null check (numero > 0),
    origem_id uuid references revisoes(id),
    estado varchar(20) not null check (estado in ('RASCUNHO', 'FINALIZADA', 'DESCARTADA')),
    rascunho_do_inventario uuid unique references inventarios(id),
    nome varchar(160) not null,
    data_inicial date not null,
    data_final date not null check (data_final >= data_inicial),
    modo_territorial varchar(20) not null check (modo_territorial in ('COM_TALHOES', 'SEM_TALHOES')),
    schema_versao integer not null,
    contexto text not null,
    versao bigint not null,
    autor_id uuid not null references usuarios(id),
    criado_em timestamp with time zone not null,
    atualizado_em timestamp with time zone not null,
    unique (inventario_id, numero),
    unique (inventario_id, id),
    check ((estado = 'RASCUNHO' and rascunho_do_inventario is not null and rascunho_do_inventario = inventario_id)
        or (estado <> 'RASCUNHO' and rascunho_do_inventario is null))
);
alter table inventarios add constraint fk_inventario_rascunho
    foreign key (id, rascunho_ativo_id) references revisoes(inventario_id, id);
alter table inventarios add constraint fk_inventario_oficial
    foreign key (id, revisao_oficial_id) references revisoes(inventario_id, id);

create table revisao_talhoes (
    revisao_id uuid not null references revisoes(id),
    talhao_id uuid not null references talhoes_trabalho(id),
    primary key (revisao_id, talhao_id)
);
