package br.com.elife.constants;

/** Todas as queries SQL da API ficam aqui, agrupadas por feature. */
public final class Querys {

    private Querys() {
    }

    // =================================================================
    // Salão
    // =================================================================
    private static final String SALAO_COLS =
            "id, nome, slug, publico, telefone, endereco, cidade, uf, demo, fuso, antecedencia_min_horas, " +
            "antecedencia_max_dias, capa_key, fundo, fundo_key, criado_em, atualizado_em";

    public static final String QUERY_SALAO_POR_ID =
            "SELECT " + SALAO_COLS + " FROM salao WHERE id = ?";

    public static final String QUERY_SALAO_POR_ID_LOCK =
            "SELECT " + SALAO_COLS + " FROM salao WHERE id = ? FOR UPDATE";

    public static final String QUERY_SALAO_SLUG_EXISTE =
            "SELECT 1 FROM salao WHERE slug = ?";

    public static final String QUERY_SALAO_INSERT =
            "INSERT INTO salao (nome, slug, publico, telefone, endereco, cidade, uf, demo) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING " + SALAO_COLS;

    public static final String QUERY_SALAO_UPDATE =
            "UPDATE salao SET nome = ?, publico = ?, telefone = ?, endereco = ?, cidade = ?, uf = ?, " +
            "atualizado_em = NOW() WHERE id = ? RETURNING " + SALAO_COLS;

    public static final String QUERY_SALAO_UPDATE_REGRAS =
            "UPDATE salao SET antecedencia_min_horas = ?, antecedencia_max_dias = ?, atualizado_em = NOW() " +
            "WHERE id = ? RETURNING " + SALAO_COLS;

    public static final String QUERY_SALAO_UPDATE_APARENCIA =
            "UPDATE salao SET capa_key = ?, fundo = ?, fundo_key = ?, atualizado_em = NOW() WHERE id = ? RETURNING " + SALAO_COLS;

    public static final String QUERY_SALAO_POR_SLUG =
            "SELECT " + SALAO_COLS + " FROM salao WHERE slug = ?";

    /** Apaga o salão demo e os salões criados por contas demo (cascade leva equipe, convites e clientes). */
    public static final String QUERY_SALAO_DELETE_DEMO =
            "DELETE FROM salao WHERE demo = TRUE OR id IN " +
            "(SELECT salao_id FROM membro WHERE usuario_sub LIKE 'demo-%' AND papel = 'MASTER')";

    public static final String QUERY_SALAO_DEMO_EXISTE =
            "SELECT 1 FROM salao WHERE demo = TRUE";

    // =================================================================
    // Membro (equipe)
    // =================================================================
    private static final String MEMBRO_COLS =
            "id, salao_id, usuario_sub, nome, email, papel, atende, criado_em, foto_key, bio";

    public static final String QUERY_MEMBRO_POR_SUB =
            "SELECT " + MEMBRO_COLS + " FROM membro WHERE usuario_sub = ?";

    public static final String QUERY_MEMBRO_POR_ID_E_SALAO =
            "SELECT " + MEMBRO_COLS + " FROM membro WHERE id = ? AND salao_id = ?";

    public static final String QUERY_MEMBRO_LISTA_SALAO =
            "SELECT " + MEMBRO_COLS + " FROM membro WHERE salao_id = ? " +
            "ORDER BY CASE papel WHEN 'MASTER' THEN 0 ELSE 1 END, nome";

    public static final String QUERY_MEMBRO_CONTA_PROFISSIONAIS =
            "SELECT COUNT(*) FROM membro WHERE salao_id = ? AND papel = 'PROFISSIONAL'";

    public static final String QUERY_MEMBRO_INSERT =
            "INSERT INTO membro (salao_id, usuario_sub, nome, email, papel, atende) " +
            "VALUES (?, ?, ?, ?, ?, ?) RETURNING " + MEMBRO_COLS;

    public static final String QUERY_MEMBRO_UPDATE_ATENDE =
            "UPDATE membro SET atende = ? WHERE id = ? AND salao_id = ? RETURNING " + MEMBRO_COLS;

    public static final String QUERY_MEMBRO_DELETE =
            "DELETE FROM membro WHERE id = ? AND salao_id = ? AND papel = 'PROFISSIONAL'";

    // =================================================================
    // Convite
    // =================================================================
    private static final String CONVITE_COLS =
            "id, salao_id, nome, email, token, status, criado_por_sub, criado_em, expira_em, aceito_por_sub, aceito_em";

    public static final String QUERY_CONVITE_POR_TOKEN =
            "SELECT " + CONVITE_COLS + " FROM convite WHERE token = ?";

    public static final String QUERY_CONVITE_POR_TOKEN_LOCK =
            "SELECT " + CONVITE_COLS + " FROM convite WHERE token = ? FOR UPDATE";

