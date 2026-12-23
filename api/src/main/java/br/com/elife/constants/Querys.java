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
            "antecedencia_max_dias, criado_em, atualizado_em";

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
            "data_nascimento, etiquetas, como_conheceu, aceita_mensagens, cuidados, cuidados_consentido_em, foto_key";

    public static final String QUERY_CLIENTE_LISTA_SALAO =
            "SELECT " + CLIENTE_COLS + " FROM cliente WHERE salao_id = ? ORDER BY nome";

    public static final String QUERY_CLIENTE_POR_TELEFONE =
            "SELECT " + CLIENTE_COLS + " FROM cliente WHERE salao_id = ? AND regexp_replace(telefone, '\\D', '', 'g') = ? " +
            "ORDER BY criado_em LIMIT 1";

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

    public static final String QUERY_AGENDAMENTO_DO_USUARIO =
            "SELECT " + AGENDAMENTO_COLS + AGENDAMENTO_FROM +
            "WHERE c.usuario_sub = ? ORDER BY a.inicio DESC LIMIT 50";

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

    public static final String QUERY_CLIENTE_UPDATE_FOTO = "UPDATE cliente SET foto_key = ? WHERE id = ? AND salao_id = ?";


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
}
