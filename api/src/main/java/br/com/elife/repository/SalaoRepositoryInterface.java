package br.com.elife.repository;

import br.com.elife.entity.SalaoEntity;

import java.sql.Connection;
import java.util.UUID;

public interface SalaoRepositoryInterface {
    SalaoEntity buscarPorId(UUID id);

    /** SELECT ... FOR UPDATE: serializa operações que dependem do limite de equipe. */
    SalaoEntity travarPorId(Connection c, UUID id);

    boolean slugExiste(String slug);

    SalaoEntity inserir(Connection c, SalaoEntity salao);

    SalaoEntity atualizar(SalaoEntity salao);

    SalaoEntity atualizarRegras(UUID id, int antecedenciaMinHoras, int antecedenciaMaxDias);

    /** Grava capa e plano de fundo. */
    SalaoEntity atualizarAparencia(SalaoEntity salao);

    SalaoEntity buscarPorSlug(String slug);

    boolean demoExiste();

    int apagarDadosDemo(Connection c);
}