    public static final String QUERY_CONVITE_PENDENTES_SALAO =
            "SELECT " + CONVITE_COLS + " FROM convite " +
            "WHERE salao_id = ? AND status = 'PENDENTE' AND expira_em > NOW() ORDER BY criado_em";

    public static final String QUERY_CONVITE_CONTA_PENDENTES =
            "SELECT COUNT(*) FROM convite WHERE salao_id = ? AND status = 'PENDENTE' AND expira_em > NOW()";

    public static final String QUERY_CONVITE_INSERT =
            "INSERT INTO convite (salao_id, nome, email, token, criado_por_sub, expira_em) " +
            "VALUES (?, ?, ?, ?, ?, ?) RETURNING " + CONVITE_COLS;

    public static final String QUERY_CONVITE_ACEITAR =
            "UPDATE convite SET status = 'ACEITO', aceito_por_sub = ?, aceito_em = NOW() WHERE id = ?";

    public static final String QUERY_CONVITE_CANCELAR =
            "UPDATE convite SET status = 'CANCELADO' WHERE id = ? AND salao_id = ? AND status = 'PENDENTE'";

    // =================================================================
    // Cliente
    // =================================================================
    private static final String CLIENTE_COLS =
            "id, salao_id, nome, telefone, email, usuario_sub, observacoes, criado_em, " +
            "data_nascimento, etiquetas, como_conheceu, aceita_mensagens, cuidados, cuidados_consentido_em";

    public static final String QUERY_CLIENTE_LISTA_SALAO =
            "SELECT " + CLIENTE_COLS + " FROM cliente WHERE salao_id = ? ORDER BY nome";

    public static final String QUERY_CLIENTE_POR_TELEFONE =
            "SELECT " + CLIENTE_COLS + " FROM cliente WHERE salao_id = ? AND regexp_replace(telefone, '\\D', '', 'g') = ? " +
            "ORDER BY criado_em";

    public static final String QUERY_CLIENTE_POR_USUARIO =
            "SELECT " + CLIENTE_COLS + " FROM cliente WHERE salao_id = ? AND usuario_sub = ? ORDER BY criado_em LIMIT 1";

    public static final String QUERY_CLIENTE_INSERT =
            "INSERT INTO cliente (salao_id, nome, telefone, email, usuario_sub, observacoes, aceita_mensagens) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING " + CLIENTE_COLS;

    // =================================================================
    // Serviço (Fase 2)
    // =================================================================
    private static final String SERVICO_COLS =
            "id, salao_id, membro_id, nome, categoria, descricao, duracao_min, intervalo_min, preco_centavos, ativo, retorno_dias";

    public static final String QUERY_SERVICO_LISTA_MEMBRO =
            "SELECT " + SERVICO_COLS + " FROM servico WHERE membro_id = ? ORDER BY ativo DESC, nome";

    public static final String QUERY_SERVICO_LISTA_SALAO =
            "SELECT " + SERVICO_COLS + " FROM servico WHERE salao_id = ? ORDER BY nome";

    public static final String QUERY_SERVICO_POR_ID =
            "SELECT " + SERVICO_COLS + " FROM servico WHERE id = ? AND salao_id = ?";

    public static final String QUERY_SERVICO_INSERT =
            "INSERT INTO servico (salao_id, membro_id, nome, categoria, descricao, duracao_min, intervalo_min, preco_centavos, ativo, retorno_dias) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING " + SERVICO_COLS;

    public static final String QUERY_SERVICO_UPDATE =
            "UPDATE servico SET nome = ?, categoria = ?, descricao = ?, duracao_min = ?, intervalo_min = ?, " +
            "preco_centavos = ?, ativo = ?, retorno_dias = ? WHERE id = ? AND salao_id = ? RETURNING " + SERVICO_COLS;

    public static final String QUERY_SERVICO_DELETE =
            "DELETE FROM servico WHERE id = ? AND salao_id = ?";

    // =================================================================
    // Jornada (Fase 2)
    // =================================================================
    private static final String JORNADA_COLS = "id, membro_id, dia_semana, inicio, fim";

    public static final String QUERY_JORNADA_LISTA_MEMBRO =
            "SELECT " + JORNADA_COLS + " FROM jornada_intervalo WHERE membro_id = ? ORDER BY dia_semana, inicio";

    public static final String QUERY_JORNADA_LISTA_SALAO =
            "SELECT j.id, j.membro_id, j.dia_semana, j.inicio, j.fim FROM jornada_intervalo j " +
            "JOIN membro m ON m.id = j.membro_id WHERE m.salao_id = ? ORDER BY j.dia_semana, j.inicio";

    public static final String QUERY_JORNADA_DELETE_MEMBRO =
            "DELETE FROM jornada_intervalo WHERE membro_id = ?";

    public static final String QUERY_JORNADA_INSERT =
            "INSERT INTO jornada_intervalo (membro_id, dia_semana, inicio, fim) VALUES (?, ?, ?, ?)";

