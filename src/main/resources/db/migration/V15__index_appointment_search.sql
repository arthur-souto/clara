-- The order of the appointment pages, so that a page does not sort the whole table.
CREATE INDEX idx_instalacao_agenda ON instalacao (data, turno, id);

-- Search by any part of the name, phone or address.
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE INDEX idx_cliente_nome_trgm ON cliente USING gin (nome gin_trgm_ops);
CREATE INDEX idx_cliente_telefone_trgm ON cliente USING gin (telefone gin_trgm_ops);
CREATE INDEX idx_cliente_endereco_trgm ON cliente USING gin (endereco gin_trgm_ops);
