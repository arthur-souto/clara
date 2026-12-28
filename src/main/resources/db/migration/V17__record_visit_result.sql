-- What happened when the technician went, and what a visit costs the company.
ALTER TABLE instalacao
    ADD COLUMN visita_resultado VARCHAR(20) CHECK (visita_resultado IN
        ('REALIZADA', 'CLIENTE_AUSENTE', 'LOCAL_SEM_CONDICOES', 'ENDERECO_ERRADO', 'OUTRO'));

CREATE TABLE custo_visita (
    id            SMALLINT       PRIMARY KEY CHECK (id = 1),
    valor         NUMERIC(10, 2) NOT NULL CHECK (valor >= 0),
    atualizado_em TIMESTAMPTZ    NOT NULL DEFAULT now()
);