    // =================================================================
    // Bloqueio (Fase 2)
    // =================================================================
    private static final String BLOQUEIO_COLS = "id, membro_id, tipo, inicio, fim, motivo, criado_por_sub";

    /** Bloqueios do membro que tocam a janela [de, ate). */
    public static final String QUERY_BLOQUEIO_LISTA_MEMBRO_JANELA =
            "SELECT " + BLOQUEIO_COLS + " FROM bloqueio WHERE membro_id = ? AND fim > ? AND inicio < ? ORDER BY inicio";

    public static final String QUERY_BLOQUEIO_LISTA_SALAO_JANELA =
            "SELECT b.id, b.membro_id, b.tipo, b.inicio, b.fim, b.motivo, b.criado_por_sub FROM bloqueio b " +
            "JOIN membro m ON m.id = b.membro_id WHERE m.salao_id = ? AND b.fim > ? AND b.inicio < ? ORDER BY b.inicio";

    public static final String QUERY_BLOQUEIO_POR_ID =
            "SELECT " + BLOQUEIO_COLS + " FROM bloqueio WHERE id = ?";

    public static final String QUERY_BLOQUEIO_INSERT =
            "INSERT INTO bloqueio (membro_id, tipo, inicio, fim, motivo, criado_por_sub) " +
            "VALUES (?, ?, ?, ?, ?, ?) RETURNING " + BLOQUEIO_COLS;

    public static final String QUERY_BLOQUEIO_DELETE =
            "DELETE FROM bloqueio WHERE id = ?";

    // =================================================================
    // Agendamento (Fase 3)
    // =================================================================
    private static final String AGENDAMENTO_COLS =
            "a.id, a.salao_id, a.membro_id, a.cliente_id, a.servico_id, a.servico_nome, a.duracao_min, a.preco_centavos, " +
            "a.inicio, a.fim, a.fim_ocupado, a.status, a.origem, a.encaixe, a.observacoes, a.token_cliente, a.criado_por_sub, " +
            "a.cupom_id, a.desconto_centavos, cu.codigo AS cupom_codigo, " +
            "m.nome AS membro_nome, c.nome AS cliente_nome, c.telefone AS cliente_telefone";

    private static final String AGENDAMENTO_FROM =
            " FROM agendamento a JOIN membro m ON m.id = a.membro_id JOIN cliente c ON c.id = a.cliente_id " +
            "LEFT JOIN cupom cu ON cu.id = a.cupom_id ";

    public static final String QUERY_AGENDAMENTO_POR_ID =
            "SELECT " + AGENDAMENTO_COLS + AGENDAMENTO_FROM + "WHERE a.id = ? AND a.salao_id = ?";

    public static final String QUERY_AGENDAMENTO_POR_TOKEN =
            "SELECT " + AGENDAMENTO_COLS + AGENDAMENTO_FROM + "WHERE a.token_cliente = ?";

    /** Agendamentos do salão que começam na janela [de, ate). */
    public static final String QUERY_AGENDAMENTO_JANELA_SALAO =
            "SELECT " + AGENDAMENTO_COLS + AGENDAMENTO_FROM +
            "WHERE a.salao_id = ? AND a.inicio < ? AND a.fim_ocupado > ? ORDER BY a.inicio";

    /** Só o que a própria conta marcou pelo link: a ficha é achada pelo telefone, que ninguém confere. */
    public static final String QUERY_AGENDAMENTO_DO_USUARIO =
            "SELECT " + AGENDAMENTO_COLS + AGENDAMENTO_FROM +
            "WHERE a.criado_por_sub = ? AND a.origem = 'LINK' ORDER BY a.inicio DESC LIMIT 50";

    /** Períodos ocupados (agendamentos ativos) do profissional que cruzam [de, ate). */
    public static final String QUERY_AGENDAMENTO_OCUPADOS_MEMBRO =
            "SELECT inicio, fim_ocupado FROM agendamento " +
            "WHERE membro_id = ? AND status IN ('AGENDADO', 'CONFIRMADO') AND inicio < ? AND fim_ocupado > ? " +
            "AND (CAST(? AS uuid) IS NULL OR id <> CAST(? AS uuid))";

    public static final String QUERY_AGENDAMENTO_INSERT =
            "INSERT INTO agendamento (salao_id, membro_id, cliente_id, servico_id, servico_nome, duracao_min, preco_centavos, " +
            "inicio, fim, fim_ocupado, origem, encaixe, observacoes, token_cliente, criado_por_sub, cupom_id, desconto_centavos) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";

    public static final String QUERY_AGENDAMENTO_UPDATE_HORARIO =
            "UPDATE agendamento SET membro_id = ?, inicio = ?, fim = ?, fim_ocupado = ?, encaixe = ?, atualizado_em = NOW() " +
            "WHERE id = ? AND salao_id = ?";

