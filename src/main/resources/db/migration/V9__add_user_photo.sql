-- The image lives in object storage; only where to find it is kept here.
ALTER TABLE usuario
    ADD COLUMN foto_chave VARCHAR(200),
    ADD COLUMN foto_tipo  VARCHAR(20);
