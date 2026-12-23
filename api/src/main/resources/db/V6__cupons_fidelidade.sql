-- Cupons de desconto (criados pelo master ou gerados pela fidelidade) e programa de fidelidade por salão.
CREATE TABLE cupom (
    id                 UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    salao_id           UUID         NOT NULL REFERENCES salao (id) ON DELETE CASCADE,
    codigo             VARCHAR(20)  NOT NULL,
    descricao          VARCHAR(120),
    tipo               VARCHAR(12)  NOT NULL CHECK (tipo IN ('PERCENTUAL', 'VALOR')),
    valor              INTEGER      NOT NULL CHECK (valor > 0),
    valido_de          DATE,
    valido_ate         DATE,
    limite_usos        INTEGER      CHECK (limite_usos > 0),
    limite_por_cliente INTEGER      CHECK (limite_por_cliente > 0),
    minimo_centavos    INTEGER      CHECK (minimo_centavos >= 0),
    categorias         TEXT[]       NOT NULL DEFAULT '{}',
    dias_semana        INTEGER[]    NOT NULL DEFAULT '{}',
    so_primeira_visita BOOLEAN      NOT NULL DEFAULT FALSE,
    cor                VARCHAR(12)  NOT NULL DEFAULT 'VINHO' CHECK (cor IN ('VINHO', 'CORAL', 'DOURADO', 'VERDE', 'AZUL', 'PRETO')),
    ativo              BOOLEAN      NOT NULL DEFAULT TRUE,
    origem             VARCHAR(12)  NOT NULL DEFAULT 'MANUAL' CHECK (origem IN ('MANUAL', 'FIDELIDADE')),
    cliente_id         UUID         REFERENCES cliente (id) ON DELETE CASCADE,
    criado_em          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (salao_id, codigo),
    CHECK (tipo <> 'PERCENTUAL' OR valor <= 100),
    CHECK (valido_ate IS NULL OR valido_de IS NULL OR valido_ate >= valido_de),
    CHECK (origem = 'MANUAL' OR cliente_id IS NOT NULL)
);
CREATE INDEX idx_cupom_cliente ON cupom (cliente_id) WHERE cliente_id IS NOT NULL;

-- preco_centavos passa a ser o valor cobrado (já com desconto); o desconto fica registrado à parte.
ALTER TABLE agendamento
    ADD COLUMN cupom_id          UUID    REFERENCES cupom (id) ON DELETE SET NULL,
    ADD COLUMN desconto_centavos INTEGER NOT NULL DEFAULT 0 CHECK (desconto_centavos >= 0);
CREATE INDEX idx_agendamento_cupom ON agendamento (cupom_id) WHERE cupom_id IS NOT NULL;

CREATE TABLE fidelidade (
    salao_id        UUID        PRIMARY KEY REFERENCES salao (id) ON DELETE CASCADE,
    ativo           BOOLEAN     NOT NULL DEFAULT FALSE,
    nome            VARCHAR(60) NOT NULL,
    visitas         INTEGER     NOT NULL CHECK (visitas BETWEEN 2 AND 50),
    tipo            VARCHAR(12) NOT NULL CHECK (tipo IN ('PERCENTUAL', 'VALOR')),
    valor           INTEGER     NOT NULL CHECK (valor > 0),
    validade_dias   INTEGER     NOT NULL CHECK (validade_dias BETWEEN 7 AND 365),
    minimo_centavos INTEGER     NOT NULL DEFAULT 0 CHECK (minimo_centavos >= 0),
    conta_desde     DATE        NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (tipo <> 'PERCENTUAL' OR valor <= 100)
);

CREATE TABLE fidelidade_premio (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    salao_id   UUID        NOT NULL REFERENCES salao (id) ON DELETE CASCADE,
    cliente_id UUID        NOT NULL REFERENCES cliente (id) ON DELETE CASCADE,
    cupom_id   UUID        NOT NULL REFERENCES cupom (id) ON DELETE CASCADE,
    criado_em  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_premio_cliente ON fidelidade_premio (cliente_id);
