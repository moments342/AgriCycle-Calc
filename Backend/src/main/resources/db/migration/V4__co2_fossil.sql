alter table resultados_emissao add column co2_fossil_kg numeric(19,6) not null default 0;
alter table resultados_emissao add column co2_fossil_kg_ha numeric(19,6) not null default 0;
alter table resultados_emissao add column co2_fossil_por_tonelada_kg numeric(19,6) not null default 0;
