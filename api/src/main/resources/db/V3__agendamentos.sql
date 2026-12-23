-- Fase 3: agendamentos.
-- A restrição de exclusão impede, no próprio banco, dois agendamentos ativos sobrepostos
-- para o mesmo profissional (vale mesmo com duas pessoas agendando ao mesmo tempo).
-- "Encaixe" é a exceção consciente feita pela equipe no painel.

CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE agendamento (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    salao_id         UUID         NOT NULL REFERENCES salao (id) ON DELETE CASCADE,
    membro_id        UUID         NOT NULL REFERENCES membro (id) ON DELETE CASCADE,
    cliente_id       UUID         NOT NULL REFERENCES cliente (id) ON DELETE CASCADE,
    servico_id       UUID         NOT NULL REFERENCES servico (id),
    -- Cópia do serviço no momento do agendamento (preço e duração podem mudar depois).
    servico_nome     VARCHAR(80)  NOT NULL,
    duracao_min      INT          NOT NULL,
    preco_centavos   INT          NOT NULL,
    -- Horário local do salão. fim = fim do atendimento; fim_ocupado = fim + intervalo de limpeza.
    inicio           TIMESTAMP    NOT NULL,
    fim              TIMESTAMP    NOT NULL,
    fim_ocupado      TIMESTAMP    NOT NULL,
    status           VARCHAR(12)  NOT NULL DEFAULT 'AGENDADO',
    origem           VARCHAR(8)   NOT NULL DEFAULT 'PAINEL',
    encaixe          BOOLEAN      NOT NULL DEFAULT FALSE,
    observacoes      VARCHAR(500),
    -- Link para o cliente ver/cancelar sem login (Fase 4).
    token_cliente    VARCHAR(48)  NOT NULL UNIQUE,
    criado_por_sub   VARCHAR(128),
    criado_em        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    atualizado_em    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_agendamento_faixa CHECK (inicio < fim AND fim <= fim_ocupado),
    CONSTRAINT chk_agendamento_status CHECK (status IN ('AGENDADO', 'CONFIRMADO', 'CONCLUIDO', 'CANCELADO', 'FALTOU')),
    CONSTRAINT chk_agendamento_origem CHECK (origem IN ('PAINEL', 'LINK')),
    CONSTRAINT ex_agendamento_sem_conflito EXCLUDE USING gist (
        membro_id WITH =,
        tsrange(inicio, fim_ocupado) WITH &&
    ) WHERE (status IN ('AGENDADO', 'CONFIRMADO') AND NOT encaixe)
);

CREATE INDEX ix_agendamento_salao_inicio ON agendamento (salao_id, inicio);
CREATE INDEX ix_agendamento_membro_inicio ON agendamento (membro_id, inicio);
CREATE INDEX ix_agendamento_cliente ON agendamento (cliente_id);
