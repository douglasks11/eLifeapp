-- Fase 1: salão, equipe (master + até 2 profissionais), convites e clientes.
-- Identidade fica no provedor (demo agora, Casdoor depois): aqui guardamos só o sub.

CREATE TABLE salao (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    nome           VARCHAR(120) NOT NULL,
    slug           VARCHAR(80)  NOT NULL UNIQUE,
    publico        VARCHAR(16)  NOT NULL DEFAULT 'UNISSEX',
    telefone       VARCHAR(20),
    endereco       VARCHAR(255),
    cidade         VARCHAR(80),
    uf             CHAR(2),
    demo           BOOLEAN      NOT NULL DEFAULT FALSE,
    criado_em      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    atualizado_em  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_salao_publico CHECK (publico IN ('FEMININO', 'MASCULINO', 'UNISSEX'))
);

CREATE TABLE membro (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    salao_id     UUID         NOT NULL REFERENCES salao (id) ON DELETE CASCADE,
    usuario_sub  VARCHAR(128) NOT NULL,
    nome         VARCHAR(120) NOT NULL,
    email        VARCHAR(160),
    papel        VARCHAR(16)  NOT NULL,
    -- O master também pode atender (ter agenda própria) sem ocupar vaga de profissional.
    atende       BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_membro_papel CHECK (papel IN ('MASTER', 'PROFISSIONAL')),
    -- MVP: cada usuário pertence a um único salão.
    CONSTRAINT ux_membro_usuario UNIQUE (usuario_sub)
);

CREATE INDEX ix_membro_salao ON membro (salao_id);
CREATE UNIQUE INDEX ux_membro_um_master ON membro (salao_id) WHERE papel = 'MASTER';

CREATE TABLE convite (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    salao_id        UUID         NOT NULL REFERENCES salao (id) ON DELETE CASCADE,
    nome            VARCHAR(120) NOT NULL,
    email           VARCHAR(160) NOT NULL,
    token           VARCHAR(64)  NOT NULL UNIQUE,
    status          VARCHAR(16)  NOT NULL DEFAULT 'PENDENTE',
    criado_por_sub  VARCHAR(128) NOT NULL,
    criado_em       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    expira_em       TIMESTAMPTZ  NOT NULL,
    aceito_por_sub  VARCHAR(128),
    aceito_em       TIMESTAMPTZ,
    CONSTRAINT chk_convite_status CHECK (status IN ('PENDENTE', 'ACEITO', 'CANCELADO'))
);

CREATE INDEX ix_convite_salao ON convite (salao_id, status);

CREATE TABLE cliente (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    salao_id     UUID         NOT NULL REFERENCES salao (id) ON DELETE CASCADE,
    nome         VARCHAR(120) NOT NULL,
    telefone     VARCHAR(20),
    email        VARCHAR(160),
    usuario_sub  VARCHAR(128),
    observacoes  TEXT,
    criado_em    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX ix_cliente_salao ON cliente (salao_id, nome);
