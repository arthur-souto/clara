CREATE TABLE cliente (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome      VARCHAR(120) NOT NULL,
    telefone  VARCHAR(20)  NOT NULL UNIQUE,
    endereco  VARCHAR(255) NOT NULL,
    chat_id   BIGINT UNIQUE
);

CREATE TABLE instalacao (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cliente_id  BIGINT      NOT NULL REFERENCES cliente (id),
    codigo_convite VARCHAR(64) NOT NULL UNIQUE,
    data        DATE        NOT NULL,
    turno       VARCHAR(10) NOT NULL CHECK (turno IN ('MANHA', 'TARDE')),
    status      VARCHAR(30) NOT NULL DEFAULT 'PENDENTE' CHECK (status IN (
        'PENDENTE', 'CONFIRMADA', 'REAGENDAMENTO_SOLICITADO',
        'CANCELAMENTO_SOLICITADO', 'SEM_RESPOSTA', 'EM_ATENDIMENTO'
    )),
    etapa       VARCHAR(30) NOT NULL DEFAULT 'NAO_INICIADA' CHECK (etapa IN (
        'NAO_INICIADA', 'AGUARDANDO_CONFIRMACAO', 'AGUARDANDO_DIA',
        'AGUARDANDO_TURNO', 'AGUARDANDO_MOTIVO', 'FINALIZADA'
    ))
);

CREATE TABLE resposta (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    instalacao_id  BIGINT      NOT NULL REFERENCES instalacao (id),
    tipo           VARCHAR(20) NOT NULL
        CHECK (tipo IN ('CONFIRMOU', 'REAGENDOU', 'CANCELOU')),
    novo_dia       DATE,
    novo_turno     VARCHAR(10) CHECK (novo_turno IN ('MANHA', 'TARDE')),
    motivo         TEXT,
    respondida_em  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (tipo = 'REAGENDOU' OR (novo_dia IS NULL AND novo_turno IS NULL)),
    CHECK (tipo = 'CANCELOU' OR motivo IS NULL)
);

CREATE INDEX idx_instalacao_data_status ON instalacao (data, status);
CREATE INDEX idx_instalacao_cliente ON instalacao (cliente_id);
CREATE INDEX idx_resposta_instalacao ON resposta (instalacao_id);
