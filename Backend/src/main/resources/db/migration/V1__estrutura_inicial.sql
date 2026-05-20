create table usuarios (
    id uuid primary key,
    nome varchar(160) not null,
    email varchar(180) not null unique,
    senha_hash varchar(120) not null,
    papel varchar(30) not null,
    status varchar(30) not null,
    senha_temporaria boolean not null,
    criado_em timestamp not null,
    atualizado_em timestamp not null
);

create table sessoes_usuario (
    id uuid primary key,
    usuario_id uuid not null references usuarios(id),
    token_hash varchar(100) not null unique,
    expira_em timestamp not null,
    revogada boolean not null,
    criada_em timestamp not null
);

create table culturas (
    id uuid primary key,
    codigo varchar(80) not null unique,
    nome varchar(120) not null,
    status varchar(30) not null
);

create table fazendas (
    id uuid primary key,
    usuario_id uuid not null references usuarios(id),
    nome varchar(160) not null,
    hectares_totais numeric(19,6) not null,
    hectares_produtivos numeric(19,6) not null,
    produtividade_ton_ha numeric(19,6) not null,
    localizacao varchar(220) not null,
    status varchar(30) not null,
    criada_em timestamp not null,
    atualizada_em timestamp not null
);

create table talhoes (
    id uuid primary key,
    fazenda_id uuid not null references fazendas(id),
    cultura_id uuid not null references culturas(id),
    nome varchar(160) not null,
    hectares numeric(19,6) not null,
    status varchar(30) not null,
    criado_em timestamp not null,
    atualizado_em timestamp not null
);

create table cadastros_emissao (
    id uuid primary key,
    usuario_id uuid not null references usuarios(id),
    fazenda_id uuid not null references fazendas(id),
    talhao_id uuid not null references talhoes(id),
    data_referencia date not null,
    estado varchar(40) not null,
    status varchar(30) not null,
    criado_em timestamp not null,
    atualizado_em timestamp not null
);

create table respostas_emissao (
    id uuid primary key,
    cadastro_id uuid not null references cadastros_emissao(id),
    chave varchar(120) not null,
    valor numeric(19,6) not null,
    unidade varchar(40) not null,
    criado_em timestamp not null,
    unique (cadastro_id, chave)
);

create table resultados_emissao (
    id uuid primary key,
    cadastro_id uuid not null references cadastros_emissao(id),
    ativo boolean not null,
    versao_motor varchar(80) not null,
    data_referencia date not null,
    fazenda_id_snapshot uuid not null,
    fazenda_nome_snapshot varchar(160) not null,
    talhao_id_snapshot uuid not null,
    talhao_nome_snapshot varchar(160) not null,
    cultura_id_snapshot uuid not null,
    cultura_nome_snapshot varchar(120) not null,
    hectares_talhao_snapshot numeric(19,6) not null,
    produtividade_ton_ha_snapshot numeric(19,6) not null,
    respostas_snapshot text not null,
    emissao_total_kg_co2e numeric(19,6) not null,
    emissao_por_hectare_kg_co2e numeric(19,6) not null,
    emissao_por_tonelada_kg_co2e numeric(19,6) not null,
    status_calculo varchar(40) not null,
    alertas text,
    valores_padrao text,
    criado_em timestamp not null
);

create index idx_fazendas_usuario_status on fazendas(usuario_id, status);
create index idx_talhoes_fazenda_status on talhoes(fazenda_id, status);
create index idx_cadastros_usuario_status on cadastros_emissao(usuario_id, status, estado);
create index idx_resultados_cadastro_ativo on resultados_emissao(cadastro_id, ativo);
create index idx_resultados_dashboard on resultados_emissao(fazenda_id_snapshot, talhao_id_snapshot, cultura_id_snapshot, data_referencia, ativo);
