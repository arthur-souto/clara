CREATE TABLE mensagem_processada (
    chat_id        BIGINT      NOT NULL,
    update_id      BIGINT      NOT NULL,
    resposta       TEXT,
    processada_em  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (chat_id, update_id)
);
