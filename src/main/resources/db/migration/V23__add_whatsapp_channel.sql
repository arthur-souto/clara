-- WhatsApp beside Telegram. A customer may talk on both, so each channel keeps its own identifier.
ALTER TABLE cliente ADD COLUMN whatsapp_id VARCHAR(20) UNIQUE;

-- The WhatsApp link comes from the phone, so another phone makes it point at somebody else.
CREATE FUNCTION esquecer_whatsapp() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    -- The answers kept against repeated deliveries quote the customer; only the identifiers are needed for that.
    UPDATE mensagem_processada SET resposta = '', envio_falhou = false
     WHERE canal = 'WHATSAPP' AND chat_id = CAST(OLD.whatsapp_id AS BIGINT);
    NEW.whatsapp_id := NULL;
    RETURN NEW;
END $$;

CREATE TRIGGER cliente_telefone_mudou BEFORE UPDATE OF telefone ON cliente
    FOR EACH ROW WHEN (OLD.telefone IS DISTINCT FROM NEW.telefone)
    EXECUTE FUNCTION esquecer_whatsapp();

-- Message identifiers are numbers on Telegram and text on WhatsApp.
ALTER TABLE mensagem_processada RENAME COLUMN update_id TO mensagem_id;
ALTER TABLE mensagem_processada ALTER COLUMN mensagem_id TYPE VARCHAR(255);
ALTER TABLE mensagem_processada
    ADD COLUMN canal VARCHAR(10) NOT NULL DEFAULT 'TELEGRAM' CHECK (canal IN ('TELEGRAM', 'WHATSAPP')),
    ADD COLUMN envio_falhou BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE mensagem_processada DROP CONSTRAINT mensagem_processada_pkey;
ALTER TABLE mensagem_processada ADD PRIMARY KEY (canal, chat_id, mensagem_id);

-- Identifier the channel gave to a message sent, to find it when the channel reports that it failed.
ALTER TABLE mensagem ADD COLUMN id_externo VARCHAR(255);
CREATE INDEX idx_mensagem_id_externo ON mensagem (canal, id_externo) WHERE id_externo IS NOT NULL;