    public static final String QUERY_AGENDAMENTO_UPDATE_STATUS =
            "UPDATE agendamento SET status = ?, atualizado_em = NOW() WHERE id = ? AND salao_id = ?";

    public static final String QUERY_AGENDAMENTO_CONTA_FUTUROS_MEMBRO =
            "SELECT COUNT(*) FROM agendamento WHERE membro_id = ? AND status IN ('AGENDADO', 'CONFIRMADO') AND inicio >= ?";

    public static final String QUERY_CLIENTE_POR_ID =
            "SELECT " + CLIENTE_COLS + " FROM cliente WHERE id = ? AND salao_id = ?";

    // =================================================================
    // CRM
    // =================================================================
    public static final String QUERY_CLIENTE_UPDATE_FICHA =
            "UPDATE cliente SET nome = ?, telefone = ?, email = ?, observacoes = ?, data_nascimento = ?, etiquetas = ?, " +
            "como_conheceu = ?, aceita_mensagens = ?, cuidados = ?, " +
            "cuidados_consentido_em = CASE WHEN CAST(? AS varchar) IS NULL THEN NULL ELSE COALESCE(cuidados_consentido_em, NOW()) END " +
            "WHERE id = ? AND salao_id = ? RETURNING " + CLIENTE_COLS;

    public static final String QUERY_CLIENTE_ACEITA_MENSAGENS =
            "UPDATE cliente SET aceita_mensagens = TRUE WHERE id = ?";

    /**
     * Uma linha por cliente com os números do relacionamento. Parâmetros: agora (horário local do salão), salao_id.
     * Visitas e gasto contam só atendimentos concluídos.
     */
    public static final String QUERY_CRM_RESUMOS =
            "SELECT c." + CLIENTE_COLS.replace(", ", ", c.") + ", " +
            "  (SELECT u.foto_key FROM usuario u WHERE u.usuario_sub = c.usuario_sub AND u.excluido_em IS NULL) AS foto_key, " +
            "  COUNT(a.id) FILTER (WHERE a.status = 'CONCLUIDO') AS visitas, " +
            "  COALESCE(SUM(a.preco_centavos) FILTER (WHERE a.status = 'CONCLUIDO'), 0) AS gasto, " +
            "  MIN(a.inicio) FILTER (WHERE a.status = 'CONCLUIDO') AS primeira_visita, " +
            "  MAX(a.inicio) FILTER (WHERE a.status = 'CONCLUIDO') AS ultima_visita, " +
            "  MIN(a.inicio) FILTER (WHERE a.status IN ('AGENDADO', 'CONFIRMADO') AND a.inicio >= x.agora) AS proximo, " +
            "  COUNT(a.id) FILTER (WHERE a.status = 'FALTOU') AS faltas, " +
            "  MODE() WITHIN GROUP (ORDER BY m.nome) FILTER (WHERE a.status = 'CONCLUIDO') AS profissional_preferido " +
            "FROM cliente c CROSS JOIN (SELECT CAST(? AS timestamp) AS agora) x " +
            "LEFT JOIN agendamento a ON a.cliente_id = c.id " +
            "LEFT JOIN membro m ON m.id = a.membro_id " +
            "WHERE c.salao_id = ? GROUP BY c.id ORDER BY c.nome";

    /** Último atendimento concluído de cada cliente cujo serviço tem retorno definido. */
    public static final String QUERY_CRM_RETORNOS =
            "SELECT DISTINCT ON (a.cliente_id) a.cliente_id, a.servico_nome, a.inicio, s.retorno_dias " +
            "FROM agendamento a JOIN servico s ON s.id = a.servico_id " +
            "WHERE a.salao_id = ? AND a.status = 'CONCLUIDO' AND s.retorno_dias IS NOT NULL " +
            "ORDER BY a.cliente_id, a.inicio DESC";

    public static final String QUERY_CRM_HISTORICO_CLIENTE =
            "SELECT a.id, a.inicio, a.servico_nome, a.preco_centavos, a.status, a.origem, m.nome AS membro_nome " +
            "FROM agendamento a JOIN membro m ON m.id = a.membro_id " +
            "WHERE a.cliente_id = ? AND a.salao_id = ? ORDER BY a.inicio DESC LIMIT 100";

    private static final String NOTA_COLS = "id, salao_id, cliente_id, autor_sub, autor_nome, texto, criado_em";

    public static final String QUERY_NOTA_LISTA_CLIENTE =
            "SELECT " + NOTA_COLS + " FROM cliente_nota WHERE cliente_id = ? AND salao_id = ? ORDER BY criado_em DESC";

    public static final String QUERY_NOTA_POR_ID =
            "SELECT " + NOTA_COLS + " FROM cliente_nota WHERE id = ? AND salao_id = ?";

    public static final String QUERY_NOTA_INSERT =
            "INSERT INTO cliente_nota (salao_id, cliente_id, autor_sub, autor_nome, texto) VALUES (?, ?, ?, ?, ?) RETURNING " + NOTA_COLS;

