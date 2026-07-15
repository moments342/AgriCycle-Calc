alter table culturas add column perfil_fcr varchar(50);
alter table culturas add constraint uk_culturas_perfil_fcr unique (perfil_fcr);
