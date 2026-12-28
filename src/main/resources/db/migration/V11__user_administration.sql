ALTER TABLE usuario
    ADD COLUMN administrador BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN teste         BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN ativo         BOOLEAN NOT NULL DEFAULT TRUE;

-- Somebody has to be able to manage the others: the first account does.
UPDATE usuario SET administrador = TRUE WHERE id = (SELECT id FROM usuario ORDER BY criado_em, id LIMIT 1);
