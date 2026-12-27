CREATE TABLE movimentacao (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    instalacao_id  BIGINT      NOT NULL REFERENCES instalacao (id) ON DELETE CASCADE,
    tipo           VARCHAR(30) NOT NULL CHECK (tipo IN (
        'CADASTRO', 'CONVERSA_INICIADA', 'LINK_REABERTO', 'CONFIRMACAO', 'PEDIDO_REAGENDAMENTO',
        'MOTIVO_SOLICITADO', 'MOTIVO_REPETIDO', 'CANCELAMENTO', 'NAO_ENTENDIDO', 'ENCAMINHADO_ATENDENTE'
    )),
    status         VARCHAR(30) NOT NULL,
    etapa          VARCHAR(30) NOT NULL,
    registrada_em  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_movimentacao_instalacao ON movimentacao (instalacao_id);
