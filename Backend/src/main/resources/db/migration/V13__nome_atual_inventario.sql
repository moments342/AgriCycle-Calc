alter table inventarios add column nome varchar(160);
update inventarios set nome = (select r.nome from revisoes r where r.id = coalesce(inventarios.rascunho_ativo_id, inventarios.revisao_oficial_id));
alter table inventarios alter column nome set not null;
