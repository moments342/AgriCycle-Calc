CREATE TABLE execucoes_calculos_anteriores (
    id UUID PRIMARY KEY,
    cadastro_id UUID NOT NULL REFERENCES cadastros_emissao(id),
    numero INTEGER NOT NULL,
    chave_idempotente VARCHAR(100) NOT NULL,
    comando_json TEXT NOT NULL,
    documento_json TEXT NOT NULL,
    UNIQUE (cadastro_id, numero),
    UNIQUE (cadastro_id, chave_idempotente)
);
