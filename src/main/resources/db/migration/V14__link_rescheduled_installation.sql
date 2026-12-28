-- A reschedule creates a new installation; this points back to the one it replaces.
ALTER TABLE instalacao
    ADD COLUMN reagendada_de BIGINT UNIQUE REFERENCES instalacao (id) ON DELETE SET NULL;
