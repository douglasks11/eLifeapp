-- Aparência da página pública: capa atrás do nome do salão e plano de fundo da escolha de serviços.
ALTER TABLE salao
    ADD COLUMN capa_key  VARCHAR(300),
    ADD COLUMN fundo     VARCHAR(12) NOT NULL DEFAULT 'PADRAO',
    ADD COLUMN fundo_key VARCHAR(300),
    ADD CONSTRAINT chk_salao_fundo CHECK (fundo IN ('PADRAO', 'ROSE', 'AREIA', 'MENTA', 'CEU', 'LAVANDA', 'GRAFITE', 'FOTO')),
    ADD CONSTRAINT chk_salao_fundo_foto CHECK (fundo <> 'FOTO' OR fundo_key IS NOT NULL);

-- Contas que já entraram no app. A senha e o login continuam no Casdoor; aqui fica quem é e o que pode.
-- sistema_admin (SYSTEM_ADMIN) só é ligado por deploy/admin.sh, nunca por tela nem por e-mail do token.
CREATE TABLE usuario (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_sub    VARCHAR(128) NOT NULL UNIQUE,
    nome           VARCHAR(255),
    email          VARCHAR(255),
    sistema_admin  BOOLEAN      NOT NULL DEFAULT FALSE,
    criado_em      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    ultimo_acesso  TIMESTAMPTZ,
    -- Conta excluída: os dados saem e só o sub fica, para o mesmo login não entrar de novo.
    excluido_em    TIMESTAMPTZ,
    CONSTRAINT chk_usuario_excluido CHECK (excluido_em IS NULL OR (nome IS NULL AND email IS NULL AND NOT sistema_admin))
);

INSERT INTO usuario (usuario_sub, nome, email, criado_em)
SELECT DISTINCT ON (sub) sub, nome, email, criado_em FROM (
    SELECT usuario_sub AS sub, nome, email, criado_em, 0 AS ordem FROM membro
    UNION ALL
    SELECT usuario_sub, nome, email, criado_em, 1 FROM cliente WHERE usuario_sub IS NOT NULL
) x ORDER BY sub, ordem, criado_em;