    public static final String QUERY_NOTA_DELETE =
            "DELETE FROM cliente_nota WHERE id = ? AND salao_id = ?";

    // Seed do demo: campos de CRM do cliente (direto na conexão da transação do seed).
    public static final String QUERY_DEMO_CLIENTE_CRM =
            "UPDATE cliente SET data_nascimento = ?, etiquetas = ?, como_conheceu = ?, aceita_mensagens = ?, " +
            "cuidados = ?, cuidados_consentido_em = CASE WHEN CAST(? AS varchar) IS NULL THEN NULL ELSE NOW() END WHERE id = ?";

    // =================================================================
    // Fotos e perfil
    // =================================================================
    public static final String QUERY_MEMBRO_UPDATE_FOTO = "UPDATE membro SET foto_key = ? WHERE id = ?";

    public static final String QUERY_MEMBRO_UPDATE_BIO = "UPDATE membro SET bio = ? WHERE id = ?";

    public static final String QUERY_USUARIO_UPDATE_FOTO = "UPDATE usuario SET foto_key = ? WHERE id = ? AND excluido_em IS NULL";


    // =================================================================
    // Cupons e fidelidade
    // =================================================================
    private static final String CUPOM_COLS =
            "cu.id, cu.salao_id, cu.codigo, cu.descricao, cu.tipo, cu.valor, cu.valido_de, cu.valido_ate, cu.limite_usos, " +
            "cu.limite_por_cliente, cu.minimo_centavos, cu.categorias, cu.dias_semana, cu.so_primeira_visita, cu.cor, cu.ativo, " +
            "cu.origem, cu.cliente_id, cu.criado_em";

    /** Usos = agendamentos não cancelados com o cupom. */
    private static final String CUPOM_STATS =
            ", (SELECT COUNT(*) FROM agendamento a WHERE a.cupom_id = cu.id AND a.status <> 'CANCELADO') AS usos" +
            ", (SELECT COALESCE(SUM(a.desconto_centavos), 0) FROM agendamento a WHERE a.cupom_id = cu.id AND a.status <> 'CANCELADO') AS desconto_total";

    public static final String QUERY_CUPOM_LISTA =
            "SELECT " + CUPOM_COLS + CUPOM_STATS + " FROM cupom cu WHERE cu.salao_id = ? AND cu.origem = 'MANUAL' ORDER BY cu.ativo DESC, cu.criado_em DESC";

    public static final String QUERY_CUPOM_POR_ID =
            "SELECT " + CUPOM_COLS + CUPOM_STATS + " FROM cupom cu WHERE cu.id = ? AND cu.salao_id = ?";

    public static final String QUERY_CUPOM_POR_CODIGO =
            "SELECT " + CUPOM_COLS + CUPOM_STATS + " FROM cupom cu WHERE cu.salao_id = ? AND cu.codigo = ?";

    public static final String QUERY_CUPOM_DO_CLIENTE =
            "SELECT " + CUPOM_COLS + CUPOM_STATS + " FROM cupom cu WHERE cu.cliente_id = ? ORDER BY cu.criado_em DESC";

    public static final String QUERY_CUPOM_INSERT =
            "INSERT INTO cupom (salao_id, codigo, descricao, tipo, valor, valido_de, valido_ate, limite_usos, limite_por_cliente, " +
            "minimo_centavos, categorias, dias_semana, so_primeira_visita, cor, ativo, origem, cliente_id) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id";

    public static final String QUERY_CUPOM_UPDATE =
            "UPDATE cupom SET codigo = ?, descricao = ?, tipo = ?, valor = ?, valido_de = ?, valido_ate = ?, limite_usos = ?, " +
            "limite_por_cliente = ?, minimo_centavos = ?, categorias = ?, dias_semana = ?, so_primeira_visita = ?, cor = ?, ativo = ? " +
            "WHERE id = ? AND salao_id = ? AND origem = 'MANUAL'";

    public static final String QUERY_CUPOM_DELETE =
            "DELETE FROM cupom WHERE id = ? AND salao_id = ? AND origem = 'MANUAL'";

    public static final String QUERY_CUPOM_USOS_CLIENTE =
            "SELECT COUNT(*) FROM agendamento WHERE cupom_id = ? AND cliente_id = ? AND status <> 'CANCELADO'";

    /** Cliente já tem algum agendamento (não cancelado) no salão? */
    public static final String QUERY_CLIENTE_JA_VEIO =
            "SELECT COUNT(*) FROM agendamento WHERE cliente_id = ? AND status <> 'CANCELADO'";

    public static final String QUERY_FIDELIDADE_POR_SALAO =
            "SELECT salao_id, ativo, nome, visitas, tipo, valor, validade_dias, minimo_centavos, conta_desde FROM fidelidade WHERE salao_id = ?";

