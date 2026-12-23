-- Fotos (chave no bucket S3 privado elife-fotos) e bio curta do profissional.
ALTER TABLE membro
    ADD COLUMN foto_key VARCHAR(300),
    ADD COLUMN bio      VARCHAR(200);

ALTER TABLE cliente
    ADD COLUMN foto_key VARCHAR(300);
