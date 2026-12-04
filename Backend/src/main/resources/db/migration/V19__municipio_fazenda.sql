-- A região anterior não identifica um município. Cadastros e contextos históricos são preservados.
alter table fazendas_trabalho add column municipio_id varchar(7);
