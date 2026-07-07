delete from resultados_emissao;
delete from respostas_emissao;
update cadastros_emissao set estado = 'RASCUNHO';

alter table cadastros_emissao add column entrada_json text;

drop table respostas_emissao;

alter table resultados_emissao add column entrada_snapshot text not null;
alter table resultados_emissao add column resultado_json text not null;
alter table resultados_emissao add column fertilizantes_minerais_kg_nh3_ha numeric(19,6) not null;
alter table resultados_emissao add column vinhaca_kg_nh3_ha numeric(19,6) not null;
alter table resultados_emissao add column manure_kg_nh3_ha numeric(19,6) not null;
alter table resultados_emissao add column total_kg_nh3_ha numeric(19,6) not null;
alter table resultados_emissao add column total_kg_nh3_talhao numeric(19,6) not null;
alter table resultados_emissao add column por_tonelada_kg_nh3 numeric(19,6) not null;

alter table resultados_emissao drop column respostas_snapshot;
alter table resultados_emissao drop column emissao_total_kg_co2e;
alter table resultados_emissao drop column emissao_por_hectare_kg_co2e;
alter table resultados_emissao drop column emissao_por_tonelada_kg_co2e;
alter table resultados_emissao drop column valores_padrao;
