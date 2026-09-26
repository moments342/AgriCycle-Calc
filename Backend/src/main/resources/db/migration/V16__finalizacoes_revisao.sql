-- Projeção oficial congelada a partir das contribuições e metadados da Revisão.
-- Não é um Snapshot de motor nem uma exportação PDF/ICV.
create table finalizacoes_revisao (
    revisao_id uuid primary key references revisoes(id),
    autor_id uuid not null references usuarios(id),
    finalizada_em timestamp with time zone not null,
    registro text not null
);
