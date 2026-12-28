-- Where the customer really is, so the technician does not go around looking for the address.
ALTER TABLE cliente
    ADD COLUMN latitude         DOUBLE PRECISION,
    ADD COLUMN longitude        DOUBLE PRECISION,
    ADD COLUMN ponto_referencia VARCHAR(200),
    ADD CONSTRAINT cliente_localizacao_check CHECK ((latitude IS NULL) = (longitude IS NULL));

-- A new address makes what was said about the old one wrong, whoever changes it.
CREATE FUNCTION esquecer_localizacao() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    NEW.latitude := NULL;
    NEW.longitude := NULL;
    NEW.ponto_referencia := NULL;
    RETURN NEW;
END $$;

CREATE TRIGGER cliente_endereco_mudou BEFORE UPDATE OF endereco ON cliente
    FOR EACH ROW WHEN (OLD.endereco IS DISTINCT FROM NEW.endereco)
    EXECUTE FUNCTION esquecer_localizacao();

ALTER TABLE instalacao DROP CONSTRAINT instalacao_etapa_check;

ALTER TABLE instalacao ADD CONSTRAINT instalacao_etapa_check CHECK (etapa IN (
    'NAO_INICIADA', 'AGUARDANDO_CONFIRMACAO', 'AGUARDANDO_NOVA_CONFIRMACAO', 'AGUARDANDO_DIA',
    'AGUARDANDO_DIA_NOVAMENTE', 'AGUARDANDO_TURNO', 'AGUARDANDO_TURNO_NOVAMENTE',
    'AGUARDANDO_MOTIVO_REAGENDAR', 'AGUARDANDO_MOTIVO', 'AGUARDANDO_LOCALIZACAO', 'AGUARDANDO_REFERENCIA',
    'FINALIZADA'
));

ALTER TABLE movimentacao DROP CONSTRAINT movimentacao_tipo_check;

ALTER TABLE movimentacao ADD CONSTRAINT movimentacao_tipo_check CHECK (tipo IN (
    'CADASTRO', 'CONVERSA_INICIADA', 'LINK_REABERTO', 'AGENDAMENTO_SELECIONADO', 'CONFIRMACAO',
    'PEDIDO_REAGENDAMENTO', 'DIA_INFORMADO', 'TURNO_INFORMADO', 'REAGENDAMENTO_CONCLUIDO',
    'MOTIVO_SOLICITADO', 'MOTIVO_REPETIDO', 'CANCELAMENTO', 'NAO_ENTENDIDO', 'ENCAMINHADO_ATENDENTE',
    'CONFIRMACAO_ENVIADA', 'LEMBRETE_ENVIADO', 'SEM_RESPOSTA',
    'LOCALIZACAO_RECEBIDA', 'REFERENCIA_RECEBIDA', 'LOCALIZACAO_DISPENSADA'
));
