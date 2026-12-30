-- Once a person is talking, the bot stops answering that customer.
ALTER TABLE instalacao ADD COLUMN atendente_respondeu_em TIMESTAMPTZ;
