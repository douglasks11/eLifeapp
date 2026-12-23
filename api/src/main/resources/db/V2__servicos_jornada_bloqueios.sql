-- Fase 2: serviços por profissional, jornada semanal, folgas/bloqueios e regras de antecedência.
-- Datas e horas da agenda são guardadas no horário local do salão (coluna salao.fuso).

ALTER TABLE salao
    ADD COLUMN fuso                    VARCHAR(40) NOT NULL DEFAULT 'America/Sao_Paulo',
    ADD COLUMN antecedencia_min_horas  INT         NOT NULL DEFAULT 2,
    ADD COLUMN antecedencia_max_dias   INT         NOT NULL DEFAULT 60,
    ADD CONSTRAINT chk_salao_antecedencia CHECK (antecedencia_min_horas BETWEEN 0 AND 168
                                                 AND antecedencia_max_dias BETWEEN 1 AND 365);

CREATE TABLE servico (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    salao_id        UUID         NOT NULL REFERENCES salao (id) ON DELETE CASCADE,
    membro_id       UUID         NOT NULL REFERENCES membro (id) ON DELETE CASCADE,
    nome            VARCHAR(80)  NOT NULL,
    categoria       VARCHAR(20)  NOT NULL DEFAULT 'OUTRO',
    descricao       VARCHAR(255),
    duracao_min     INT          NOT NULL,
    intervalo_min   INT          NOT NULL DEFAULT 0,
    preco_centavos  INT          NOT NULL DEFAULT 0,
    ativo           BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_servico_duracao CHECK (duracao_min BETWEEN 5 AND 600),
    CONSTRAINT chk_servico_intervalo CHECK (intervalo_min BETWEEN 0 AND 120),
    CONSTRAINT chk_servico_preco CHECK (preco_centavos >= 0),
    CONSTRAINT chk_servico_categoria CHECK (categoria IN
        ('CORTE', 'BARBA', 'COLORACAO', 'QUIMICA', 'TRATAMENTO', 'PENTEADO', 'UNHAS', 'ESTETICA', 'OUTRO'))
);

CREATE INDEX ix_servico_membro ON servico (membro_id, nome);

-- Faixas de trabalho por dia da semana (1 = segunda ... 7 = domingo, ISO).
-- Pausa = vão entre duas faixas do mesmo dia.
CREATE TABLE jornada_intervalo (
    id          UUID      PRIMARY KEY DEFAULT gen_random_uuid(),
    membro_id   UUID      NOT NULL REFERENCES membro (id) ON DELETE CASCADE,
    dia_semana  SMALLINT  NOT NULL,
    inicio      TIME      NOT NULL,
    fim         TIME      NOT NULL,
    CONSTRAINT chk_jornada_dia CHECK (dia_semana BETWEEN 1 AND 7),
    CONSTRAINT chk_jornada_faixa CHECK (inicio < fim)
);

CREATE INDEX ix_jornada_membro ON jornada_intervalo (membro_id, dia_semana, inicio);

CREATE TABLE bloqueio (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    membro_id       UUID         NOT NULL REFERENCES membro (id) ON DELETE CASCADE,
    tipo            VARCHAR(12)  NOT NULL DEFAULT 'OUTRO',
    inicio          TIMESTAMP    NOT NULL,
    fim             TIMESTAMP    NOT NULL,
    motivo          VARCHAR(160),
    criado_por_sub  VARCHAR(128) NOT NULL,
    criado_em       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_bloqueio_faixa CHECK (inicio < fim),
    CONSTRAINT chk_bloqueio_tipo CHECK (tipo IN ('FOLGA', 'FERIAS', 'CURSO', 'OUTRO'))
);

CREATE INDEX ix_bloqueio_membro ON bloqueio (membro_id, inicio);
