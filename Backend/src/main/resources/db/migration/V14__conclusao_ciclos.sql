ALTER TABLE ciclos ADD COLUMN documento_versao BIGINT NOT NULL DEFAULT 1;
UPDATE ciclos SET documento_versao = versao;

CREATE TABLE lotes_calculo (
    id UUID PRIMARY KEY,
    ciclo_id UUID NOT NULL REFERENCES ciclos(id),
    revisao_id UUID NOT NULL REFERENCES revisoes(id),
    documento_versao BIGINT NOT NULL,
    ciclo_versao BIGINT NOT NULL,
    dados TEXT NOT NULL,
    FOREIGN KEY (ciclo_id, documento_versao) REFERENCES documentos_ciclo(ciclo_id, versao)
);
CREATE TABLE snapshots_motor (
    id UUID PRIMARY KEY,
    lote_id UUID NOT NULL REFERENCES lotes_calculo(id),
    motor VARCHAR(80) NOT NULL,
    dados TEXT NOT NULL,
    UNIQUE (lote_id, motor)
);
CREATE TABLE avaliacoes_aplicabilidade (
    lote_id UUID NOT NULL REFERENCES lotes_calculo(id),
    motor VARCHAR(80) NOT NULL,
    dados TEXT NOT NULL,
    PRIMARY KEY (lote_id, motor)
);
CREATE TABLE contribuicoes_resultado (
    id UUID PRIMARY KEY,
    snapshot_id UUID NOT NULL REFERENCES snapshots_motor(id),
    dados TEXT NOT NULL
);
CREATE INDEX lotes_por_ciclo ON lotes_calculo(ciclo_id, ciclo_versao);
CREATE INDEX lotes_por_revisao ON lotes_calculo(revisao_id);
CREATE INDEX contribuicoes_por_snapshot ON contribuicoes_resultado(snapshot_id);
