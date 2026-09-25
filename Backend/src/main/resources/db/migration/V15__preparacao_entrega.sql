CREATE TABLE preparacao_entrega (
    revisao_id UUID NOT NULL REFERENCES revisoes(id),
    chave VARCHAR(80) NOT NULL,
    versao BIGINT NOT NULL,
    registro TEXT NOT NULL,
    PRIMARY KEY (revisao_id, chave, versao)
);
