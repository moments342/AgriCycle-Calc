alter table resultados_emissao add column biomassa_queimada_co2_biogenico_kg numeric(19,6) not null default 0;
alter table resultados_emissao add column biomassa_queimada_co_kg numeric(19,6) not null default 0;
alter table resultados_emissao add column biomassa_queimada_ch4_kg numeric(19,6) not null default 0;
alter table resultados_emissao add column biomassa_queimada_n2o_kg numeric(19,6) not null default 0;
alter table resultados_emissao add column biomassa_queimada_nox_kg numeric(19,6) not null default 0;