    public static final String QUERY_FIDELIDADE_SALVAR =
            "INSERT INTO fidelidade (salao_id, ativo, nome, visitas, tipo, valor, validade_dias, minimo_centavos, conta_desde) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (salao_id) DO UPDATE SET ativo = EXCLUDED.ativo, nome = EXCLUDED.nome, " +
            "visitas = EXCLUDED.visitas, tipo = EXCLUDED.tipo, valor = EXCLUDED.valor, validade_dias = EXCLUDED.validade_dias, " +
            "minimo_centavos = EXCLUDED.minimo_centavos, conta_desde = EXCLUDED.conta_desde, atualizado_em = NOW()";

    /** Por cliente do salão: visitas que contam para a fidelidade e prêmios já emitidos. Params: conta_desde, minimo, salao_id. */
    public static final String QUERY_FIDELIDADE_CONTAGEM =
            "SELECT c.id, c.nome, c.telefone, " +
            "  (SELECT COUNT(*) FROM agendamento a WHERE a.cliente_id = c.id AND a.status = 'CONCLUIDO' " +
            "     AND a.inicio >= CAST(? AS date) AND a.preco_centavos + a.desconto_centavos >= ?) AS elegiveis, " +
            "  (SELECT COUNT(*) FROM fidelidade_premio p WHERE p.cliente_id = c.id) AS premios " +
            "FROM cliente c WHERE c.salao_id = ?";

    public static final String QUERY_FIDELIDADE_PREMIO_INSERT =
            "INSERT INTO fidelidade_premio (salao_id, cliente_id, cupom_id) VALUES (?, ?, ?)";

    /** Prêmios emitidos e quantos já foram usados. */
    public static final String QUERY_FIDELIDADE_TOTAIS =
            "SELECT COUNT(*) AS emitidos, " +
            "  COUNT(*) FILTER (WHERE EXISTS (SELECT 1 FROM agendamento a WHERE a.cupom_id = p.cupom_id AND a.status <> 'CANCELADO')) AS usados " +
            "FROM fidelidade_premio p WHERE p.salao_id = ?";

    // =================================================================
    // Contas (usuario) e administração do sistema
    // =================================================================
    /** Não devolve linha se a conta foi excluída. */
    public static final String QUERY_USUARIO_REGISTRAR_ACESSO =
            "INSERT INTO usuario (usuario_sub, nome, email, ultimo_acesso) VALUES (?, ?, ?, NOW()) " +
            "ON CONFLICT (usuario_sub) DO UPDATE SET nome = EXCLUDED.nome, email = EXCLUDED.email, ultimo_acesso = NOW() " +
            "WHERE usuario.excluido_em IS NULL RETURNING id, sistema_admin, foto_key";

    public static final String QUERY_USUARIO_SISTEMA_ADMIN =
            "SELECT 1 FROM usuario WHERE usuario_sub = ? AND sistema_admin AND excluido_em IS NULL";

    public static final String QUERY_USUARIO_POR_ID_LOCK =
            "SELECT id, usuario_sub, nome, email, sistema_admin, excluido_em, foto_key FROM usuario WHERE id = ? FOR UPDATE";

    public static final String QUERY_USUARIO_EXCLUIR =
            "UPDATE usuario SET nome = NULL, email = NULL, foto_key = NULL, sistema_admin = FALSE, excluido_em = NOW() WHERE id = ?";

    public static final String QUERY_USUARIO_LIBERAR =
            "DELETE FROM usuario WHERE id = ? AND excluido_em IS NOT NULL";

    /** A ficha continua com o salão; sai só a ligação com a conta e o e-mail que veio dela. */
    public static final String QUERY_CLIENTE_DESLIGAR_USUARIO =
            "UPDATE cliente SET email = CASE WHEN lower(email) = lower(?) THEN NULL ELSE email END, usuario_sub = NULL WHERE usuario_sub = ?";

    public static final String QUERY_AGENDAMENTO_DESLIGAR_USUARIO =
            "UPDATE agendamento SET criado_por_sub = NULL WHERE criado_por_sub = ? AND origem = 'LINK'";

    public static final String QUERY_DEMO_ADMIN =
            "INSERT INTO usuario (usuario_sub, nome, email, sistema_admin) VALUES (?, ?, ?, TRUE) " +
            "ON CONFLICT (usuario_sub) DO UPDATE SET nome = EXCLUDED.nome, email = EXCLUDED.email, sistema_admin = TRUE, excluido_em = NULL";

    public static final String QUERY_DEMO_CONTAS_DELETE = "DELETE FROM usuario WHERE usuario_sub LIKE 'demo-%'";

    /** Mesma pessoa em salões diferentes: telefone só com dígitos e sem o 55; sem telefone, a conta; sem conta, a ficha. */
    private static final String PESSOA =
            "COALESCE(NULLIF(regexp_replace(regexp_replace(COALESCE(c.telefone, ''), '\\D', '', 'g'), '^55(\\d{10,11})$', '\\1'), ''), " +
            "c.usuario_sub, c.id::text)";

