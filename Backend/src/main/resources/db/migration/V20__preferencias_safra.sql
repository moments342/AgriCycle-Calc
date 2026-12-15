create table preferencias_safra (
    revisao_id uuid not null references revisoes(id),
    assistente_id uuid not null references usuarios(id),
    estacao varchar(10) not null check (estacao in ('VERAO', 'INVERNO')),
    ciclo_id uuid not null references ciclos(id),
    reutilizar boolean not null,
    primary key (revisao_id, assistente_id, estacao)
);
