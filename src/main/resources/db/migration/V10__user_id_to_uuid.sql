-- Swaps the numeric user id for a UUID, keeping accounts, photos and open sessions.
ALTER TABLE usuario ADD COLUMN uuid UUID NOT NULL DEFAULT gen_random_uuid();

ALTER TABLE refresh_token ADD COLUMN usuario_uuid UUID;
UPDATE refresh_token r SET usuario_uuid = u.uuid FROM usuario u WHERE u.id = r.usuario_id;
-- Dropping the column also drops its foreign key and index.
ALTER TABLE refresh_token DROP COLUMN usuario_id;

ALTER TABLE usuario DROP COLUMN id;
ALTER TABLE usuario RENAME COLUMN uuid TO id;
ALTER TABLE usuario ADD PRIMARY KEY (id);

ALTER TABLE refresh_token RENAME COLUMN usuario_uuid TO usuario_id;
ALTER TABLE refresh_token
    ALTER COLUMN usuario_id SET NOT NULL,
    ADD FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE CASCADE;
CREATE INDEX idx_refresh_token_usuario ON refresh_token (usuario_id);
