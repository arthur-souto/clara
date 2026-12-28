CREATE TABLE refresh_token (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id   BIGINT      NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    sessao       UUID        NOT NULL,
    token_hash   CHAR(64)    NOT NULL UNIQUE,
    expira_em    TIMESTAMPTZ NOT NULL,
    usado_em     TIMESTAMPTZ,
    revogado_em  TIMESTAMPTZ,
    criado_em    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_token_sessao ON refresh_token (sessao);
CREATE INDEX idx_refresh_token_usuario ON refresh_token (usuario_id);