    private static final String REGIAO =
            "CASE WHEN s.uf IN ('AC', 'AM', 'AP', 'PA', 'RO', 'RR', 'TO') THEN 'Norte' " +
            "WHEN s.uf IN ('AL', 'BA', 'CE', 'MA', 'PB', 'PE', 'PI', 'RN', 'SE') THEN 'Nordeste' " +
            "WHEN s.uf IN ('DF', 'GO', 'MS', 'MT') THEN 'Centro-Oeste' " +
            "WHEN s.uf IN ('ES', 'MG', 'RJ', 'SP') THEN 'Sudeste' " +
            "WHEN s.uf IN ('PR', 'RS', 'SC') THEN 'Sul' ELSE 'Sem estado' END";

    public static final String QUERY_ADMIN_NUMEROS =
            "WITH pessoas AS (SELECT " + PESSOA + " AS pessoa, COUNT(*) AS fichas, COUNT(DISTINCT c.salao_id) AS saloes FROM cliente c GROUP BY 1), " +
            "corte AS (SELECT NOW() - INTERVAL '30 days' AS desde), " +
            "ag AS (SELECT COUNT(a.id) AS total, COUNT(*) FILTER (WHERE a.criado_em >= x.desde) AS recentes, " +
            "  COUNT(*) FILTER (WHERE a.criado_em >= x.desde AND a.origem = 'LINK') AS pelo_link, " +
            "  COUNT(DISTINCT a.salao_id) FILTER (WHERE a.criado_em >= x.desde) AS saloes_ativos, " +
            "  COUNT(*) FILTER (WHERE a.status = 'FALTOU' AND a.inicio >= x.desde::timestamp) AS faltas, " +
            "  COALESCE(SUM(a.preco_centavos) FILTER (WHERE a.status = 'CONCLUIDO' AND a.inicio >= x.desde::timestamp), 0) AS valor " +
            "  FROM corte x LEFT JOIN agendamento a ON a.status <> 'CANCELADO') " +
            "SELECT (SELECT COUNT(*) FROM salao) AS saloes, (SELECT COUNT(*) FROM salao, corte WHERE criado_em >= desde) AS saloes_30d, " +
            "  (SELECT COUNT(*) FROM pessoas) AS clientes, (SELECT COALESCE(SUM(fichas), 0) FROM pessoas) AS cadastros, " +
            "  (SELECT COUNT(*) FROM pessoas WHERE pessoas.saloes > 1) AS mais_de_um, " +
            "  (SELECT COUNT(*) FROM usuario WHERE excluido_em IS NULL) AS contas, " +
            "  (SELECT COUNT(*) FROM usuario, corte WHERE excluido_em IS NULL AND criado_em >= desde) AS contas_30d, " +
            "  (SELECT COUNT(*) FROM membro WHERE atende) AS profissionais, " +
            "  ag.saloes_ativos, ag.total AS agendamentos, " +
            "  ag.recentes AS agendamentos_30d, ag.pelo_link AS pelo_link_30d, ag.faltas AS faltas_30d, ag.valor AS valor_30d FROM ag";

    public static final String QUERY_ADMIN_ESTADOS =
            "SELECT " + REGIAO + " AS regiao, s.uf, COUNT(DISTINCT s.id) AS saloes, COUNT(DISTINCT CASE WHEN c.id IS NOT NULL THEN " + PESSOA + " END) AS clientes " +
            "FROM salao s LEFT JOIN cliente c ON c.salao_id = s.id GROUP BY 1, 2 ORDER BY saloes DESC, s.uf";

    /** Últimos 12 meses, com os meses sem movimento zerados. */
    public static final String QUERY_ADMIN_MESES =
            "SELECT to_char(m, 'YYYY-MM') AS mes, " +
            "  (SELECT COUNT(*) FROM agendamento a WHERE a.status <> 'CANCELADO' AND a.criado_em >= m AND a.criado_em < m + INTERVAL '1 month') AS agendamentos, " +
            "  (SELECT COUNT(*) FROM salao s WHERE s.criado_em >= m AND s.criado_em < m + INTERVAL '1 month') AS saloes, " +
            "  (SELECT COUNT(*) FROM usuario u WHERE u.excluido_em IS NULL AND u.criado_em >= m AND u.criado_em < m + INTERVAL '1 month') AS contas " +
            "FROM generate_series(date_trunc('month', NOW()) - INTERVAL '11 months', date_trunc('month', NOW()), INTERVAL '1 month') m ORDER BY m";

