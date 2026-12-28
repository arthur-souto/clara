-- The order of the customer pages.
CREATE INDEX idx_cliente_ordem ON cliente (lower(nome), id);
