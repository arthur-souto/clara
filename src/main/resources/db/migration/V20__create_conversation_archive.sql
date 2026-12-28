-- What was said in each scheduling session, to be shown as a conversation and kept as evidence.
CREATE TABLE mensagem (
    id                  BIGSERIAL    PRIMARY KEY,
    instalacao_id       BIGINT       NOT NULL REFERENCES instalacao (id) ON DELETE CASCADE,
    canal               VARCHAR(10)  NOT NULL CHECK (canal IN ('TELEGRAM', 'WHATSAPP')),
    enviada_pela_empresa BOOLEAN     NOT NULL,
    texto               TEXT         NOT NULL,
    latitude            DOUBLE PRECISION,
    longitude           DOUBLE PRECISION,
    foto_id             VARCHAR(200),
    entregue            BOOLEAN      NOT NULL DEFAULT true,
    criada_em           TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_mensagem_sessao ON mensagem (instalacao_id, criada_em, id);

-- A copy of the photos, so that the evidence does not depend on the channel keeping them.
CREATE TABLE anexo (
    foto_id  VARCHAR(200) PRIMARY KEY,
    conteudo BYTEA        NOT NULL
);

CREATE FUNCTION apagar_anexo() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    DELETE FROM anexo WHERE foto_id = OLD.foto_id;
    RETURN OLD;
END $$;

CREATE TRIGGER mensagem_anexo_apagado AFTER DELETE ON mensagem
    FOR EACH ROW WHEN (OLD.foto_id IS NOT NULL) EXECUTE FUNCTION apagar_anexo();