    private static final String ADMIN_SALAO_SELECT =
            "SELECT s.id, s.nome, s.slug, s.telefone, s.cidade, s.uf, s.criado_em, d.nome AS master_nome, d.email AS master_email, " +
            "  (SELECT COUNT(*) FROM membro m WHERE m.salao_id = s.id AND m.atende) AS profissionais, " +
            "  (SELECT COUNT(*) FROM cliente c WHERE c.salao_id = s.id) AS clientes, " +
            "  (SELECT COUNT(*) FROM agendamento a WHERE a.salao_id = s.id AND a.status <> 'CANCELADO' AND a.criado_em >= NOW() - INTERVAL '30 days') AS agendamentos_30d, " +
            "  (SELECT MAX(a.inicio) FROM agendamento a WHERE a.salao_id = s.id AND a.status <> 'CANCELADO') AS ultimo, " +
            "  COUNT(*) OVER () AS total " +
            "FROM salao s LEFT JOIN membro d ON d.salao_id = s.id AND d.papel = 'MASTER' ";

    /** Params: busca, regiao, regiao ('' = todas), limite, deslocamento. */
    public static final String QUERY_ADMIN_SALOES = ADMIN_SALAO_SELECT +
            "WHERE position(lower(?) IN lower(concat_ws(' ', s.nome, s.slug, s.cidade, s.uf, d.nome, d.email))) > 0 " +
            "AND (? = '' OR " + REGIAO + " = ?) ORDER BY s.criado_em DESC, s.id LIMIT ? OFFSET ?";

    public static final String QUERY_ADMIN_SALAO = ADMIN_SALAO_SELECT + "WHERE s.id = ?";

    /** Params: salaoId, salaoId (null = todos), busca, dígitos, dígitos, limite, deslocamento. */
    public static final String QUERY_ADMIN_CLIENTES =
            "WITH fichas AS (SELECT " + PESSOA + " AS pessoa, c.nome, c.telefone, c.usuario_sub, c.criado_em, c.salao_id, s.nome AS salao_nome, " +
            "    (SELECT COUNT(*) FROM agendamento a WHERE a.cliente_id = c.id AND a.status = 'CONCLUIDO') AS visitas, " +
            "    (SELECT MAX(a.inicio) FROM agendamento a WHERE a.cliente_id = c.id AND a.status <> 'CANCELADO') AS ultimo " +
            "  FROM cliente c JOIN salao s ON s.id = c.salao_id), " +
            // Um salão pode ter duas fichas da mesma pessoa: soma antes de listar.
            "por_salao AS (SELECT pessoa, salao_id, salao_nome, SUM(visitas) AS visitas FROM fichas GROUP BY 1, 2, 3), " +
            "listas AS (SELECT pessoa, jsonb_agg(jsonb_build_object('id', salao_id, 'nome', salao_nome, 'visitas', visitas) ORDER BY visitas DESC, salao_nome) AS saloes, " +
            "    COUNT(*) AS quantos FROM por_salao GROUP BY pessoa) " +
            "SELECT (array_agg(f.nome ORDER BY f.criado_em DESC))[1] AS nome, (array_agg(f.telefone ORDER BY f.criado_em DESC))[1] AS telefone, " +
            "  bool_or(f.usuario_sub IS NOT NULL) AS tem_conta, SUM(f.visitas) AS visitas, MAX(f.ultimo) AS ultimo, l.saloes, COUNT(*) OVER () AS total " +
            "FROM fichas f JOIN listas l ON l.pessoa = f.pessoa GROUP BY f.pessoa, l.saloes, l.quantos " +
            "HAVING (CAST(? AS uuid) IS NULL OR bool_or(f.salao_id = CAST(? AS uuid))) " +
            "AND (position(lower(?) IN lower(string_agg(f.nome, ' '))) > 0 OR (? <> '' AND position(? IN f.pessoa) > 0)) " +
            "ORDER BY l.quantos DESC, visitas DESC, nome LIMIT ? OFFSET ?";

    /** Params: excluidas, busca, limite, deslocamento. */
    public static final String QUERY_ADMIN_CONTAS =
            "SELECT u.id, u.nome, u.email, u.sistema_admin, u.criado_em, u.ultimo_acesso, u.excluido_em, m.papel, m.salao_id, s.nome AS salao_nome, " +
            "  (SELECT COUNT(DISTINCT c.salao_id) FROM cliente c WHERE c.usuario_sub = u.usuario_sub) AS cadastros, COUNT(*) OVER () AS total " +
            "FROM usuario u LEFT JOIN membro m ON m.usuario_sub = u.usuario_sub LEFT JOIN salao s ON s.id = m.salao_id " +
            "WHERE (u.excluido_em IS NOT NULL) = ? AND position(lower(?) IN lower(concat_ws(' ', u.nome, u.email, s.nome))) > 0 " +
            "ORDER BY COALESCE(u.excluido_em, u.criado_em) DESC, u.id LIMIT ? OFFSET ?";

    public static final String QUERY_ADMIN_SALAO_DELETE = "DELETE FROM salao WHERE id = ?";

    public static final String QUERY_ADMIN_PROFISSIONAL_DELETE = "DELETE FROM membro WHERE id = ? AND papel = 'PROFISSIONAL'";
}
