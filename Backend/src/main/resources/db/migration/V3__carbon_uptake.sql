alter table cadastros_emissao add column tipo_calculo varchar(40) not null default 'AMONIA_BR';

alter table resultados_emissao add column tipo_calculo varchar(40) not null default 'AMONIA_BR';
alter table resultados_emissao add column co2_capturado_kg_ha numeric(19,6) not null default 0;
alter table resultados_emissao add column co2_capturado_kg_talhao numeric(19,6) not null default 0;
alter table resultados_emissao add column por_tonelada_kg_co2 numeric(19,6) not null default 0;
