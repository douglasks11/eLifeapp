-- Fase CRM: ficha do cliente, anotações, retorno por serviço e autorização de mensagens.

ALTER TABLE cliente
    ADD COLUMN data_nascimento          DATE,
    ADD COLUMN etiquetas                TEXT[]      NOT NULL DEFAULT '{}',
    ADD COLUMN como_conheceu            VARCHAR(16),
    -- Autorização para lembretes e novidades pelo WhatsApp (opt-in, LGPD).
    ADD COLUMN aceita_mensagens         BOOLEAN     NOT NULL DEFAULT FALSE,
    -- Alergias e restrições: dado sensível (saúde), só guardado com consentimento registrado.
    ADD COLUMN cuidados                 VARCHAR(500),
    ADD COLUMN cuidados_consentido_em   TIMESTAMPTZ,
    ADD CONSTRAINT chk_cliente_como_conheceu CHECK (como_conheceu IN ('INSTAGRAM', 'INDICACAO', 'GOOGLE', 'WHATSAPP', 'PASSANTE', 'OUTRO')),
    ADD CONSTRAINT chk_cliente_cuidados_consentimento CHECK (cuidados IS NULL OR cuidados_consentido_em IS NOT NULL);

CREATE TABLE cliente_nota (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    salao_id    UUID         NOT NULL REFERENCES salao (id) ON DELETE CASCADE,
    cliente_id  UUID         NOT NULL REFERENCES cliente (id) ON DELETE CASCADE,
    autor_sub   VARCHAR(255) NOT NULL,
    autor_nome  VARCHAR(120) NOT NULL,
    texto       VARCHAR(1000) NOT NULL,
    criado_em   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_cliente_nota_cliente ON cliente_nota (cliente_id, criado_em DESC);

-- Em quantos dias o cliente costuma voltar para repetir o serviço (opcional).
ALTER TABLE servico
    ADD COLUMN retorno_dias INTEGER,
    ADD CONSTRAINT chk_servico_retorno CHECK (retorno_dias IS NULL OR retorno_dias BETWEEN 1 AND 365);

CREATE INDEX idx_agendamento_cliente ON agendamento (cliente_id, inicio DESC);
