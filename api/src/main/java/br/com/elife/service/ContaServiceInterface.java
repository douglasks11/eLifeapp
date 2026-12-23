package br.com.elife.service;

import br.com.elife.dto.request.AtualizarSalaoRequest;
import br.com.elife.dto.request.CriarSalaoRequest;
import br.com.elife.dto.request.RegrasRequest;
import br.com.elife.dto.response.MeResponse;
import br.com.elife.dto.response.SalaoResponse;

public interface ContaServiceInterface {
    MeResponse me(String sub, String nome, String email);

    /** Onboarding: quem ainda não tem salão cria um e vira MASTER. */
    MeResponse criarSalao(String sub, String nome, String email, CriarSalaoRequest request);

    SalaoResponse salaoAtual(String sub);

    SalaoResponse atualizarSalao(String sub, AtualizarSalaoRequest request);

    SalaoResponse atualizarRegras(String sub, RegrasRequest request);
}
